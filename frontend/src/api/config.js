import { Platform, NativeModules } from 'react-native';
import Constants from 'expo-constants';
import AsyncStorage from '@react-native-async-storage/async-storage';
import axios from 'axios';

export const API_URL_STORAGE_KEY = '@optimeal_api_url';
export const DEFAULT_LAN_PLACEHOLDER = 'http://192.168.1.100:8080/api';
const BACKEND_PORT = '8080';

export const EXPO_TUNNEL_NOTICE =
  'Expo Tunnel (.exp.direct) algılandı. Expo tüneli yalnızca Metro Bundler portunu yönlendirir, Spring Boot (8080) portunu yönlendirmez. Lütfen bilgisayarınızın yerel IP adresini (örn: http://192.168.1.x:8080/api) veya bir backend tünel URL\'sini (https://...) giriniz.';

// Ham host adresinin Expo Tunnel (.exp.direct) olup olmadığını kontrol eder
export const isExpoTunnelHost = (hostOrUri = '') => {
  return String(hostOrUri).toLowerCase().includes('.exp.direct');
};

// Aktif oturumda Expo Tunnel (.exp.direct) kullanılıp kullanılmadığını tespit eder
export const isExpoTunnelDetected = () => {
  try {
    const hostUri =
      Constants?.expoConfig?.hostUri ||
      Constants?.manifest2?.extra?.expoGo?.debuggerHost ||
      NativeModules?.SourceCode?.scriptURL ||
      '';
    return isExpoTunnelHost(hostUri);
  } catch (e) {
    return false;
  }
};

// Constants.expoConfig.hostUri, scriptURL veya .env üzerinden backend API adresini otomatik tespit eder
export const detectAutoBaseUrl = () => {
  // 1. Varsa .env üzerinden EXPO_PUBLIC_API_URL değişkenini kullan
  if (typeof process !== 'undefined' && process.env?.EXPO_PUBLIC_API_URL) {
    return normalizeApiUrl(process.env.EXPO_PUBLIC_API_URL);
  }

  // 2. Web tarayıcı ortamında mevcut hostname (localhost veya LAN IP) doğrudan backend :8080 ile eşlenir
  if (
    Platform.OS === 'web' &&
    typeof window !== 'undefined' &&
    window.location?.hostname &&
    !isExpoTunnelHost(window.location.hostname)
  ) {
    return `http://${window.location.hostname}:${BACKEND_PORT}/api`;
  }

  // 3. Constants.expoConfig.hostUri veya NativeModules.SourceCode.scriptURL üzerinden host bilgisini al
  try {
    const rawHostUri =
      Constants?.expoConfig?.hostUri ||
      Constants?.manifest2?.extra?.expoGo?.debuggerHost ||
      NativeModules?.SourceCode?.scriptURL ||
      '';

    if (rawHostUri && typeof rawHostUri === 'string') {
      // Expo Tunnel (.exp.direct) kontrolü: Expo tüneli 8080 portunu yönlendirmez, sonuna :8080 ekleme!
      if (isExpoTunnelHost(rawHostUri)) {
        console.warn(EXPO_TUNNEL_NOTICE);
        return DEFAULT_LAN_PLACEHOLDER;
      }

      // "192.168.1.42:8081" veya "exp://192.168.1.42:8081" formatından sadece host/IP kısmını ayıkla
      const withoutProtocol = rawHostUri.replace(/^[a-zA-Z]+:\/\//, '');
      const host = withoutProtocol.split(':')[0].split('/')[0].trim();

      if (host) {
        if (isExpoTunnelHost(host)) {
          return DEFAULT_LAN_PLACEHOLDER;
        }
        if (host === 'localhost' || host === '127.0.0.1') {
          if (Platform.OS === 'android') {
            return `http://10.0.2.2:${BACKEND_PORT}/api`;
          }
          return `http://localhost:${BACKEND_PORT}/api`;
        }
        return `http://${host}:${BACKEND_PORT}/api`;
      }
    }
  } catch (e) {
    console.warn('Otomatik IP algılama uyarısı:', e?.message);
  }

  // 3. Web tarayıcı ortamı kontrolü
  if (Platform.OS === 'web' && typeof window !== 'undefined' && window.location?.hostname) {
    return `http://${window.location.hostname}:${BACKEND_PORT}/api`;
  }

  // 4. Varsayılan yerel ağ (LAN) veya emülatör adresi
  if (Platform.OS === 'android') {
    return `http://10.0.2.2:${BACKEND_PORT}/api`;
  }
  return DEFAULT_LAN_PLACEHOLDER;
};

export const DEFAULT_API_URL = detectAutoBaseUrl();

// Kullanıcının girdiği URL'yi normalize eder:
// - https:// protokolü varsa sonuna zorla :8080 eklemez, olduğu gibi /api ile kullanır.
// - .exp.direct içeriyorsa sonuna :8080 eklemez.
// - Yerel IP (örn: 192.168.1.x) girilmişse ve port belirtilmemişse :8080/api tamamlar.
export const normalizeApiUrl = (rawUrl) => {
  const cleaned = (rawUrl || '').trim().replace(/\/+$/, '');
  if (!cleaned) return DEFAULT_API_URL;

  // Eğer https:// protokolü varsa (örn: backend tüneli), sonuna zorla :8080 portu ekleme, olduğu gibi /api ile kullan
  if (/^https:\/\//i.test(cleaned)) {
    return cleaned.endsWith('/api') ? cleaned : `${cleaned}/api`;
  }

  // Protokol belirtilmemişse http:// ekle
  const withProtocol = /^https?:\/\//i.test(cleaned) ? cleaned : `http://${cleaned}`;

  // Sondaki /api kısmını geçici olarak ayırıp host:port yapısını kontrol et
  const withoutApi = withProtocol.replace(/\/api$/i, '');

  // Eğer .exp.direct (Expo Tunnel) içeriyorsa sonuna :8080 eklenmesini engelle
  if (isExpoTunnelHost(withoutApi)) {
    const strippedPort = withoutApi.replace(/:8080$/i, '');
    return `${strippedPort}/api`;
  }

  // http:// sonrasında port numarası yoksa ve standart yerel IP / localhost ise :8080 ekle
  const match = withoutApi.match(/^(http:\/\/)([^/:]+)(:\d+)?(\/.*)?$/i);
  if (match) {
    const protocol = match[1];
    const host = match[2];
    const port = match[3] || `:${BACKEND_PORT}`;
    const pathPart = match[4] || '';
    return `${protocol}${host}${port}${pathPart}/api`;
  }

  return withoutApi.endsWith('/api') ? withoutApi : `${withoutApi}/api`;
};

export const getBaseUrl = async () => {
  try {
    const saved = await AsyncStorage.getItem(API_URL_STORAGE_KEY);
    if (saved && saved.trim().length > 0) {
      // Önceki oturumlardan kalma hatalı .exp.direct:8080 kaydı varsa temizle
      if (isExpoTunnelHost(saved) && saved.includes(':8080')) {
        await AsyncStorage.removeItem(API_URL_STORAGE_KEY);
        return DEFAULT_API_URL;
      }
      return normalizeApiUrl(saved);
    }
  } catch (e) {
    console.warn('API URL okunamadı:', e?.message);
  }
  return DEFAULT_API_URL;
};

export const saveBaseUrl = async (url) => {
  try {
    const finalUrl = normalizeApiUrl(url);
    await AsyncStorage.setItem(API_URL_STORAGE_KEY, finalUrl);
    return finalUrl;
  } catch (e) {
    console.warn('API URL kaydedilemedi:', e?.message);
    throw e;
  }
};

export const resetBaseUrlToAuto = async () => {
  try {
    await AsyncStorage.removeItem(API_URL_STORAGE_KEY);
    return detectAutoBaseUrl();
  } catch (e) {
    return DEFAULT_API_URL;
  }
};

export const testConnection = async (targetUrl) => {
  try {
    const url = normalizeApiUrl(targetUrl);
    const res = await axios.get(`${url}/foods/recommended`, { timeout: 5000 });
    return res.status === 200;
  } catch (e) {
    console.warn('Bağlantı testi başarısız:', e?.message);
    return false;
  }
};

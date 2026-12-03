import axios from 'axios';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { DEFAULT_API_URL, API_URL_STORAGE_KEY, normalizeApiUrl } from './config';

export const TOKEN_STORAGE_KEY = '@optimeal_token';
export const USER_STORAGE_KEY = '@optimeal_user';

let unauthorizedHandler = null;

// 401 Unauthorized durumunda AuthContext oturumunu sıfırlamak için geri çağırım (callback) kaydeder
export const setUnauthorizedHandler = (handler) => {
  unauthorizedHandler = handler;
};

const api = axios.create({
  baseURL: DEFAULT_API_URL,
  timeout: 12000,
  headers: {
    'Content-Type': 'application/json',
    'Accept': 'application/json',
  },
});

// Dinamik URL güncelleme
export const setClientBaseUrl = (url) => {
  api.defaults.baseURL = normalizeApiUrl(url);
};

// İstek interceptor: Her istekte merkezi baseURL ve AsyncStorage'daki JWT Bearer token'ı ekler
api.interceptors.request.use(
  async (config) => {
    try {
      const storedUrl = await AsyncStorage.getItem(API_URL_STORAGE_KEY);
      if (storedUrl && storedUrl.trim().length > 0) {
        config.baseURL = normalizeApiUrl(storedUrl);
      } else if (!config.baseURL) {
        config.baseURL = DEFAULT_API_URL;
      }

      const token = await AsyncStorage.getItem(TOKEN_STORAGE_KEY);
      if (token && token.trim().length > 0) {
        config.headers = config.headers || {};
        config.headers.Authorization = `Bearer ${token.trim()}`;
      }
    } catch (e) {
      console.error('Request interceptor hatası:', e);
    }
    return config;
  },
  (error) => Promise.reject(error)
);

// Yanıt interceptor: 401 Unauthorized alındığında çerezleri/depolamayı temizler ve kullanıcıyı otomatik Login ekranına yönlendirir
api.interceptors.response.use(
  (response) => response,
  async (error) => {
    if (error.response && error.response.status === 401) {
      const reqUrl = error.config?.url || '';
      const isAuthRoute = reqUrl.includes('/auth/login') || reqUrl.includes('/auth/register');
      if (!isAuthRoute) {
        try {
          await AsyncStorage.removeItem(TOKEN_STORAGE_KEY);
          await AsyncStorage.removeItem(USER_STORAGE_KEY);
        } catch (e) {
          // ignore storage error
        }
        if (typeof unauthorizedHandler === 'function') {
          unauthorizedHandler();
        }
      }
    }
    return Promise.reject(error);
  }
);

export default api;

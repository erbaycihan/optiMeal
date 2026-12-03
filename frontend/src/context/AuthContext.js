import React, { createContext, useContext, useState, useEffect, useCallback } from 'react';
import AsyncStorage from '@react-native-async-storage/async-storage';
import api, {
  TOKEN_STORAGE_KEY,
  USER_STORAGE_KEY,
  setClientBaseUrl,
  setUnauthorizedHandler,
} from '../api/client';
import { getBaseUrl, saveBaseUrl, DEFAULT_API_URL } from '../api/config';

const AuthContext = createContext();

export const AuthProvider = ({ children }) => {
  const [user, setUser] = useState(null);
  const [profile, setProfile] = useState(null);
  const [token, setToken] = useState(null);
  const [loading, setLoading] = useState(true);
  const [apiUrl, setApiUrlState] = useState(DEFAULT_API_URL);

  const clearSessionState = useCallback(() => {
    setToken(null);
    setUser(null);
    setProfile(null);
  }, []);

  // Axios 401 yanıtlarında oturumu otomatik düşürüp kullanıcıyı Login sayfasına yönlendir
  useEffect(() => {
    setUnauthorizedHandler(() => {
      clearSessionState();
    });
    return () => setUnauthorizedHandler(null);
  }, [clearSessionState]);

  useEffect(() => {
    const initializeAuth = async () => {
      try {
        const resolvedUrl = await getBaseUrl();
        setApiUrlState(resolvedUrl);
        setClientBaseUrl(resolvedUrl);

        const storedToken = await AsyncStorage.getItem(TOKEN_STORAGE_KEY);
        const storedUser = await AsyncStorage.getItem(USER_STORAGE_KEY);

        if (storedToken && storedUser) {
          setToken(storedToken);
          setUser(JSON.parse(storedUser));

          // Backend'den güncel kullanıcı ve profil bilgilerini doğrula
          try {
            const meRes = await api.get('/auth/me');
            setUser(meRes.data);
            await AsyncStorage.setItem(USER_STORAGE_KEY, JSON.stringify(meRes.data));

            if (meRes.data.hasProfile) {
              const profRes = await api.get('/profile');
              setProfile(profRes.data);
            }
          } catch (apiErr) {
            if (apiErr.response?.status === 401) {
              await AsyncStorage.removeItem(TOKEN_STORAGE_KEY);
              await AsyncStorage.removeItem(USER_STORAGE_KEY);
              clearSessionState();
            } else {
              console.warn(
                'Oturum sunucudan tazelenemedi, önbellekteki veri kullanılıyor:',
                apiErr.message
              );
            }
          }
        }
      } catch (err) {
        console.warn('Oturum başlatma uyarısı:', err?.message);
      } finally {
        setLoading(false);
      }
    };

    initializeAuth();
  }, [clearSessionState]);

  const changeApiUrl = async (newUrl) => {
    const saved = await saveBaseUrl(newUrl);
    setApiUrlState(saved);
    setClientBaseUrl(saved);
    return saved;
  };

  const login = async (email, password) => {
    const res = await api.post('/auth/login', {
      email: email.trim().toLowerCase(),
      password,
    });

    const { token: jwtToken, ...userData } = res.data;

    await AsyncStorage.setItem(TOKEN_STORAGE_KEY, jwtToken);
    await AsyncStorage.setItem(USER_STORAGE_KEY, JSON.stringify(userData));

    setToken(jwtToken);
    setUser(userData);

    if (userData.hasProfile) {
      try {
        const profRes = await api.get('/profile');
        setProfile(profRes.data);
      } catch (e) {
        console.warn('Profil yüklenemedi:', e?.message);
      }
    } else {
      setProfile(null);
    }

    return userData;
  };

  const register = async (name, surname, email, password) => {
    const res = await api.post('/auth/register', {
      name: name.trim(),
      surname: surname.trim(),
      email: email.trim().toLowerCase(),
      password,
    });

    const { token: jwtToken, ...userData } = res.data;

    await AsyncStorage.setItem(TOKEN_STORAGE_KEY, jwtToken);
    await AsyncStorage.setItem(USER_STORAGE_KEY, JSON.stringify(userData));

    setToken(jwtToken);
    setUser(userData);
    setProfile(null);

    return userData;
  };

  const quickLogin = async (type) => {
    if (type === 'admin') {
      return await login('admin@optimeal.com', 'admin123');
    } else {
      return await login('user@optimeal.com', 'user123');
    }
  };

  const logout = async () => {
    try {
      await AsyncStorage.removeItem(TOKEN_STORAGE_KEY);
      await AsyncStorage.removeItem(USER_STORAGE_KEY);
    } catch (e) {
      // ignore
    }
    clearSessionState();
  };

  const completeOnboarding = async (profileData) => {
    if (profileData) {
      setProfile(profileData);
    }
    setUser((prev) => {
      if (!prev) return prev;
      const updatedUser = prev.hasProfile ? prev : { ...prev, hasProfile: true };
      if (!prev.hasProfile) {
        AsyncStorage.setItem(USER_STORAGE_KEY, JSON.stringify(updatedUser)).catch(() => {});
      }
      return updatedUser;
    });
    return profileData;
  };

  const refreshProfile = async () => {
    try {
      const profRes = await api.get('/profile');
      setProfile(profRes.data);
      setUser((prev) => {
        if (!prev) return prev;
        if (prev.hasProfile) return prev;
        const updatedUser = { ...prev, hasProfile: true };
        AsyncStorage.setItem(USER_STORAGE_KEY, JSON.stringify(updatedUser)).catch(() => {});
        return updatedUser;
      });
      return profRes.data;
    } catch (e) {
      console.warn('Profil tazelenemedi:', e?.message);
      throw e;
    }
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        profile,
        token,
        isAuthenticated: !!token && !!user,
        loading,
        apiUrl,
        changeApiUrl,
        login,
        register,
        quickLogin,
        logout,
        refreshProfile,
        completeOnboarding,
        setProfile,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => useContext(AuthContext);

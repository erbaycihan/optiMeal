import React, { createContext, useContext, useState, useRef, useCallback } from 'react';
import { Animated, StyleSheet, Text, View, Pressable, Platform } from 'react-native';
import { Feather } from '@expo/vector-icons';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { useTheme } from './ThemeContext';

const ToastContext = createContext({
  showToast: () => {},
  hideToast: () => {},
});

export const ToastProvider = ({ children }) => {
  const { colors } = useTheme();
  const insets = useSafeAreaInsets();
  const [toast, setToast] = useState(null);
  const translateY = useRef(new Animated.Value(-100)).current;
  const opacity = useRef(new Animated.Value(0)).current;
  const timerRef = useRef(null);

  const hideToast = useCallback(() => {
    if (timerRef.current) {
      clearTimeout(timerRef.current);
      timerRef.current = null;
    }
    Animated.parallel([
      Animated.timing(translateY, {
        toValue: -100,
        duration: 200,
        useNativeDriver: Platform.OS !== 'web',
      }),
      Animated.timing(opacity, {
        toValue: 0,
        duration: 200,
        useNativeDriver: Platform.OS !== 'web',
      }),
    ]).start(() => {
      setToast(null);
    });
  }, [opacity, translateY]);

  const showToast = useCallback(
    (message, type = 'success', subtitle = '', duration = 3200) => {
      if (timerRef.current) {
        clearTimeout(timerRef.current);
      }

      setToast({ message, subtitle, type });
      translateY.setValue(-80);
      opacity.setValue(0);

      Animated.parallel([
        Animated.spring(translateY, {
          toValue: 0,
          damping: 18,
          stiffness: 180,
          useNativeDriver: Platform.OS !== 'web',
        }),
        Animated.timing(opacity, {
          toValue: 1,
          duration: 180,
          useNativeDriver: Platform.OS !== 'web',
        }),
      ]).start();

      timerRef.current = setTimeout(() => {
        hideToast();
      }, duration);
    },
    [hideToast, opacity, translateY]
  );

  const getPalette = (type) => {
    if (type === 'error' || type === 'danger') {
      return {
        accent: colors.danger,
        icon: 'alert-circle',
      };
    }
    if (type === 'warning') {
      return {
        accent: colors.warning,
        icon: 'alert-triangle',
      };
    }
    if (type === 'info') {
      return {
        accent: colors.carbs,
        icon: 'info',
      };
    }
    return {
      accent: colors.primary,
      icon: 'check-circle',
    };
  };

  const palette = toast ? getPalette(toast.type) : null;

  return (
    <ToastContext.Provider value={{ showToast, hideToast }}>
      {children}
      {toast && palette && (
        <Animated.View
          pointerEvents="box-none"
          style={[
            styles.overlay,
            {
              top: Math.max(insets.top + 8, Platform.OS === 'web' ? 16 : 44),
              opacity,
              transform: [{ translateY }],
            },
          ]}
        >
          <Pressable
            onPress={hideToast}
            style={[
              styles.banner,
              {
                backgroundColor: colors.surface,
                borderColor: colors.border,
                borderLeftColor: palette.accent,
              },
            ]}
          >
            <Feather name={palette.icon} size={17} color={palette.accent} />
            <View style={styles.textWrap}>
              <Text style={[styles.title, { color: colors.textPrimary }]} numberOfLines={2}>
                {toast.message}
              </Text>
              {toast.subtitle ? (
                <Text style={[styles.subtitle, { color: colors.textSecondary }]} numberOfLines={2}>
                  {toast.subtitle}
                </Text>
              ) : null}
            </View>
            <Feather name="x" size={15} color={colors.textSubtle} />
          </Pressable>
        </Animated.View>
      )}
    </ToastContext.Provider>
  );
};

export const useToast = () => useContext(ToastContext);

const styles = StyleSheet.create({
  overlay: {
    position: 'absolute',
    left: 16,
    right: 16,
    zIndex: 9999,
    alignItems: 'center',
  },
  banner: {
    width: '100%',
    maxWidth: 428,
    flexDirection: 'row',
    alignItems: 'center',
    paddingVertical: 12,
    paddingHorizontal: 14,
    borderRadius: 14,
    borderWidth: 1,
    borderLeftWidth: 3,
    shadowColor: '#121417',
    shadowOffset: { width: 0, height: 6 },
    shadowOpacity: 0.09,
    shadowRadius: 14,
    elevation: 6,
    gap: 11,
  },
  textWrap: {
    flex: 1,
  },
  title: {
    fontSize: 13,
    fontWeight: '700',
    letterSpacing: -0.1,
  },
  subtitle: {
    fontSize: 12,
    marginTop: 2,
  },
});

export default ToastContext;

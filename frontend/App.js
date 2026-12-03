import React from 'react';
import { Platform, StyleSheet, View } from 'react-native';
import { StatusBar } from 'expo-status-bar';
import { SafeAreaProvider } from 'react-native-safe-area-context';
import { AuthProvider } from './src/context/AuthContext';
import { ThemeProvider, useTheme } from './src/context/ThemeContext';
import { ToastProvider } from './src/context/ToastContext';
import AppNavigator from './src/navigation/AppNavigator';

function MainApp() {
  const { isDark, colors } = useTheme();

  const content = (
    <ToastProvider>
      <StatusBar
        style={isDark ? 'light' : 'dark'}
        backgroundColor={colors.bg}
      />
      <AuthProvider>
        <AppNavigator />
      </AuthProvider>
    </ToastProvider>
  );

  // Geniş Web ekranlarında uygulamayı ortalanmış şık mobil çerçevede (maxWidth: 460) tut
  if (Platform.OS === 'web') {
    return (
      <View style={[styles.webCanvas, { backgroundColor: colors.webCanvas }]}>
        <View
          style={[
            styles.webPhoneShell,
            {
              backgroundColor: colors.bg,
              borderColor: colors.border,
            },
          ]}
        >
          {content}
        </View>
      </View>
    );
  }

  return <View style={[styles.nativeRoot, { backgroundColor: colors.bg }]}>{content}</View>;
}

export default function App() {
  return (
    <SafeAreaProvider>
      <ThemeProvider>
        <MainApp />
      </ThemeProvider>
    </SafeAreaProvider>
  );
}

const styles = StyleSheet.create({
  nativeRoot: {
    flex: 1,
  },
  webCanvas: {
    flex: 1,
    width: '100%',
    alignItems: 'center',
  },
  webPhoneShell: {
    flex: 1,
    width: '100%',
    maxWidth: 460,
    alignSelf: 'center',
    borderLeftWidth: 1,
    borderRightWidth: 1,
    overflow: 'hidden',
  },
});

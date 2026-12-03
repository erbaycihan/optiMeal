import React, { useState, useEffect } from 'react';
import {
  Modal,
  View,
  Text,
  TextInput,
  Pressable,
  StyleSheet,
  ActivityIndicator,
} from 'react-native';
import { Feather } from '@expo/vector-icons';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';
import { useToast } from '../context/ToastContext';
import {
  testConnection,
  detectAutoBaseUrl,
  resetBaseUrlToAuto,
  isExpoTunnelDetected,
  isExpoTunnelHost,
  EXPO_TUNNEL_NOTICE,
} from '../api/config';

export default function ApiConfigModal({ visible, onClose }) {
  const { apiUrl, changeApiUrl } = useAuth();
  const { colors } = useTheme();
  const { showToast } = useToast();
  const [inputUrl, setInputUrl] = useState(apiUrl);
  const [testing, setTesting] = useState(false);
  const [testResult, setTestResult] = useState(null);

  const tunnelActive = isExpoTunnelDetected() || isExpoTunnelHost(inputUrl);

  useEffect(() => {
    if (visible) {
      setInputUrl(apiUrl);
      setTestResult(null);
    }
  }, [visible, apiUrl]);

  const handleAutoDetect = async () => {
    const autoUrl = await resetBaseUrlToAuto();
    setInputUrl(autoUrl);
    setTestResult(null);
  };

  const handleTest = async () => {
    if (!inputUrl.trim()) return;
    setTesting(true);
    setTestResult(null);
    try {
      const ok = await testConnection(inputUrl);
      setTestResult(ok);
      if (ok) {
        showToast('Sunucu bağlantısı başarılı', 'success', 'Spring Boot API yanıt veriyor.');
      } else {
        showToast(
          'Sunucuya ulaşılamadı',
          'warning',
          "Yerel IP adresinizi (192.168.x.x:8080/api) veya backend tünel URL'sini kontrol edin."
        );
      }
    } catch (e) {
      setTestResult(false);
    } finally {
      setTesting(false);
    }
  };

  const handleSave = async () => {
    try {
      const savedUrl = await changeApiUrl(inputUrl);
      setInputUrl(savedUrl);
      showToast('Sunucu adresi kaydedildi', 'success', savedUrl);
      onClose();
    } catch (e) {
      showToast('Adres kaydedilemedi', 'error');
    }
  };

  const detectedLanUrl = detectAutoBaseUrl();

  return (
    <Modal
      visible={Boolean(visible)}
      transparent
      animationType="fade"
      onRequestClose={onClose}
    >
      <View style={styles.overlay}>
        <View
          style={[
            styles.modalCard,
            {
              backgroundColor: colors.surface,
              borderColor: colors.border,
            },
          ]}
        >
          {/* Header */}
          <View style={[styles.header, { borderBottomColor: colors.borderSubtle }]}>
            <View style={{ flex: 1 }}>
              <View style={styles.titleRow}>
                <Feather name="server" size={16} color={colors.primary} />
                <Text style={[styles.title, { color: colors.textPrimary }]}>
                  Sunucu Bağlantı Ayarları
                </Text>
              </View>
              <Text style={[styles.subtitle, { color: colors.textSecondary }]}>
                Spring Boot Backend API Adresi
              </Text>
            </View>
            <Pressable
              onPress={onClose}
              style={({ pressed }) => [styles.closeBtn, { opacity: pressed ? 0.6 : 1 }]}
              hitSlop={10}
            >
              <Feather name="x" size={19} color={colors.textSecondary} />
            </Pressable>
          </View>

          {tunnelActive && (
            <View
              style={[
                styles.accentStrip,
                {
                  backgroundColor: colors.bg,
                  borderColor: colors.border,
                  borderLeftColor: colors.warning,
                },
              ]}
            >
              <Feather name="info" size={15} color={colors.warning} style={{ marginTop: 1 }} />
              <Text style={[styles.stripText, { color: colors.textPrimary }]}>
                {EXPO_TUNNEL_NOTICE}
              </Text>
            </View>
          )}

          <Text style={[styles.infoText, { color: colors.textSecondary }]}>
            Bilgisayarınızın yerel Wi-Fi IP adresini (örn:{' '}
            <Text style={{ fontWeight: '700', color: colors.textPrimary }}>
              192.168.1.x:8080/api
            </Text>
            ) veya HTTPS backend tünel adresini giriniz:
          </Text>

          <View
            style={[
              styles.inputContainer,
              {
                backgroundColor: colors.bg,
                borderColor: colors.border,
              },
            ]}
          >
            <Feather name="link" size={15} color={colors.textSubtle} style={styles.inputIcon} />
            <TextInput
              style={[styles.input, { color: colors.textPrimary }]}
              value={inputUrl}
              onChangeText={(text) => {
                setInputUrl(text);
                setTestResult(null);
              }}
              placeholder={detectedLanUrl}
              placeholderTextColor={colors.textSubtle}
              autoCapitalize="none"
              autoCorrect={false}
            />
          </View>

          <Pressable
            style={({ pressed }) => [
              styles.autoDetectBtn,
              {
                backgroundColor: colors.surface,
                borderColor: colors.border,
                opacity: pressed ? 0.75 : 1,
              },
            ]}
            onPress={handleAutoDetect}
          >
            <Feather name="refresh-cw" size={13} color={colors.primary} />
            <Text style={[styles.autoDetectText, { color: colors.primary }]} numberOfLines={1}>
              Otomatik Adresi Yükle ({detectedLanUrl})
            </Text>
          </Pressable>

          {testResult === true && (
            <View
              style={[
                styles.accentStrip,
                {
                  backgroundColor: colors.bg,
                  borderColor: colors.border,
                  borderLeftColor: colors.primary,
                },
              ]}
            >
              <Feather name="check-circle" size={15} color={colors.primary} />
              <Text style={[styles.statusSuccessText, { color: colors.primary }]}>
                Sunucu aktif ve yanıt veriyor.
              </Text>
            </View>
          )}

          {testResult === false && (
            <View
              style={[
                styles.accentStrip,
                {
                  backgroundColor: colors.bg,
                  borderColor: colors.border,
                  borderLeftColor: colors.danger,
                },
              ]}
            >
              <Feather name="alert-circle" size={15} color={colors.danger} style={{ marginTop: 1 }} />
              <Text style={[styles.stripText, { color: colors.danger }]}>
                Sunucuya ulaşılamadı. Bilgisayarınızın yerel IP adresini (ipconfig) veya backend
                tünelini kontrol edin.
              </Text>
            </View>
          )}

          <View style={styles.buttonRow}>
            <Pressable
              style={({ pressed }) => [
                styles.testBtn,
                {
                  backgroundColor: colors.bg,
                  borderColor: colors.border,
                  opacity: pressed || testing ? 0.75 : 1,
                },
              ]}
              onPress={handleTest}
              disabled={testing}
            >
              {testing ? (
                <ActivityIndicator size="small" color={colors.primary} />
              ) : (
                <Text style={[styles.testBtnText, { color: colors.textPrimary }]}>
                  Bağlantıyı Test Et
                </Text>
              )}
            </Pressable>

            <Pressable
              style={({ pressed }) => [
                styles.saveBtn,
                {
                  backgroundColor: colors.primary,
                  opacity: pressed ? 0.88 : 1,
                },
              ]}
              onPress={handleSave}
            >
              <Text style={[styles.saveBtnText, { color: colors.primaryOn }]}>
                Kaydet ve Uygula
              </Text>
            </Pressable>
          </View>
        </View>
      </View>
    </Modal>
  );
}

const styles = StyleSheet.create({
  overlay: {
    flex: 1,
    backgroundColor: 'rgba(18, 20, 23, 0.58)',
    justifyContent: 'center',
    alignItems: 'center',
    padding: 20,
  },
  modalCard: {
    borderRadius: 20,
    padding: 20,
    width: '100%',
    maxWidth: 420,
    alignSelf: 'center',
    overflow: 'hidden',
    borderWidth: 1,
    shadowColor: '#121417',
    shadowOffset: { width: 0, height: 8 },
    shadowOpacity: 0.14,
    shadowRadius: 18,
    elevation: 8,
  },
  header: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    paddingBottom: 14,
    marginBottom: 14,
    borderBottomWidth: 1,
    gap: 10,
  },
  titleRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
  },
  title: {
    fontSize: 16,
    fontWeight: '700',
    letterSpacing: -0.2,
  },
  subtitle: {
    fontSize: 12,
    marginTop: 3,
  },
  closeBtn: {
    padding: 2,
  },
  accentStrip: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    paddingVertical: 10,
    paddingHorizontal: 12,
    borderRadius: 12,
    borderWidth: 1,
    borderLeftWidth: 3,
    marginBottom: 12,
    gap: 8,
  },
  stripText: {
    flex: 1,
    fontSize: 11,
    fontWeight: '600',
    lineHeight: 16,
  },
  statusSuccessText: {
    flex: 1,
    fontSize: 12,
    fontWeight: '700',
  },
  infoText: {
    fontSize: 12,
    lineHeight: 18,
    marginBottom: 10,
  },
  inputContainer: {
    flexDirection: 'row',
    alignItems: 'center',
    borderRadius: 12,
    borderWidth: 1,
    paddingHorizontal: 12,
    marginBottom: 10,
  },
  inputIcon: {
    marginRight: 8,
  },
  input: {
    flex: 1,
    minWidth: 0,
    height: 44,
    fontSize: 13,
    fontWeight: '600',
    fontVariant: ['tabular-nums'],
  },
  autoDetectBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 6,
    paddingVertical: 10,
    paddingHorizontal: 12,
    borderRadius: 12,
    borderWidth: 1,
    marginBottom: 12,
  },
  autoDetectText: {
    fontSize: 11,
    fontWeight: '700',
    flexShrink: 1,
  },
  buttonRow: {
    flexDirection: 'row',
    gap: 10,
    marginTop: 4,
  },
  testBtn: {
    flex: 1,
    height: 44,
    borderRadius: 12,
    borderWidth: 1,
    justifyContent: 'center',
    alignItems: 'center',
  },
  testBtnText: {
    fontSize: 13,
    fontWeight: '600',
  },
  saveBtn: {
    flex: 1.3,
    height: 44,
    borderRadius: 12,
    justifyContent: 'center',
    alignItems: 'center',
  },
  saveBtnText: {
    fontSize: 13,
    fontWeight: '700',
  },
});

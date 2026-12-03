import React, { useState } from 'react';
import {
  View,
  Text,
  TextInput,
  Pressable,
  StyleSheet,
  ScrollView,
  KeyboardAvoidingView,
  Platform,
  ActivityIndicator,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { Feather } from '@expo/vector-icons';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';
import { useToast } from '../context/ToastContext';
import ApiConfigModal from '../components/ApiConfigModal';

/**
 * Editorial Performance Giriş ve Kayıt Ekranı (Tur 2)
 * - Zemin bg (#F4F4F0 / #0A0B0E), keskin tipografik OptiMeal marka başlığı, tek surface form kartı.
 */
export default function AuthScreen() {
  const { login, register, quickLogin } = useAuth();
  const { colors } = useTheme();
  const { showToast } = useToast();

  const [isRegister, setIsRegister] = useState(false);
  const [name, setName] = useState('');
  const [surname, setSurname] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [focusedField, setFocusedField] = useState(null);

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [showApiModal, setShowApiModal] = useState(false);

  const handleSubmit = async () => {
    setError('');
    if (!email.trim() || !password.trim()) {
      setError('Lütfen e-posta adresi ve parola alanlarını doldurunuz.');
      return;
    }
    if (isRegister && (!name.trim() || !surname.trim())) {
      setError('Lütfen ad ve soyad alanlarını doldurunuz.');
      return;
    }
    if (isRegister && password.trim().length < 6) {
      setError('Parola en az 6 karakter uzunluğunda olmalıdır.');
      return;
    }

    setLoading(true);
    try {
      if (isRegister) {
        await register(name, surname, email, password);
        showToast('Hesabınız oluşturuldu', 'success', 'Kişisel profil adımlarına geçiliyor.');
      } else {
        await login(email, password);
        showToast('Hoş geldiniz', 'success', 'Günlük beslenme özetiniz hazır.');
      }
    } catch (err) {
      const msg =
        err.response?.data?.message ||
        err.response?.data?.errors?.email ||
        'İşlem başarısız oldu. Bilgilerinizi veya sunucu bağlantısını kontrol edin.';
      setError(msg);
    } finally {
      setLoading(false);
    }
  };

  const handleQuick = async (role) => {
    setError('');
    setLoading(true);
    try {
      await quickLogin(role);
      showToast(
        role === 'admin' ? 'Yönetici oturumu açıldı' : 'Demo oturumu açıldı',
        'success'
      );
    } catch (err) {
      setError(
        err.response?.data?.message ||
          'Hızlı giriş yapılamadı. Sunucu Bağlantısı üzerinden adresi doğrulayın.'
      );
    } finally {
      setLoading(false);
    }
  };

  const getInputStyle = (fieldKey) => {
    const isFocused = focusedField === fieldKey;
    return [
      styles.input,
      {
        backgroundColor: isFocused ? colors.surface : colors.bg,
        borderColor: isFocused ? colors.primary : colors.border,
        borderWidth: isFocused ? 1.5 : 1,
        color: colors.textPrimary,
      },
    ];
  };

  return (
    <SafeAreaView style={[styles.safeArea, { backgroundColor: colors.bg }]}>
      <KeyboardAvoidingView
        behavior={Platform.OS === 'ios' ? 'padding' : undefined}
        style={{ flex: 1 }}
      >
        <ScrollView
          contentContainerStyle={styles.scrollContent}
          keyboardShouldPersistTaps="handled"
          showsVerticalScrollIndicator={false}
        >
          {/* Üst Sağ Sade Sunucu Bağlantısı */}
          <View style={styles.topBar}>
            <Pressable
              style={({ pressed }) => [styles.apiLink, { opacity: pressed ? 0.6 : 1 }]}
              onPress={() => setShowApiModal(true)}
              hitSlop={8}
            >
              <Feather name="server" size={14} color={colors.textSecondary} />
              <Text style={[styles.apiLinkText, { color: colors.textSecondary }]}>
                Sunucu Bağlantısı
              </Text>
            </Pressable>
          </View>

          {/* Keskin Tipografik Marka Başlığı (Dev ikon kutusu YOK) */}
          <View style={styles.brandBlock}>
            <Text style={[styles.brandWordmark, { color: colors.textPrimary }]}>
              Opti<Text style={{ color: colors.primary }}>Meal</Text>
            </Text>
            <Text style={[styles.brandSubtitle, { color: colors.textSecondary }]}>
              Kişiselleştirilmiş kalori, makro ve akıllı beslenme yönetimi
            </Text>
          </View>

          {/* Tek Temiz Surface Form Kartı */}
          <View
            style={[
              styles.formCard,
              { backgroundColor: colors.surface, borderColor: colors.border },
            ]}
          >
            {/* iOS/Linear Segmented Control */}
            <View style={[styles.segmentedTrack, { backgroundColor: colors.surfaceMuted }]}>
              <Pressable
                style={[
                  styles.segmentItem,
                  !isRegister && [styles.segmentActive, { backgroundColor: colors.surface }],
                ]}
                onPress={() => {
                  setIsRegister(false);
                  setError('');
                }}
              >
                <Text
                  style={[
                    styles.segmentText,
                    { color: !isRegister ? colors.textPrimary : colors.textSecondary },
                    !isRegister && { fontWeight: '700' },
                  ]}
                >
                  Giriş Yap
                </Text>
              </Pressable>
              <Pressable
                style={[
                  styles.segmentItem,
                  isRegister && [styles.segmentActive, { backgroundColor: colors.surface }],
                ]}
                onPress={() => {
                  setIsRegister(true);
                  setError('');
                }}
              >
                <Text
                  style={[
                    styles.segmentText,
                    { color: isRegister ? colors.textPrimary : colors.textSecondary },
                    isRegister && { fontWeight: '700' },
                  ]}
                >
                  Kayıt Ol
                </Text>
              </Pressable>
            </View>

            {error ? (
              <View style={[styles.errorLine, { borderLeftColor: colors.danger }]}>
                <Text style={[styles.errorText, { color: colors.danger }]}>{error}</Text>
              </View>
            ) : null}

            {isRegister && (
              <View style={styles.rowInputs}>
                <View style={[styles.fieldGroup, { flex: 1 }]}>
                  <Text style={[styles.fieldLabel, { color: colors.textSecondary }]}>Ad</Text>
                  <TextInput
                    style={getInputStyle('name')}
                    placeholder="Adınız"
                    placeholderTextColor={colors.textSubtle}
                    value={name}
                    onChangeText={setName}
                    onFocus={() => setFocusedField('name')}
                    onBlur={() => setFocusedField(null)}
                  />
                </View>
                <View style={[styles.fieldGroup, { flex: 1 }]}>
                  <Text style={[styles.fieldLabel, { color: colors.textSecondary }]}>Soyad</Text>
                  <TextInput
                    style={getInputStyle('surname')}
                    placeholder="Soyadınız"
                    placeholderTextColor={colors.textSubtle}
                    value={surname}
                    onChangeText={setSurname}
                    onFocus={() => setFocusedField('surname')}
                    onBlur={() => setFocusedField(null)}
                  />
                </View>
              </View>
            )}

            <View style={styles.fieldGroup}>
              <Text style={[styles.fieldLabel, { color: colors.textSecondary }]}>E-Posta</Text>
              <TextInput
                style={getInputStyle('email')}
                placeholder="ornek@optimeal.com"
                placeholderTextColor={colors.textSubtle}
                keyboardType="email-address"
                autoCapitalize="none"
                autoCorrect={false}
                value={email}
                onChangeText={setEmail}
                onFocus={() => setFocusedField('email')}
                onBlur={() => setFocusedField(null)}
              />
            </View>

            <View style={styles.fieldGroup}>
              <Text style={[styles.fieldLabel, { color: colors.textSecondary }]}>Parola</Text>
              <View
                style={[
                  styles.passwordBox,
                  {
                    backgroundColor: focusedField === 'password' ? colors.surface : colors.bg,
                    borderColor: focusedField === 'password' ? colors.primary : colors.border,
                    borderWidth: focusedField === 'password' ? 1.5 : 1,
                  },
                ]}
              >
                <TextInput
                  style={[styles.passwordInput, { color: colors.textPrimary }]}
                  placeholder="En az 6 karakter"
                  placeholderTextColor={colors.textSubtle}
                  secureTextEntry={!showPassword}
                  value={password}
                  onChangeText={setPassword}
                  onFocus={() => setFocusedField('password')}
                  onBlur={() => setFocusedField(null)}
                />
                <Pressable
                  style={styles.eyeBtn}
                  onPress={() => setShowPassword((prev) => !prev)}
                  hitSlop={8}
                >
                  <Feather
                    name={showPassword ? 'eye-off' : 'eye'}
                    size={16}
                    color={colors.textSubtle}
                  />
                </Pressable>
              </View>
            </View>

            <Pressable
              style={({ pressed }) => [
                styles.submitBtn,
                {
                  backgroundColor: colors.primary,
                  opacity: pressed || loading ? 0.85 : 1,
                },
              ]}
              onPress={handleSubmit}
              disabled={loading}
            >
              {loading ? (
                <ActivityIndicator color={colors.primaryOn} />
              ) : (
                <Text style={[styles.submitBtnText, { color: colors.primaryOn }]}>
                  {isRegister ? 'Kayıt Ol ve Başla' : 'Giriş Yap'}
                </Text>
              )}
            </Pressable>

            {/* Kompakt Demo Girişleri */}
            <View style={[styles.demoSection, { borderTopColor: colors.borderSubtle }]}>
              <Text style={[styles.demoEyebrow, { color: colors.textSubtle }]}>HIZLI DEMO</Text>
              <View style={styles.demoRow}>
                <Pressable
                  style={({ pressed }) => [
                    styles.demoBtn,
                    {
                      backgroundColor: colors.bg,
                      borderColor: colors.border,
                      opacity: pressed ? 0.75 : 1,
                    },
                  ]}
                  onPress={() => handleQuick('user')}
                  disabled={loading}
                >
                  <Text style={[styles.demoBtnText, { color: colors.textPrimary }]}>
                    Demo Kullanıcı
                  </Text>
                </Pressable>

                <Pressable
                  style={({ pressed }) => [
                    styles.demoBtn,
                    {
                      backgroundColor: colors.bg,
                      borderColor: colors.border,
                      opacity: pressed ? 0.75 : 1,
                    },
                  ]}
                  onPress={() => handleQuick('admin')}
                  disabled={loading}
                >
                  <Text style={[styles.demoBtnText, { color: colors.textPrimary }]}>
                    Demo Yönetici
                  </Text>
                </Pressable>
              </View>
            </View>
          </View>
        </ScrollView>
      </KeyboardAvoidingView>

      <ApiConfigModal visible={showApiModal} onClose={() => setShowApiModal(false)} />
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  safeArea: { flex: 1 },
  scrollContent: {
    paddingHorizontal: 20,
    paddingBottom: 40,
  },
  topBar: {
    flexDirection: 'row',
    justifyContent: 'flex-end',
    paddingVertical: 12,
  },
  apiLink: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
  },
  apiLinkText: { fontSize: 12, fontWeight: '600' },
  brandBlock: {
    marginTop: 18,
    marginBottom: 24,
  },
  brandWordmark: {
    fontSize: 32,
    fontWeight: '800',
    letterSpacing: -0.9,
  },
  brandSubtitle: {
    fontSize: 13,
    marginTop: 4,
    lineHeight: 19,
  },
  formCard: {
    borderRadius: 20,
    padding: 20,
    borderWidth: 1,
  },
  segmentedTrack: {
    flexDirection: 'row',
    borderRadius: 12,
    padding: 3,
    marginBottom: 18,
  },
  segmentItem: {
    flex: 1,
    paddingVertical: 8,
    alignItems: 'center',
    borderRadius: 9,
  },
  segmentActive: {
    shadowColor: '#121417',
    shadowOffset: { width: 0, height: 1 },
    shadowOpacity: 0.06,
    shadowRadius: 3,
    elevation: 1,
  },
  segmentText: { fontSize: 13, fontWeight: '600' },
  errorLine: {
    borderLeftWidth: 3,
    paddingLeft: 10,
    paddingVertical: 4,
    marginBottom: 14,
  },
  errorText: { fontSize: 12, fontWeight: '600', lineHeight: 17 },
  rowInputs: { flexDirection: 'row', gap: 10 },
  fieldGroup: { marginBottom: 14 },
  fieldLabel: { fontSize: 12, fontWeight: '600', marginBottom: 6 },
  input: {
    borderRadius: 12,
    paddingHorizontal: 13,
    height: 46,
    fontSize: 14,
    fontWeight: '500',
  },
  passwordBox: {
    flexDirection: 'row',
    alignItems: 'center',
    borderRadius: 12,
    height: 46,
    paddingLeft: 13,
    paddingRight: 10,
  },
  passwordInput: { flex: 1, height: '100%', fontSize: 14, fontWeight: '500' },
  eyeBtn: { padding: 6 },
  submitBtn: {
    height: 48,
    borderRadius: 12,
    justifyContent: 'center',
    alignItems: 'center',
    marginTop: 4,
  },
  submitBtnText: { fontSize: 14, fontWeight: '700' },
  demoSection: {
    marginTop: 20,
    paddingTop: 16,
    borderTopWidth: 1,
  },
  demoEyebrow: {
    fontSize: 10,
    fontWeight: '700',
    letterSpacing: 0.8,
    textAlign: 'center',
    marginBottom: 10,
  },
  demoRow: { flexDirection: 'row', gap: 10 },
  demoBtn: {
    flex: 1,
    height: 40,
    borderRadius: 11,
    borderWidth: 1,
    justifyContent: 'center',
    alignItems: 'center',
  },
  demoBtnText: { fontSize: 12, fontWeight: '600' },
});

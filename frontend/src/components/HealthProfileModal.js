import React, { useState, useEffect } from 'react';
import {
  Modal,
  View,
  Text,
  TextInput,
  Pressable,
  ScrollView,
  StyleSheet,
  ActivityIndicator,
  KeyboardAvoidingView,
  Platform,
} from 'react-native';
import { Feather } from '@expo/vector-icons';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';
import { useToast } from '../context/ToastContext';
import { profileApi } from '../api/services';
import { ALLERGEN_OPTIONS, CHRONIC_OPTIONS } from '../utils/foodMeta';

/**
 * Bağımsız Alerji ve Sağlık Profili Düzenleme Modalı
 * - Besin alerjileri + kronik rahatsızlıklar + isteğe bağlı özel kısıtlama ekleme.
 * - Diğer tüm profil alanlarını (ölçü, hedef, aktivite, Calorie Banking) koruyarak PUT /api/profile gönderir.
 */
export default function HealthProfileModal({ visible, onClose, initialProfile = null }) {
  const { profile, refreshProfile } = useAuth();
  const { colors } = useTheme();
  const { showToast } = useToast();

  const [baseProfile, setBaseProfile] = useState(null);
  const [allergies, setAllergies] = useState([]);
  const [chronicConditions, setChronicConditions] = useState([]);
  const [customEntry, setCustomEntry] = useState('');
  const [loadingProfile, setLoadingProfile] = useState(false);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!visible) return;
    let active = true;
    const seed = initialProfile || profile || null;
    if (seed) {
      setBaseProfile(seed);
      setAllergies(Array.isArray(seed.allergies) ? seed.allergies : []);
      setChronicConditions(Array.isArray(seed.chronicConditions) ? seed.chronicConditions : []);
    }
    setCustomEntry('');
    setLoadingProfile(!seed);

    profileApi
      .getProfile()
      .then((fresh) => {
        if (!active || !fresh) return;
        setBaseProfile(fresh);
        setAllergies(Array.isArray(fresh.allergies) ? fresh.allergies : []);
        setChronicConditions(Array.isArray(fresh.chronicConditions) ? fresh.chronicConditions : []);
      })
      .catch(() => {
        if (active && !seed) {
          showToast('Sağlık profili yüklenemedi', 'error');
        }
      })
      .finally(() => {
        if (active) setLoadingProfile(false);
      });

    return () => {
      active = false;
    };
  }, [visible, initialProfile, profile, showToast]);

  const toggleAllergy = (id) => {
    setAllergies((prev) => (prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id]));
  };

  const toggleChronic = (id) => {
    setChronicConditions((prev) =>
      prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id]
    );
  };

  const knownAllergenIds = new Set(ALLERGEN_OPTIONS.map((a) => a.id));
  const customAllergies = allergies.filter((a) => !knownAllergenIds.has(a));

  const handleAddCustom = () => {
    const cleaned = customEntry.trim();
    if (!cleaned) return;
    if (allergies.some((x) => x.toLocaleLowerCase('tr-TR') === cleaned.toLocaleLowerCase('tr-TR'))) {
      setCustomEntry('');
      return;
    }
    setAllergies((prev) => [...prev, cleaned]);
    setCustomEntry('');
  };

  const handleSave = async () => {
    const source = baseProfile || initialProfile || profile;
    if (!source) {
      showToast('Profil bilgisi eksik', 'error', 'Lütfen önce temel profil bilgilerinizi tamamlayın.');
      return;
    }

    setSaving(true);
    try {
      const payload = {
        gender: source.gender,
        age: source.age,
        height: source.height,
        currentWeight: source.currentWeight,
        targetWeight: source.targetWeight,
        goal: source.goal,
        pace: source.pace || 'BALANCED',
        activityFrequency: source.activityFrequency,
        activityIntensity: source.activityIntensity,
        conditionLevel: source.conditionLevel,
        allergies,
        chronicConditions,
        calorieBankingEnabled: Boolean(source.calorieBankingEnabled),
      };

      await profileApi.updateProfile(payload);
      await refreshProfile();
      showToast(
        'Sağlık profiliniz güncellendi',
        'success',
        'Öneri motoru ve besin uyarıları yeni tercihlerinize göre uyarlandı.'
      );
      onClose();
    } catch (err) {
      showToast(
        'Sağlık profili kaydedilemedi',
        'error',
        err.response?.data?.message || 'Lütfen tekrar deneyin.'
      );
    } finally {
      setSaving(false);
    }
  };

  return (
    <Modal
      visible={Boolean(visible)}
      transparent
      animationType="slide"
      onRequestClose={onClose}
    >
      <KeyboardAvoidingView
        behavior={Platform.OS === 'ios' ? 'padding' : undefined}
        style={styles.backdrop}
      >
        <View
          style={[
            styles.sheet,
            { backgroundColor: colors.bg, borderColor: colors.border },
          ]}
        >
          {/* Üst Başlık */}
          <View
            style={[
              styles.header,
              { backgroundColor: colors.surface, borderBottomColor: colors.border },
            ]}
          >
            <View style={{ flex: 1, minWidth: 0 }}>
              <Text style={[styles.title, { color: colors.textPrimary }]}>
                Alerji ve Sağlık Profili
              </Text>
              <Text style={[styles.subtitle, { color: colors.textSecondary }]}>
                Hassasiyet ve sağlık tercihlerinizi hızlıca yönetin
              </Text>
            </View>
            <Pressable
              style={({ pressed }) => [styles.closeBtn, { opacity: pressed ? 0.6 : 1 }]}
              onPress={onClose}
              hitSlop={10}
            >
              <Feather name="x" size={20} color={colors.textPrimary} />
            </Pressable>
          </View>

          {loadingProfile ? (
            <View style={styles.loadingBox}>
              <ActivityIndicator size="large" color={colors.primary} />
            </View>
          ) : (
            <ScrollView
              contentContainerStyle={styles.body}
              keyboardShouldPersistTaps="handled"
              showsVerticalScrollIndicator={false}
            >
              {/* Bilgilendirme Şeridi */}
              <View
                style={[
                  styles.infoStrip,
                  {
                    backgroundColor: colors.surface,
                    borderColor: colors.border,
                    borderLeftColor: colors.primary,
                  },
                ]}
              >
                <Feather name="shield" size={14} color={colors.primary} style={{ marginTop: 1 }} />
                <Text style={[styles.infoText, { color: colors.textSecondary }]}>
                  Bu seçimler Öneri Motoru, Akıllı Öğün Tamamlayıcı, Smart Swap ve Besin İnceleme
                  uyarılarında aktif olarak kullanılır.
                </Text>
              </View>

              {/* Besin Alerjileri */}
              <Text style={[styles.sectionEyebrow, { color: colors.textSubtle }]}>
                BESİN ALERJİLERİ VE HASSASİYETLER
              </Text>
              <View style={styles.chipWrap}>
                {ALLERGEN_OPTIONS.map((item) => {
                  const sel = allergies.includes(item.id);
                  return (
                    <Pressable
                      key={item.id}
                      style={[
                        styles.chipBtn,
                        {
                          backgroundColor: sel ? colors.dangerLight : colors.surface,
                          borderColor: sel ? colors.danger : colors.border,
                          borderWidth: sel ? 1.5 : 1,
                        },
                      ]}
                      onPress={() => toggleAllergy(item.id)}
                    >
                      <Text
                        style={[
                          styles.chipText,
                          { color: sel ? colors.danger : colors.textPrimary },
                        ]}
                      >
                        {item.label}
                      </Text>
                    </Pressable>
                  );
                })}

                {customAllergies.map((customItem) => (
                  <Pressable
                    key={customItem}
                    style={[
                      styles.chipBtn,
                      styles.customChip,
                      {
                        backgroundColor: colors.dangerLight,
                        borderColor: colors.danger,
                        borderWidth: 1.5,
                      },
                    ]}
                    onPress={() => toggleAllergy(customItem)}
                  >
                    <Text style={[styles.chipText, { color: colors.danger }]}>{customItem}</Text>
                    <Feather name="x" size={12} color={colors.danger} />
                  </Pressable>
                ))}
              </View>

              {/* Opsiyonel Özel Kısıtlama Ekleme */}
              <View style={styles.customRow}>
                <TextInput
                  style={[
                    styles.customInput,
                    {
                      backgroundColor: colors.surface,
                      borderColor: colors.border,
                      color: colors.textPrimary,
                    },
                  ]}
                  placeholder="Özel alerji/kısıtlama ekle (opsiyonel)"
                  placeholderTextColor={colors.textSubtle}
                  value={customEntry}
                  onChangeText={setCustomEntry}
                  returnKeyType="done"
                  onSubmitEditing={handleAddCustom}
                />
                <Pressable
                  style={({ pressed }) => [
                    styles.customAddBtn,
                    {
                      backgroundColor: colors.surfaceMuted,
                      borderColor: colors.border,
                      opacity: pressed ? 0.75 : 1,
                    },
                  ]}
                  onPress={handleAddCustom}
                >
                  <Feather name="plus" size={16} color={colors.textPrimary} />
                </Pressable>
              </View>

              {/* Kronik Rahatsızlıklar */}
              <Text style={[styles.sectionEyebrow, { color: colors.textSubtle, marginTop: 18 }]}>
                KRONİK SAĞLIK DURUMLARI
              </Text>
              <View
                style={[
                  styles.hairlineList,
                  { backgroundColor: colors.surface, borderColor: colors.border },
                ]}
              >
                {CHRONIC_OPTIONS.map((item, idx) => {
                  const sel = chronicConditions.includes(item.id);
                  return (
                    <Pressable
                      key={item.id}
                      style={[
                        styles.chronicRow,
                        idx > 0 && { borderTopWidth: 1, borderTopColor: colors.borderSubtle },
                      ]}
                      onPress={() => toggleChronic(item.id)}
                    >
                      <Text
                        style={[
                          styles.chronicLabel,
                          { color: sel ? colors.primary : colors.textPrimary },
                        ]}
                      >
                        {item.label}
                      </Text>
                      <View
                        style={[
                          styles.checkBox,
                          {
                            backgroundColor: sel ? colors.primary : 'transparent',
                            borderColor: sel ? colors.primary : colors.borderDark,
                          },
                        ]}
                      >
                        {sel && <Feather name="check" size={12} color={colors.primaryOn} />}
                      </View>
                    </Pressable>
                  );
                })}
              </View>
            </ScrollView>
          )}

          {/* Alt Kaydet Butonu */}
          <View
            style={[
              styles.footer,
              { backgroundColor: colors.surface, borderTopColor: colors.border },
            ]}
          >
            <Pressable
              style={({ pressed }) => [
                styles.saveBtn,
                { backgroundColor: colors.primary, opacity: pressed || saving ? 0.85 : 1 },
              ]}
              onPress={handleSave}
              disabled={saving || loadingProfile}
            >
              {saving ? (
                <ActivityIndicator size="small" color={colors.primaryOn} />
              ) : (
                <Text style={[styles.saveBtnText, { color: colors.primaryOn }]}>Kaydet</Text>
              )}
            </Pressable>
          </View>
        </View>
      </KeyboardAvoidingView>
    </Modal>
  );
}

const styles = StyleSheet.create({
  backdrop: {
    flex: 1,
    backgroundColor: 'rgba(18, 20, 23, 0.56)',
    justifyContent: 'flex-end',
    alignItems: 'center',
  },
  sheet: {
    width: '100%',
    maxWidth: Platform.OS === 'web' ? 460 : '100%',
    alignSelf: 'center',
    maxHeight: '90%',
    borderTopLeftRadius: 24,
    borderTopRightRadius: 24,
    borderTopWidth: 1,
    overflow: 'hidden',
  },
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 18,
    paddingVertical: 15,
    borderBottomWidth: 1,
    gap: 12,
  },
  title: { fontSize: 16, fontWeight: '700', letterSpacing: -0.2 },
  subtitle: { fontSize: 12, marginTop: 2 },
  closeBtn: { padding: 4 },
  loadingBox: { paddingVertical: 56, alignItems: 'center' },
  body: { padding: 16, paddingBottom: 24 },
  infoStrip: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    gap: 8,
    paddingHorizontal: 12,
    paddingVertical: 10,
    borderRadius: 12,
    borderWidth: 1,
    borderLeftWidth: 3,
    marginBottom: 16,
  },
  infoText: { flex: 1, fontSize: 12, lineHeight: 17 },
  sectionEyebrow: {
    fontSize: 10,
    fontWeight: '700',
    letterSpacing: 0.7,
    marginBottom: 8,
    paddingHorizontal: 2,
  },
  chipWrap: { flexDirection: 'row', flexWrap: 'wrap', gap: 7 },
  chipBtn: {
    paddingHorizontal: 12,
    paddingVertical: 8,
    borderRadius: 10,
  },
  customChip: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 5,
  },
  chipText: { fontSize: 12, fontWeight: '600' },
  customRow: {
    flexDirection: 'row',
    gap: 8,
    marginTop: 10,
  },
  customInput: {
    flex: 1,
    minWidth: 0,
    height: 40,
    borderRadius: 10,
    borderWidth: 1,
    paddingHorizontal: 12,
    fontSize: 12,
    fontWeight: '500',
  },
  customAddBtn: {
    width: 40,
    height: 40,
    borderRadius: 10,
    borderWidth: 1,
    justifyContent: 'center',
    alignItems: 'center',
  },
  hairlineList: {
    borderRadius: 14,
    borderWidth: 1,
    overflow: 'hidden',
  },
  chronicRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 14,
    paddingVertical: 12,
    gap: 10,
  },
  chronicLabel: { flex: 1, minWidth: 0, fontSize: 13, fontWeight: '600' },
  checkBox: {
    width: 20,
    height: 20,
    borderRadius: 6,
    borderWidth: 1.5,
    justifyContent: 'center',
    alignItems: 'center',
  },
  footer: {
    padding: 14,
    borderTopWidth: 1,
  },
  saveBtn: {
    height: 46,
    borderRadius: 12,
    justifyContent: 'center',
    alignItems: 'center',
  },
  saveBtnText: { fontSize: 14, fontWeight: '700' },
});

import React, { useState, useEffect } from 'react';
import {
  View,
  Text,
  StyleSheet,
  ScrollView,
  Pressable,
  Switch,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { Feather } from '@expo/vector-icons';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';
import { getCardElevation } from '../theme/colors';
import { useToast } from '../context/ToastContext';
import ApiConfigModal from '../components/ApiConfigModal';
import HealthProfileModal from '../components/HealthProfileModal';
import { calculateTargetTimeline, getDynamicGoalMode } from '../utils/nutritionUtils';
import { formatHealthProfileSummary } from '../utils/foodMeta';

/**
 * Profil Ekranı
 * - Üstte koyu obsidyen monogram başlık kartı.
 * - Vücut ve Metabolizma Analizi tek yüzey içinde 1px dikey/yatay hairline ayrımlarla.
 * - Apple Settings tarzı tek gruplu ayarlar listesi + bağımsız Sağlık Profili Modalı.
 */
export default function ProfileScreen({ navigation }) {
  const { user, profile, logout, refreshProfile } = useAuth();
  const { colors, isDark, toggleTheme } = useTheme();
  const { showToast } = useToast();
  const [showApiModal, setShowApiModal] = useState(false);
  const [showHealthModal, setShowHealthModal] = useState(false);

  useEffect(() => {
    const unsubscribe = navigation.addListener('focus', () => {
      refreshProfile().catch(() => {});
    });
    return unsubscribe;
  }, [navigation, refreshProfile]);

  const handleLogout = async () => {
    await logout();
    showToast('Oturum kapatıldı', 'info');
  };

  const goalTitle = getDynamicGoalMode(
    profile?.currentWeight,
    profile?.targetWeight,
    profile?.goal
  );
  const timeline = calculateTargetTimeline(profile);

  const targetProtein = Math.round(profile?.targetProteinGrams ?? profile?.targetProtein ?? 0);
  const targetCarbs = Math.round(profile?.targetCarbsGrams ?? profile?.targetCarbs ?? 0);
  const targetFat = Math.round(profile?.targetFatGrams ?? profile?.targetFat ?? 0);

  const initials = `${(user?.name || 'O')[0] || ''}${(user?.surname || '')[0] || ''}`.toUpperCase();
  const isAdmin = user?.role === 'ADMIN';

  const openEditProfile = () => {
    navigation.navigate('Onboarding', { mode: 'edit' });
  };

  const healthSummary = formatHealthProfileSummary(
    profile?.allergies,
    profile?.chronicConditions
  );

  return (
    <SafeAreaView style={[styles.safeArea, { backgroundColor: colors.bg }]} edges={['top']}>
      {/* Minimal Header */}
      <View
        style={[
          styles.header,
          { backgroundColor: colors.bg, borderBottomColor: colors.border },
        ]}
      >
        <Text style={[styles.headerTitle, { color: colors.textPrimary }]}>Profil</Text>
      </View>

      <ScrollView
        contentContainerStyle={styles.scrollContent}
        showsVerticalScrollIndicator={false}
      >
        {/* 1. TEMA UYUMLU PROFİL ÜST BLOĞU */}
        <View
          style={[
            styles.heroCard,
            { backgroundColor: colors.heroBg, borderColor: colors.heroBorder },
            getCardElevation(colors),
          ]}
        >
          <View style={[styles.monogramCircle, { backgroundColor: colors.primary }]}>
            <Text style={[styles.monogramText, { color: colors.primaryOn }]}>
              {initials || 'OM'}
            </Text>
          </View>

          <View style={[styles.heroInfo, { minWidth: 0 }]}>
            <Text style={[styles.heroName, { color: colors.heroText }]} numberOfLines={1}>
              {user?.name} {user?.surname}
            </Text>
            <Text style={[styles.heroEmail, { color: colors.heroTextMuted }]} numberOfLines={1}>
              {user?.email}
            </Text>
          </View>

          {isAdmin && (
            <View
              style={[
                styles.roleTag,
                { borderColor: colors.primary, backgroundColor: colors.primaryBg },
              ]}
            >
              <Text style={[styles.roleTagText, { color: colors.primary }]}>ADMIN</Text>
            </View>
          )}
        </View>

        {/* 2. Vücut ve Metabolizma Analizi (Sıfır kutu içinde kutu) */}
        {profile && (
          <View
            style={[
              styles.surfaceCard,
              { backgroundColor: colors.surface, borderColor: colors.border },
              getCardElevation(colors),
            ]}
          >
            <View style={styles.sectionHeaderRow}>
              <Text style={[styles.sectionTitle, { color: colors.textPrimary }]}>
                Vücut ve Metabolizma
              </Text>
              <Pressable
                style={({ pressed }) => ({ opacity: pressed ? 0.6 : 1 })}
                onPress={openEditProfile}
                hitSlop={8}
              >
                <Text style={[styles.editLink, { color: colors.primary }]}>Güncelle</Text>
              </Pressable>
            </View>

            {/* 4 Sütunlu Tek Metrik Şeridi (1px dikey hairline ayraçlı) */}
            <View
              style={[
                styles.fourColStrip,
                { borderTopColor: colors.borderSubtle, borderBottomColor: colors.borderSubtle },
              ]}
            >
              <View style={styles.metricCol}>
                <Text style={[styles.metricLbl, { color: colors.textSubtle }]}>Mevcut</Text>
                <Text style={[styles.metricVal, { color: colors.textPrimary }]}>
                  {profile.currentWeight} kg
                </Text>
              </View>
              <View style={[styles.vertDivider, { backgroundColor: colors.borderSubtle }]} />
              <View style={styles.metricCol}>
                <Text style={[styles.metricLbl, { color: colors.textSubtle }]}>Hedef</Text>
                <Text style={[styles.metricVal, { color: colors.primary }]}>
                  {profile.targetWeight} kg
                </Text>
              </View>
              <View style={[styles.vertDivider, { backgroundColor: colors.borderSubtle }]} />
              <View style={styles.metricCol}>
                <Text style={[styles.metricLbl, { color: colors.textSubtle }]}>Boy</Text>
                <Text style={[styles.metricVal, { color: colors.textPrimary }]}>
                  {profile.height} cm
                </Text>
              </View>
              <View style={[styles.vertDivider, { backgroundColor: colors.borderSubtle }]} />
              <View style={styles.metricCol}>
                <Text style={[styles.metricLbl, { color: colors.textSubtle }]}>Yaş</Text>
                <Text style={[styles.metricVal, { color: colors.textPrimary }]}>
                  {profile.age}
                </Text>
              </View>
            </View>

            {/* Hairline Anahtar-Değer Satırları */}
            {[
              { label: 'Hedef Programı', value: goalTitle, color: colors.textPrimary },
              {
                label: 'Günlük Kalori Hedefi',
                value: `${Math.round(profile.targetKcal || 2000)} kcal`,
                color: colors.textPrimary,
              },
              {
                label: 'Makro Dağılımı',
                value: `P ${targetProtein}g • K ${targetCarbs}g • Y ${targetFat}g`,
                color: colors.textPrimary,
              },
              {
                label: 'Haftalık Telafi',
                value: profile.calorieBankingEnabled ? 'Aktif' : 'Kapalı',
                color: profile.calorieBankingEnabled ? colors.primary : colors.textSecondary,
              },
              {
                label: 'Tahmini Varış',
                value: timeline.timelineText,
                color: colors.primary,
              },
            ].map((row, idx) => (
              <View
                key={row.label}
                style={[
                  styles.kvRow,
                  idx > 0 && { borderTopWidth: 1, borderTopColor: colors.borderSubtle },
                ]}
              >
                <Text style={[styles.kvLabel, { color: colors.textSecondary }]}>{row.label}</Text>
                <Text style={[styles.kvValue, { color: row.color }]} numberOfLines={1}>
                  {row.value}
                </Text>
              </View>
            ))}
          </View>
        )}

        {/* 3. Apple Settings Tarzı Tek Gruplu Ayarlar ve Tercihler Kartı */}
        <Text style={[styles.groupEyebrow, { color: colors.textSubtle }]}>
          AYARLAR VE TERCİHLER
        </Text>
        <View
          style={[
            styles.settingsGroup,
            { backgroundColor: colors.surface, borderColor: colors.border },
            getCardElevation(colors),
          ]}
        >
          {/* Tema */}
          <View style={styles.settingRow}>
            <Feather
              name={isDark ? 'moon' : 'sun'}
              size={17}
              color={colors.textSecondary}
            />
            <View style={styles.settingMid}>
              <Text style={[styles.settingTitle, { color: colors.textPrimary }]}>
                Karanlık Tema
              </Text>
              <Text style={[styles.settingSub, { color: colors.textSubtle }]}>
                {isDark ? 'Gece görünümü aktif' : 'Gündüz görünümü aktif'}
              </Text>
            </View>
            <Switch
              value={isDark}
              onValueChange={toggleTheme}
              trackColor={{ false: colors.borderDark, true: colors.primary }}
              thumbColor="#FFFFFF"
            />
          </View>

          {/* Hedef & Fiziksel Bilgiler */}
          <Pressable
            style={({ pressed }) => [
              styles.settingRow,
              { borderTopWidth: 1, borderTopColor: colors.borderSubtle, opacity: pressed ? 0.65 : 1 },
            ]}
            onPress={openEditProfile}
          >
            <Feather name="sliders" size={17} color={colors.textSecondary} />
            <View style={styles.settingMid}>
              <Text style={[styles.settingTitle, { color: colors.textPrimary }]}>
                Hedef ve Fiziksel Bilgileri Güncelle
              </Text>
              <Text style={[styles.settingSub, { color: colors.textSubtle }]}>
                Ölçüler, aktivite ve kalori hedefleri
              </Text>
            </View>
            <Feather name="chevron-right" size={16} color={colors.textSubtle} />
          </Pressable>

          {/* Alerji & Kronik Durum Özeti */}
          <Pressable
            style={({ pressed }) => [
              styles.settingRow,
              { borderTopWidth: 1, borderTopColor: colors.borderSubtle, opacity: pressed ? 0.65 : 1 },
            ]}
            onPress={() => setShowHealthModal(true)}
          >
            <Feather name="shield" size={17} color={colors.textSecondary} />
            <View style={styles.settingMid}>
              <Text style={[styles.settingTitle, { color: colors.textPrimary }]}>
                Alerji ve Sağlık Profili
              </Text>
              <Text style={[styles.settingSub, { color: colors.textSubtle }]} numberOfLines={1}>
                {healthSummary}
              </Text>
            </View>
            <Feather name="chevron-right" size={16} color={colors.textSubtle} />
          </Pressable>

          {/* Haftalık Analiz Kısayolu */}
          <Pressable
            style={({ pressed }) => [
              styles.settingRow,
              { borderTopWidth: 1, borderTopColor: colors.borderSubtle, opacity: pressed ? 0.65 : 1 },
            ]}
            onPress={() => navigation.navigate('Analytics')}
          >
            <Feather name="bar-chart-2" size={17} color={colors.textSecondary} />
            <View style={styles.settingMid}>
              <Text style={[styles.settingTitle, { color: colors.textPrimary }]}>
                Haftalık Analiz ve Telafi
              </Text>
              <Text style={[styles.settingSub, { color: colors.textSubtle }]}>
                7 günlük rapor, kilo trendi ve Calorie Banking
              </Text>
            </View>
            <Feather name="chevron-right" size={16} color={colors.textSubtle} />
          </Pressable>

          {/* Yönetici Paneli */}
          {isAdmin && (
            <Pressable
              style={({ pressed }) => [
                styles.settingRow,
                { borderTopWidth: 1, borderTopColor: colors.borderSubtle, opacity: pressed ? 0.65 : 1 },
              ]}
              onPress={() => navigation.navigate('Admin')}
            >
              <Feather name="database" size={17} color={colors.textSecondary} />
              <View style={styles.settingMid}>
                <Text style={[styles.settingTitle, { color: colors.textPrimary }]}>
                  Yönetici Besin Kütüphanesi
                </Text>
                <Text style={[styles.settingSub, { color: colors.textSubtle }]}>
                  Yayındaki besinler ve hazır katalog havuzu
                </Text>
              </View>
              <Feather name="chevron-right" size={16} color={colors.textSubtle} />
            </Pressable>
          )}

          {/* Sunucu Bağlantısı */}
          <Pressable
            style={({ pressed }) => [
              styles.settingRow,
              { borderTopWidth: 1, borderTopColor: colors.borderSubtle, opacity: pressed ? 0.65 : 1 },
            ]}
            onPress={() => setShowApiModal(true)}
          >
            <Feather name="server" size={17} color={colors.textSecondary} />
            <View style={styles.settingMid}>
              <Text style={[styles.settingTitle, { color: colors.textPrimary }]}>
                Sunucu Bağlantısı
              </Text>
              <Text style={[styles.settingSub, { color: colors.textSubtle }]}>
                API adresi ve bağlantı testi
              </Text>
            </View>
            <Feather name="chevron-right" size={16} color={colors.textSubtle} />
          </Pressable>

          {/* Oturumu Kapat */}
          <Pressable
            style={({ pressed }) => [
              styles.settingRow,
              { borderTopWidth: 1, borderTopColor: colors.borderSubtle, opacity: pressed ? 0.65 : 1 },
            ]}
            onPress={handleLogout}
          >
            <Feather name="log-out" size={17} color={colors.danger} />
            <View style={styles.settingMid}>
              <Text style={[styles.settingTitle, { color: colors.danger }]}>Oturumu Kapat</Text>
            </View>
          </Pressable>
        </View>

        <Text style={[styles.versionText, { color: colors.textSubtle }]}>
          OptiMeal
        </Text>
      </ScrollView>

      <HealthProfileModal
        visible={showHealthModal}
        onClose={() => setShowHealthModal(false)}
        initialProfile={profile}
      />

      <ApiConfigModal
        visible={showApiModal}
        onClose={() => setShowApiModal(false)}
      />
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  safeArea: { flex: 1 },
  header: {
    paddingHorizontal: 18,
    paddingVertical: 12,
    borderBottomWidth: 1,
  },
  headerTitle: {
    fontSize: 18,
    fontWeight: '700',
    letterSpacing: -0.3,
  },
  scrollContent: {
    paddingHorizontal: 16,
    paddingTop: 12,
    paddingBottom: 36,
  },
  // Obsidian Hero Profile Header
  heroCard: {
    flexDirection: 'row',
    alignItems: 'center',
    borderRadius: 24,
    padding: 18,
    borderWidth: 1,
    marginBottom: 12,
    gap: 14,
  },
  monogramCircle: {
    width: 48,
    height: 48,
    borderRadius: 24,
    justifyContent: 'center',
    alignItems: 'center',
  },
  monogramText: {
    fontSize: 17,
    fontWeight: '800',
    letterSpacing: 0.4,
  },
  heroInfo: { flex: 1 },
  heroName: { fontSize: 17, fontWeight: '700', letterSpacing: -0.2 },
  heroEmail: { fontSize: 12, marginTop: 2 },
  roleTag: {
    paddingHorizontal: 8,
    paddingVertical: 3,
    borderRadius: 999,
    borderWidth: 1,
  },
  roleTagText: { fontSize: 10, fontWeight: '700', letterSpacing: 0.5 },
  // Body & Metabolism Card
  surfaceCard: {
    borderRadius: 18,
    paddingHorizontal: 16,
    paddingTop: 14,
    paddingBottom: 6,
    borderWidth: 1,
    marginBottom: 18,
  },
  sectionHeaderRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginBottom: 12,
  },
  sectionTitle: { fontSize: 15, fontWeight: '700', letterSpacing: -0.2 },
  editLink: { fontSize: 13, fontWeight: '600' },
  fourColStrip: {
    flexDirection: 'row',
    alignItems: 'center',
    borderTopWidth: 1,
    borderBottomWidth: 1,
    paddingVertical: 12,
  },
  metricCol: { flex: 1, alignItems: 'center' },
  vertDivider: { width: 1, height: 26 },
  metricLbl: { fontSize: 11, fontWeight: '500' },
  metricVal: {
    fontSize: 14,
    fontWeight: '700',
    marginTop: 2,
    fontVariant: ['tabular-nums'],
  },
  kvRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingVertical: 11,
    gap: 10,
  },
  kvLabel: { fontSize: 13, fontWeight: '500' },
  kvValue: {
    fontSize: 13,
    fontWeight: '600',
    fontVariant: ['tabular-nums'],
    flexShrink: 1,
    textAlign: 'right',
  },
  // Apple Settings Group
  groupEyebrow: {
    fontSize: 11,
    fontWeight: '600',
    letterSpacing: 0.6,
    paddingHorizontal: 6,
    marginBottom: 8,
  },
  settingsGroup: {
    borderRadius: 18,
    borderWidth: 1,
    overflow: 'hidden',
    marginBottom: 16,
  },
  settingRow: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingHorizontal: 16,
    paddingVertical: 13,
    gap: 13,
  },
  settingMid: { flex: 1 },
  settingTitle: { fontSize: 14, fontWeight: '600' },
  settingSub: { fontSize: 11, marginTop: 1 },
  versionText: {
    textAlign: 'center',
    fontSize: 11,
    fontWeight: '500',
  },
});

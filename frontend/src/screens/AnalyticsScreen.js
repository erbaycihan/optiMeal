import React, { useState, useEffect, useCallback } from 'react';
import {
  View,
  Text,
  TextInput,
  StyleSheet,
  ScrollView,
  Pressable,
  Switch,
  RefreshControl,
  ActivityIndicator,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { Feather } from '@expo/vector-icons';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';
import { getCardElevation } from '../theme/colors';
import { useToast } from '../context/ToastContext';
import { analyticsApi, profileApi } from '../api/services';
import {
  formatShortDayLabel,
  formatTurkishDate,
  getLocalDateIso,
  shiftDateIso,
  getCalendarWeekRange,
} from '../utils/foodMeta';

/**
 * Haftalık Analiz (Pazartesi–Pazar Takvim Haftası), Calorie Banking ve Kilo Geçmişi Ekranı
 */
export default function AnalyticsScreen({ navigation }) {
  const { refreshProfile } = useAuth();
  const { colors } = useTheme();
  const { showToast } = useToast();

  const todayIso = getLocalDateIso();
  const [selectedWeekDate, setSelectedWeekDate] = useState(todayIso);

  const [weeklyData, setWeeklyData] = useState(null);
  const [bankingData, setBankingData] = useState(null);
  const [weightLogs, setWeightLogs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [togglingBanking, setTogglingBanking] = useState(false);

  const [weightInput, setWeightInput] = useState('');
  const [noteInput, setNoteInput] = useState('');
  const [savingWeight, setSavingWeight] = useState(false);

  const loadAnalytics = useCallback(
    async (silent = false) => {
      try {
        if (!silent) setLoading(true);
        const [weeklyRes, bankingRes, weightRes] = await Promise.all([
          analyticsApi.getWeekly(selectedWeekDate),
          analyticsApi.getCalorieBanking(selectedWeekDate),
          profileApi.getWeightHistory(),
        ]);
        setWeeklyData(weeklyRes);
        setBankingData(bankingRes);
        setWeightLogs(Array.isArray(weightRes) ? weightRes : []);
      } catch (err) {
        showToast('Analiz verileri yüklenemedi', 'error');
      } finally {
        setLoading(false);
        setRefreshing(false);
      }
    },
    [selectedWeekDate, showToast]
  );

  useEffect(() => {
    loadAnalytics();
  }, [loadAnalytics]);

  useEffect(() => {
    const unsubscribe = navigation.addListener('focus', () => {
      loadAnalytics(true);
    });
    return unsubscribe;
  }, [navigation, loadAnalytics]);

  const handlePrevWeek = () => setSelectedWeekDate((prev) => shiftDateIso(prev, -7));
  const handleNextWeek = () => setSelectedWeekDate((prev) => shiftDateIso(prev, 7));
  const handleCurrentWeek = () => setSelectedWeekDate(getLocalDateIso());

  const handleToggleBanking = async (nextVal) => {
    if (togglingBanking) return;
    setTogglingBanking(true);
    try {
      const updated = await analyticsApi.toggleCalorieBanking({
        enabled: nextVal,
        date: selectedWeekDate,
      });
      setBankingData(updated);
      const [freshWeekly, freshBanking] = await Promise.all([
        analyticsApi.getWeekly(selectedWeekDate),
        analyticsApi.getCalorieBanking(selectedWeekDate).catch(() => updated),
        refreshProfile().catch(() => null),
      ]);
      setWeeklyData(freshWeekly);
      if (freshBanking) {
        setBankingData(freshBanking);
      }
      const effTarget = freshBanking?.effectiveTargetKcal ?? updated.effectiveTargetKcal;
      const baseTarget = freshBanking?.baseTargetKcal ?? updated.baseTargetKcal;
      showToast(
        nextVal ? 'Haftalık Kalori Telafisi açıldı' : 'Haftalık Kalori Telafisi kapatıldı',
        'success',
        nextVal
          ? `Etkin hedef: ${effTarget} kcal`
          : `Baz günlük hedef aktif: ${baseTarget} kcal`
      );
    } catch (err) {
      showToast('Telafi modu güncellenemedi', 'error');
    } finally {
      setTogglingBanking(false);
    }
  };

  const handleSaveWeightLog = async () => {
    const parsed = parseFloat(String(weightInput).replace(',', '.'));
    if (isNaN(parsed) || parsed < 25 || parsed > 350) {
      showToast(
        'Geçersiz kilo değeri',
        'warning',
        'Lütfen 25 ile 350 kg arasında geçerli bir değer girin.'
      );
      return;
    }

    setSavingWeight(true);
    try {
      await profileApi.recordWeightLog({
        weightKg: parsed,
        recordedDate: todayIso,
        note: noteInput.trim() || undefined,
      });
      setWeightInput('');
      setNoteInput('');
      await Promise.all([loadAnalytics(true), refreshProfile().catch(() => {})]);
      showToast('Kilo kaydı eklendi', 'success', `${parsed} kg profilinize işlendi.`);
    } catch (err) {
      showToast(
        'Kilo kaydedilemedi',
        'error',
        err.response?.data?.message || 'Lütfen tekrar deneyin.'
      );
    } finally {
      setSavingWeight(false);
    }
  };

  const summary = weeklyData?.summary || {};
  const days = weeklyData?.days || [];
  const weightTrend = weeklyData?.weightTrend || {};
  const logsChronological = weightLogs.length > 0 ? weightLogs : weightTrend.logs || [];

  const totalChange =
    weightTrend.totalChangeKg !== undefined && weightTrend.totalChangeKg !== null
      ? Number(weightTrend.totalChangeKg)
      : logsChronological.length >= 2
      ? Number(logsChronological[logsChronological.length - 1].weightKg) -
        Number(logsChronological[0].weightKg)
      : 0;

  const formattedChange =
    Math.abs(totalChange) < 0.05
      ? '0.0 kg'
      : `${totalChange > 0 ? '+' : ''}${totalChange.toFixed(1)} kg`;

  const formatAdj = (val) => {
    const num = Math.round(val || 0);
    if (num === 0) return '0 kcal';
    return `${num > 0 ? '+' : ''}${num} kcal`;
  };

  // Mini kilo trend çubuk verileri (son 7 kayıt)
  const chartLogs = logsChronological.slice(-7);
  const chartMin =
    chartLogs.length > 0 ? Math.min(...chartLogs.map((l) => Number(l.weightKg) || 0)) : 0;
  const chartMax =
    chartLogs.length > 0 ? Math.max(...chartLogs.map((l) => Number(l.weightKg) || 0)) : 0;
  const chartSpan = Math.max(0.5, chartMax - chartMin);

  const fallbackRange = getCalendarWeekRange(selectedWeekDate);
  const weekStartIso = weeklyData?.weekStartDate || weeklyData?.startDate || fallbackRange.mondayIso;
  const weekEndIso = weeklyData?.weekEndDate || weeklyData?.endDate || fallbackRange.sundayIso;
  const isCurrentWeek =
    weeklyData?.isCurrentWeek !== undefined
      ? Boolean(weeklyData.isCurrentWeek)
      : fallbackRange.isCurrentWeek;
  const weekRangeLabel = `${formatTurkishDate(weekStartIso, { day: 'numeric', month: 'short' })} – ${formatTurkishDate(weekEndIso, { day: 'numeric', month: 'short' })}`;

  return (
    <SafeAreaView style={[styles.safeArea, { backgroundColor: colors.bg }]} edges={['top']}>
      {/* Minimal Header */}
      <View
        style={[
          styles.header,
          { backgroundColor: colors.bg, borderBottomColor: colors.border },
        ]}
      >
        <Text style={[styles.headerTitle, { color: colors.textPrimary }]}>Analiz</Text>
        <Pressable
          style={({ pressed }) => [styles.refreshBtn, { opacity: pressed ? 0.55 : 1 }]}
          onPress={() => {
            setRefreshing(true);
            loadAnalytics(true);
          }}
          hitSlop={8}
        >
          <Feather name="refresh-cw" size={16} color={colors.textSecondary} />
        </Pressable>
      </View>

      {/* Pazartesi–Pazar Takvim Haftası Seçici Çubuğu */}
      <View
        style={[
          styles.weekBar,
          { backgroundColor: colors.surface, borderBottomColor: colors.border },
        ]}
      >
        <Pressable
          style={({ pressed }) => [styles.weekArrowBtn, { opacity: pressed ? 0.5 : 1 }]}
          onPress={handlePrevWeek}
          hitSlop={10}
          accessibilityLabel="Önceki Hafta"
        >
          <Feather name="chevron-left" size={19} color={colors.textPrimary} />
        </Pressable>

        <View style={styles.weekCenterWrap}>
          <Text style={[styles.weekRangeText, { color: colors.textPrimary }]}>
            {weekRangeLabel}
          </Text>
          {!isCurrentWeek && (
            <Pressable
              style={({ pressed }) => [
                styles.returnWeekPill,
                { backgroundColor: colors.primaryBg, opacity: pressed ? 0.7 : 1 },
              ]}
              onPress={handleCurrentWeek}
              hitSlop={6}
            >
              <Text style={[styles.returnWeekText, { color: colors.primary }]}>
                Bu Haftaya Dön
              </Text>
            </Pressable>
          )}
        </View>

        <Pressable
          style={({ pressed }) => [styles.weekArrowBtn, { opacity: pressed ? 0.5 : 1 }]}
          onPress={handleNextWeek}
          hitSlop={10}
          accessibilityLabel="Sonraki Hafta"
        >
          <Feather name="chevron-right" size={19} color={colors.textPrimary} />
        </Pressable>
      </View>

      {loading && !weeklyData ? (
        <View style={styles.centerBox}>
          <ActivityIndicator size="large" color={colors.primary} />
          <Text style={[styles.loadingText, { color: colors.textSecondary }]}>
            Haftalık analiz yükleniyor...
          </Text>
        </View>
      ) : (
        <ScrollView
          contentContainerStyle={styles.scrollContent}
          keyboardShouldPersistTaps="handled"
          showsVerticalScrollIndicator={false}
          refreshControl={
            <RefreshControl
              refreshing={refreshing}
              onRefresh={() => {
                setRefreshing(true);
                loadAnalytics(true);
              }}
              colors={[colors.primary]}
              tintColor={colors.primary}
            />
          }
        >
          {/* 1. HAFTALIK PERFORMANS HERO BLOĞU */}
          <View
            style={[
              styles.heroCard,
              { backgroundColor: colors.heroBg, borderColor: colors.heroBorder },
              getCardElevation(colors),
            ]}
          >
            <View style={styles.heroTopRow}>
              <Text style={[styles.heroEyebrow, { color: colors.heroTextMuted }]}>
                Takvim Haftası (Pzt–Paz)
              </Text>
              <Text style={[styles.heroRange, { color: colors.heroTextMuted }]}>
                {weekRangeLabel}
              </Text>
            </View>

            {/* Büyük 2 Ana KPI: Haftalık Uyum + Ortalama Skor */}
            <View style={styles.heroPrimaryRow}>
              <View style={styles.heroKpiCol}>
                <Text style={[styles.heroBigNum, { color: colors.heroAccent }]}>
                  %{Math.round(summary.adherenceRatePercent || 0)}
                </Text>
                <Text style={[styles.heroKpiLabel, { color: colors.heroTextMuted }]}>
                  Haftalık Uyum • {summary.targetMetDaysCount || 0}/7 gün
                </Text>
              </View>

              <View style={[styles.heroVertDivider, { backgroundColor: colors.heroBorder }]} />

              <View style={styles.heroKpiCol}>
                <Text style={[styles.heroBigNum, { color: colors.heroText }]}>
                  {Math.round(summary.avgScore || 0)}
                  <Text style={[styles.heroBigDenom, { color: colors.heroTextMuted }]}>/100</Text>
                </Text>
                <Text style={[styles.heroKpiLabel, { color: colors.heroTextMuted }]}>
                  {(summary.activeDaysCount || 0) === 0
                    ? 'Bu hafta henüz kayıt yok'
                    : `Ortalama Skor • ${summary.activeDaysCount} aktif gün`}
                </Text>
              </View>
            </View>

            {/* İnce Ayırıcı + 3 Ortalama Sütun */}
            <View style={[styles.heroAvgStrip, { borderTopColor: colors.heroBorder }]}>
              <View style={styles.heroAvgCol}>
                <Text style={[styles.heroAvgLbl, { color: colors.heroTextMuted }]}>Ort. Kalori</Text>
                <Text style={[styles.heroAvgVal, { color: colors.heroText }]}>
                  {Math.round(summary.avgKcal || 0)} kcal
                </Text>
              </View>
              <View style={[styles.heroAvgDivider, { backgroundColor: colors.heroBorder }]} />
              <View style={styles.heroAvgCol}>
                <Text style={[styles.heroAvgLbl, { color: colors.heroTextMuted }]}>Ort. Protein</Text>
                <Text style={[styles.heroAvgVal, { color: colors.heroText }]}>
                  {Math.round(summary.avgProtein || 0)}g
                </Text>
              </View>
              <View style={[styles.heroAvgDivider, { backgroundColor: colors.heroBorder }]} />
              <View style={styles.heroAvgCol}>
                <Text style={[styles.heroAvgLbl, { color: colors.heroTextMuted }]}>Ort. Su</Text>
                <Text style={[styles.heroAvgVal, { color: colors.heroText }]}>
                  {Math.round(summary.avgWaterMl || 0)} ml
                </Text>
              </View>
            </View>
          </View>

          {/* 2. CALORIE BANKING (HAFTALIK TELAFİ MODU) KARTI */}
          {bankingData && (
            <View
              style={[
                styles.surfaceCard,
                { backgroundColor: colors.surface, borderColor: colors.border },
                getCardElevation(colors),
              ]}
            >
              <View style={styles.cardHeaderRow}>
                <View style={{ flex: 1 }}>
                  <Text style={[styles.cardTitle, { color: colors.textPrimary }]}>
                    Haftalık Kalori Telafisi
                  </Text>
                  <Text style={[styles.cardSub, { color: colors.textSecondary }]}>
                    {bankingData.weekStart && bankingData.weekEnd
                      ? `${formatShortDayLabel(bankingData.weekStart)} – ${formatShortDayLabel(bankingData.weekEnd)}`
                      : 'Pazartesi – Pazar bütçe dengeleme'}
                  </Text>
                </View>

                <Switch
                  value={Boolean(bankingData.enabled)}
                  onValueChange={handleToggleBanking}
                  disabled={togglingBanking}
                  trackColor={{ false: colors.borderDark, true: colors.primary }}
                  thumbColor="#FFFFFF"
                />
              </View>

              {bankingData.previewMessage ? (
                <Text style={[styles.previewMessage, { color: colors.textSecondary }]}>
                  {bankingData.previewMessage}
                </Text>
              ) : null}

              {/* 3 Sütunlu Tek Metrik Şeridi (Sıfır kutu içinde kutu) */}
              <View
                style={[
                  styles.threeColStrip,
                  { borderTopColor: colors.borderSubtle, borderBottomColor: colors.borderSubtle },
                ]}
              >
                <View style={styles.stripCol}>
                  <Text style={[styles.stripLbl, { color: colors.textSubtle }]}>Baz Hedef</Text>
                  <Text style={[styles.stripVal, { color: colors.textPrimary }]}>
                    {bankingData.baseTargetKcal} kcal
                  </Text>
                </View>
                <View style={[styles.stripVertDiv, { backgroundColor: colors.borderSubtle }]} />
                <View style={styles.stripCol}>
                  <Text style={[styles.stripLbl, { color: colors.textSubtle }]}>Etkin Hedef</Text>
                  <Text style={[styles.stripVal, { color: colors.primary }]}>
                    {bankingData.effectiveTargetKcal} kcal
                  </Text>
                </View>
                <View style={[styles.stripVertDiv, { backgroundColor: colors.borderSubtle }]} />
                <View style={styles.stripCol}>
                  <Text style={[styles.stripLbl, { color: colors.textSubtle }]}>Telafi</Text>
                  <Text
                    style={[
                      styles.stripVal,
                      {
                        color:
                          bankingData.appliedAdjustmentKcal < 0
                            ? colors.fat
                            : bankingData.appliedAdjustmentKcal > 0
                            ? colors.primary
                            : colors.textPrimary,
                      },
                    ]}
                  >
                    {formatAdj(bankingData.appliedAdjustmentKcal)}
                  </Text>
                </View>
              </View>

              {/* Güvenlik Tabanı Notu (Sol tarafı 3px vurgu şeritli, pastel dolgusuz) */}
              {bankingData.safetyFloorApplied && (
                <View
                  style={[
                    styles.leftAccentNote,
                    { borderLeftColor: colors.warning },
                  ]}
                >
                  <Text style={[styles.leftAccentNoteText, { color: colors.textPrimary }]}>
                    Güvenli kalori tabanı uygulandı (alt sınır: {bankingData.safetyFloorKcal} kcal/gün).
                  </Text>
                </View>
              )}

              <Text style={[styles.footnote, { color: colors.textSubtle }]}>
                Haftalık bütçe {bankingData.weeklyBudgetKcal} kcal • Sapma{' '}
                {formatAdj(bankingData.accumulatedDeltaKcal)} • Kalan gün{' '}
                {bankingData.remainingDaysIncludingToday}
              </Text>
            </View>
          )}

          {/* 3. 7 GÜNLÜK KALORİ & SKOR ÇUBUKLARI (Tek yüzey içinde 1px hairline 7 satır) */}
          <View
            style={[
              styles.surfaceCard,
              { backgroundColor: colors.surface, borderColor: colors.border },
              getCardElevation(colors),
            ]}
          >
            <View style={styles.cardHeaderRow}>
              <Text style={[styles.cardTitle, { color: colors.textPrimary }]}>
                Günlük Kalori ve Skor
              </Text>
              <Text style={[styles.cardSub, { color: colors.textSubtle }]}>
                Ort. K {Math.round(summary.avgCarbs || 0)}g • Y {Math.round(summary.avgFat || 0)}g
              </Text>
            </View>

            <View style={[styles.rowsGroup, { borderTopColor: colors.borderSubtle }]}>
              {days.map((day, idx) => {
                const consumed = Math.round(day.consumedKcal || 0);
                const target = Math.round(day.targetKcal || 2000);
                const pct = target > 0 ? Math.min(100, Math.round((consumed / target) * 100)) : 0;
                const isOver = consumed > target * 1.1;
                const isTodayRow = day.date === todayIso;
                const barColor =
                  consumed === 0
                    ? colors.borderDark
                    : day.targetMet
                    ? colors.primary
                    : isOver
                    ? colors.protein
                    : colors.fat;

                return (
                  <View
                    key={day.date}
                    style={[
                      styles.dayRow,
                      idx > 0 && { borderTopWidth: 1, borderTopColor: colors.borderSubtle },
                    ]}
                  >
                    <View style={styles.dayTopLine}>
                      <View style={styles.dayLabelWrap}>
                        <Text
                          style={[
                            styles.dayLabel,
                            { color: isTodayRow ? colors.primary : colors.textPrimary },
                          ]}
                        >
                          {formatShortDayLabel(day.date)}
                        </Text>
                        {isTodayRow && (
                          <View style={[styles.todayBadge, { backgroundColor: colors.primaryBg }]}>
                            <Text style={[styles.todayBadgeText, { color: colors.primary }]}>
                              Bugün
                            </Text>
                          </View>
                        )}
                      </View>

                      <View style={styles.dayMetricsRight}>
                        <Text style={[styles.dayKcal, { color: colors.textSecondary }]}>
                          <Text style={{ color: colors.textPrimary, fontWeight: '700' }}>
                            {consumed}
                          </Text>{' '}
                          / {target} kcal
                        </Text>
                        <Text
                          style={[
                            styles.dayScoreNum,
                            {
                              color:
                                (day.dailyScore || 0) >= 75
                                  ? colors.primary
                                  : colors.textSubtle,
                            },
                          ]}
                        >
                          {day.dailyScore || 0}p
                        </Text>
                      </View>
                    </View>

                    <View style={[styles.dayBarTrack, { backgroundColor: colors.surfaceMuted }]}>
                      <View
                        style={[
                          styles.dayBarFill,
                          { width: `${pct}%`, backgroundColor: barColor },
                        ]}
                      />
                    </View>
                  </View>
                );
              })}
            </View>
          </View>

          {/* 4. KİLO GEÇMİŞİ VE HIZLI KAYIT (Tek yüzey) */}
          <View
            style={[
              styles.surfaceCard,
              { backgroundColor: colors.surface, borderColor: colors.border },
              getCardElevation(colors),
            ]}
          >
            <Text style={[styles.cardTitle, { color: colors.textPrimary, marginBottom: 10 }]}>
              Kilo Geçmişi
            </Text>

            {/* 3 Sütunlu Sade Metrik Şeridi */}
            <View
              style={[
                styles.threeColStrip,
                { borderTopColor: colors.borderSubtle, borderBottomColor: colors.borderSubtle },
              ]}
            >
              <View style={styles.stripCol}>
                <Text style={[styles.stripLbl, { color: colors.textSubtle }]}>Başlangıç</Text>
                <Text style={[styles.stripVal, { color: colors.textPrimary }]}>
                  {weightTrend.startWeightKg ? `${weightTrend.startWeightKg} kg` : '—'}
                </Text>
              </View>
              <View style={[styles.stripVertDiv, { backgroundColor: colors.borderSubtle }]} />
              <View style={styles.stripCol}>
                <Text style={[styles.stripLbl, { color: colors.textSubtle }]}>Güncel</Text>
                <Text style={[styles.stripVal, { color: colors.textPrimary }]}>
                  {weightTrend.latestWeightKg ? `${weightTrend.latestWeightKg} kg` : '—'}
                </Text>
              </View>
              <View style={[styles.stripVertDiv, { backgroundColor: colors.borderSubtle }]} />
              <View style={styles.stripCol}>
                <Text style={[styles.stripLbl, { color: colors.textSubtle }]}>Değişim</Text>
                <Text
                  style={[
                    styles.stripVal,
                    { color: totalChange <= 0 ? colors.primary : colors.fat },
                  ]}
                >
                  {formattedChange}
                </Text>
              </View>
            </View>

            {/* Harici Kütüphanesiz Mini Kilo Trend Çubuk/Nokta Görünümü */}
            {chartLogs.length >= 2 && (
              <View style={[styles.miniChartWrap, { borderBottomColor: colors.borderSubtle }]}>
                {chartLogs.map((log, i) => {
                  const val = Number(log.weightKg) || chartMin;
                  const norm = (val - chartMin) / chartSpan; // 0..1
                  const barHeight = Math.round(14 + norm * 34);
                  const isLatest = i === chartLogs.length - 1;
                  return (
                    <View key={log.id || `${log.recordedDate}-${i}`} style={styles.chartCol}>
                      <Text style={[styles.chartTopVal, { color: isLatest ? colors.primary : colors.textSubtle }]}>
                        {val.toFixed(1)}
                      </Text>
                      <View style={styles.chartTrackArea}>
                        <View
                          style={[
                            styles.chartDot,
                            { backgroundColor: isLatest ? colors.primary : colors.textSecondary },
                          ]}
                        />
                        <View
                          style={[
                            styles.chartStem,
                            {
                              height: barHeight,
                              backgroundColor: isLatest ? colors.primary : colors.surfaceMuted,
                            },
                          ]}
                        />
                      </View>
                      <Text style={[styles.chartDateLbl, { color: colors.textSubtle }]} numberOfLines={1}>
                        {String(log.recordedDate || '').slice(5)}
                      </Text>
                    </View>
                  );
                })}
              </View>
            )}

            {logsChronological.length === 0 ? (
              <Text style={[styles.emptyWeightHint, { color: colors.textSubtle }]}>
                Henüz kilo ölçümü bulunmuyor; ilk ölçümünü aşağıdan ekleyebilirsin.
              </Text>
            ) : null}

            {/* Kronolojik Kilo Kayıtları (Hairline satırlar) */}
            {logsChronological.length > 0 && (
              <View style={styles.weightList}>
                {[...logsChronological]
                  .reverse()
                  .slice(0, 6)
                  .map((log, idx, arr) => {
                    const prevLog = arr[idx + 1];
                    const delta = prevLog ? Number(log.weightKg) - Number(prevLog.weightKg) : null;
                    return (
                      <View
                        key={log.id || `${log.recordedDate}-${idx}`}
                        style={[
                          styles.weightRow,
                          idx > 0 && { borderTopWidth: 1, borderTopColor: colors.borderSubtle },
                        ]}
                      >
                        <View style={{ flex: 1 }}>
                          <Text style={[styles.weightDate, { color: colors.textPrimary }]}>
                            {formatTurkishDate(log.recordedDate, {
                              day: 'numeric',
                              month: 'short',
                              year: 'numeric',
                            })}
                          </Text>
                          {log.note ? (
                            <Text style={[styles.weightNote, { color: colors.textSecondary }]}>
                              {log.note}
                            </Text>
                          ) : null}
                        </View>
                        <View style={styles.weightRight}>
                          {delta !== null && Math.abs(delta) >= 0.05 && (
                            <Text
                              style={[
                                styles.weightDelta,
                                { color: delta < 0 ? colors.primary : colors.fat },
                              ]}
                            >
                              {delta > 0 ? '+' : ''}
                              {delta.toFixed(1)}
                            </Text>
                          )}
                          <Text style={[styles.weightVal, { color: colors.textPrimary }]}>
                            {log.weightKg} kg
                          </Text>
                        </View>
                      </View>
                    );
                  })}
              </View>
            )}

            {/* Tek Satır Kompakt Yeni Kilo Kaydet Formu */}
            <View style={[styles.inlineWeightForm, { borderTopColor: colors.borderSubtle }]}>
              <TextInput
                style={[
                  styles.inlineWeightInput,
                  {
                    backgroundColor: colors.bg,
                    borderColor: colors.border,
                    color: colors.textPrimary,
                  },
                ]}
                keyboardType="numeric"
                placeholder="Yeni kilo (kg)"
                placeholderTextColor={colors.textSubtle}
                value={weightInput}
                onChangeText={setWeightInput}
              />
              <TextInput
                style={[
                  styles.inlineNoteInput,
                  {
                    backgroundColor: colors.bg,
                    borderColor: colors.border,
                    color: colors.textPrimary,
                  },
                ]}
                placeholder="Not (ops.)"
                placeholderTextColor={colors.textSubtle}
                value={noteInput}
                onChangeText={setNoteInput}
              />
              <Pressable
                style={({ pressed }) => [
                  styles.inlineSaveBtn,
                  {
                    backgroundColor: colors.primary,
                    opacity: pressed || savingWeight ? 0.8 : 1,
                  },
                ]}
                onPress={handleSaveWeightLog}
                disabled={savingWeight}
              >
                {savingWeight ? (
                  <ActivityIndicator size="small" color={colors.primaryOn} />
                ) : (
                  <Text style={[styles.inlineSaveText, { color: colors.primaryOn }]}>Kaydet</Text>
                )}
              </Pressable>
            </View>
          </View>
        </ScrollView>
      )}
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  safeArea: { flex: 1 },
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 18,
    paddingVertical: 12,
    borderBottomWidth: 1,
  },
  headerTitle: {
    fontSize: 18,
    fontWeight: '700',
    letterSpacing: -0.3,
  },
  refreshBtn: { padding: 4 },
  weekBar: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 14,
    paddingVertical: 10,
    borderBottomWidth: 1,
    gap: 8,
  },
  weekArrowBtn: { padding: 4 },
  weekCenterWrap: {
    flex: 1,
    minWidth: 0,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    flexWrap: 'wrap',
    gap: 8,
  },
  weekRangeText: {
    fontSize: 14,
    fontWeight: '700',
    fontVariant: ['tabular-nums'],
  },
  returnWeekPill: {
    paddingHorizontal: 8,
    paddingVertical: 3,
    borderRadius: 999,
  },
  returnWeekText: { fontSize: 11, fontWeight: '700' },
  centerBox: {
    flex: 1,
    justifyContent: 'center',
    alignItems: 'center',
    gap: 10,
  },
  loadingText: { fontSize: 13, fontWeight: '500' },
  scrollContent: {
    paddingHorizontal: 16,
    paddingTop: 12,
    paddingBottom: 36,
  },
  // Hero Block
  heroCard: {
    borderRadius: 24,
    padding: 20,
    borderWidth: 1,
    marginBottom: 12,
  },
  heroTopRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 16,
  },
  heroEyebrow: { fontSize: 12, fontWeight: '600' },
  heroRange: { fontSize: 11, fontWeight: '500', fontVariant: ['tabular-nums'] },
  heroPrimaryRow: {
    flexDirection: 'row',
    alignItems: 'center',
    marginBottom: 18,
  },
  heroKpiCol: { flex: 1 },
  heroVertDivider: { width: 1, height: 42, marginHorizontal: 14 },
  heroBigNum: {
    fontSize: 30,
    fontWeight: '700',
    letterSpacing: -0.8,
    fontVariant: ['tabular-nums'],
  },
  heroBigDenom: { fontSize: 15, fontWeight: '500' },
  heroKpiLabel: { fontSize: 11, fontWeight: '500', marginTop: 2, fontVariant: ['tabular-nums'] },
  heroAvgStrip: {
    flexDirection: 'row',
    alignItems: 'center',
    borderTopWidth: 1,
    paddingTop: 14,
  },
  heroAvgCol: { flex: 1, alignItems: 'center' },
  heroAvgDivider: { width: 1, height: 24 },
  heroAvgLbl: { fontSize: 11, fontWeight: '500' },
  heroAvgVal: {
    fontSize: 13,
    fontWeight: '700',
    marginTop: 2,
    fontVariant: ['tabular-nums'],
  },
  // Surface Cards
  surfaceCard: {
    borderRadius: 18,
    padding: 16,
    borderWidth: 1,
    marginBottom: 12,
  },
  cardHeaderRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginBottom: 10,
    gap: 10,
  },
  cardTitle: { fontSize: 15, fontWeight: '700', letterSpacing: -0.2 },
  cardSub: { fontSize: 11, fontWeight: '500', marginTop: 1, fontVariant: ['tabular-nums'] },
  previewMessage: { fontSize: 12, lineHeight: 18, marginBottom: 12 },
  threeColStrip: {
    flexDirection: 'row',
    alignItems: 'center',
    borderTopWidth: 1,
    borderBottomWidth: 1,
    paddingVertical: 11,
  },
  stripCol: { flex: 1, alignItems: 'center' },
  stripVertDiv: { width: 1, height: 26 },
  stripLbl: { fontSize: 11, fontWeight: '500' },
  stripVal: {
    fontSize: 14,
    fontWeight: '700',
    marginTop: 2,
    fontVariant: ['tabular-nums'],
  },
  leftAccentNote: {
    borderLeftWidth: 3,
    paddingLeft: 10,
    paddingVertical: 4,
    marginTop: 10,
  },
  leftAccentNoteText: { fontSize: 12, fontWeight: '600', lineHeight: 17 },
  footnote: { fontSize: 11, marginTop: 10, fontVariant: ['tabular-nums'] },
  // 7 Days Rows
  rowsGroup: { borderTopWidth: 1 },
  dayRow: { paddingVertical: 10 },
  dayTopLine: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 6,
  },
  dayLabelWrap: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    flexShrink: 1,
  },
  dayLabel: { fontSize: 13, fontWeight: '600' },
  todayBadge: {
    paddingHorizontal: 6,
    paddingVertical: 2,
    borderRadius: 6,
  },
  todayBadgeText: { fontSize: 10, fontWeight: '700' },
  dayMetricsRight: { flexDirection: 'row', alignItems: 'center', gap: 10 },
  dayKcal: { fontSize: 12, fontVariant: ['tabular-nums'] },
  dayScoreNum: {
    fontSize: 12,
    fontWeight: '700',
    minWidth: 30,
    textAlign: 'right',
    fontVariant: ['tabular-nums'],
  },
  dayBarTrack: { height: 4, borderRadius: 2, overflow: 'hidden' },
  dayBarFill: { height: '100%', borderRadius: 2 },
  // Mini Weight Chart
  miniChartWrap: {
    flexDirection: 'row',
    alignItems: 'flex-end',
    justifyContent: 'space-between',
    paddingVertical: 14,
    borderBottomWidth: 1,
    gap: 6,
  },
  chartCol: { flex: 1, alignItems: 'center' },
  chartTopVal: { fontSize: 10, fontWeight: '700', marginBottom: 4, fontVariant: ['tabular-nums'] },
  chartTrackArea: { alignItems: 'center', justifyContent: 'flex-end', height: 56 },
  chartDot: { width: 6, height: 6, borderRadius: 3, marginBottom: 3 },
  chartStem: { width: 6, borderRadius: 3 },
  chartDateLbl: { fontSize: 9, marginTop: 4, fontVariant: ['tabular-nums'] },
  emptyWeightHint: { fontSize: 12, paddingVertical: 10 },
  weightList: { marginTop: 4 },
  weightRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingVertical: 10,
    gap: 8,
  },
  weightDate: { fontSize: 13, fontWeight: '600' },
  weightNote: { fontSize: 11, marginTop: 2 },
  weightRight: { flexDirection: 'row', alignItems: 'center', gap: 8 },
  weightDelta: { fontSize: 11, fontWeight: '700', fontVariant: ['tabular-nums'] },
  weightVal: { fontSize: 14, fontWeight: '700', fontVariant: ['tabular-nums'] },
  inlineWeightForm: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 7,
    marginTop: 10,
    paddingTop: 12,
    borderTopWidth: 1,
  },
  inlineWeightInput: {
    width: 104,
    minWidth: 0,
    height: 40,
    borderRadius: 10,
    borderWidth: 1,
    paddingHorizontal: 10,
    fontSize: 13,
    fontWeight: '600',
    fontVariant: ['tabular-nums'],
  },
  inlineNoteInput: {
    flex: 1,
    minWidth: 0,
    height: 40,
    borderRadius: 10,
    borderWidth: 1,
    paddingHorizontal: 10,
    fontSize: 13,
    fontWeight: '500',
  },
  inlineSaveBtn: {
    height: 40,
    paddingHorizontal: 14,
    borderRadius: 10,
    justifyContent: 'center',
    alignItems: 'center',
  },
  inlineSaveText: { fontSize: 12, fontWeight: '700' },
});

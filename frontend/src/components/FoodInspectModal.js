import React, { useState, useEffect, useCallback } from 'react';
import {
  Modal,
  View,
  Text,
  TextInput,
  Pressable,
  ScrollView,
  StyleSheet,
  ActivityIndicator,
  Platform,
} from 'react-native';
import { Feather, Ionicons } from '@expo/vector-icons';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';
import { useToast } from '../context/ToastContext';
import { foodApi } from '../api/services';
import { getCategoryMeta, QUALITY_BADGE_MAP } from '../utils/foodMeta';
import { buildFoodMicronutrients } from '../utils/nutritionUtils';

/**
 * Salt-Okunur Besin İnceleme ve Smart Swap Modalı
 * - Öğüne Ekle butonu KESİNLİKLE YOKTUR (salt-okunur inceleme + favori).
 * - Koyu obsidyen canlı makro bloğu + porsiyon/gram simülatörü + 12 vitamin/mineral & %RDA + Smart Swap.
 */
export default function FoodInspectModal({
  visible,
  initialFoodId,
  initialFood,
  date,
  onClose,
}) {
  const { profile } = useAuth();
  const { colors } = useTheme();
  const { showToast } = useToast();

  const [currentFoodId, setCurrentFoodId] = useState(null);
  const [historyStack, setHistoryStack] = useState([]);
  const [gramsText, setGramsText] = useState('100');
  const [selectedPortionLabel, setSelectedPortionLabel] = useState('100g');
  const [inspectData, setInspectData] = useState(null);
  const [loading, setLoading] = useState(false);
  const [favoriteIds, setFavoriteIds] = useState([]);
  const [togglingFav, setTogglingFav] = useState(false);

  useEffect(() => {
    if (visible) {
      const startId = initialFoodId || initialFood?.id || null;
      setCurrentFoodId(startId);
      setHistoryStack([]);
      const defaultOpt = initialFood?.portionOptions?.[0];
      if (defaultOpt && defaultOpt.gramWeight) {
        setGramsText(String(Math.round(defaultOpt.gramWeight)));
        setSelectedPortionLabel(defaultOpt.label);
      } else {
        setGramsText('100');
        setSelectedPortionLabel('100g');
      }

      foodApi
        .getFavorites()
        .then((list) => setFavoriteIds((list || []).map((f) => f.id)))
        .catch(() => {});
    } else {
      setInspectData(null);
      setHistoryStack([]);
    }
  }, [visible, initialFoodId, initialFood]);

  const sanitizeGramsInput = (val) => {
    const replaced = String(val || '').replace(',', '.').replace(/[^0-9.]/g, '');
    const dotIdx = replaced.indexOf('.');
    if (dotIdx === -1) return replaced;
    return replaced.slice(0, dotIdx + 1) + replaced.slice(dotIdx + 1).replace(/\./g, '');
  };

  const rawParsedGrams = parseFloat(gramsText);
  const isOverMaxGrams = Number.isFinite(rawParsedGrams) && rawParsedGrams > 5000;
  const activeGrams =
    !Number.isFinite(rawParsedGrams) || rawParsedGrams <= 0 ? 0 : Math.min(5000, rawParsedGrams);
  const parsedGrams = Math.min(5000, Math.max(1, Math.round(activeGrams || 100)));

  const fetchInspect = useCallback(
    async (foodId, gramsVal) => {
      if (!foodId) return;
      setLoading(true);
      try {
        const res = await foodApi.inspect(foodId, { grams: gramsVal, date });
        setInspectData(res);
      } catch (err) {
        showToast('Besin detayları alınamadı', 'error');
      } finally {
        setLoading(false);
      }
    },
    [date, showToast]
  );

  useEffect(() => {
    if (!visible || !currentFoodId) return;
    const timer = setTimeout(() => {
      fetchInspect(currentFoodId, parsedGrams);
    }, 220);
    return () => clearTimeout(timer);
  }, [visible, currentFoodId, parsedGrams, fetchInspect]);

  const handleSelectPortion = (opt) => {
    setSelectedPortionLabel(opt.label);
    setGramsText(String(Math.round(opt.gramWeight || 100)));
  };

  const handleGramsChange = (val) => {
    const cleaned = sanitizeGramsInput(val);
    setGramsText(cleaned);
    setSelectedPortionLabel(`${cleaned || 0}g`);
  };

  const handleInspectAlternative = (alt) => {
    if (!alt?.id) return;
    if (inspectData?.food) {
      setHistoryStack((prev) => [
        ...prev,
        {
          id: inspectData.food.id,
          name: inspectData.food.name,
          gramsText,
          selectedPortionLabel,
        },
      ]);
    }
    setCurrentFoodId(alt.id);
    const defaultOpt = alt.portionOptions?.[0];
    if (defaultOpt?.gramWeight) {
      setGramsText(String(Math.round(defaultOpt.gramWeight)));
      setSelectedPortionLabel(defaultOpt.label);
    } else {
      setGramsText('100');
      setSelectedPortionLabel('100g');
    }
  };

  const handleBackInHistory = () => {
    if (historyStack.length === 0) return;
    const previous = historyStack[historyStack.length - 1];
    setHistoryStack((prev) => prev.slice(0, -1));
    setCurrentFoodId(previous.id);
    setGramsText(previous.gramsText || '100');
    setSelectedPortionLabel(previous.selectedPortionLabel || '100g');
  };

  const handleToggleFavorite = async () => {
    const fId = inspectData?.food?.id || currentFoodId;
    if (!fId || togglingFav) return;
    setTogglingFav(true);
    const isFav = favoriteIds.includes(fId);
    try {
      if (isFav) {
        await foodApi.removeFavorite(fId);
        setFavoriteIds((prev) => prev.filter((id) => id !== fId));
        showToast('Favorilerden çıkarıldı', 'info');
      } else {
        await foodApi.addFavorite(fId);
        setFavoriteIds((prev) => [...prev, fId]);
        showToast('Favorilere eklendi', 'success');
      }
    } catch (err) {
      showToast('Favori güncellenemedi', 'error');
    } finally {
      setTogglingFav(false);
    }
  };

  const food = inspectData?.food || (historyStack.length === 0 ? initialFood : null);
  const catMeta = getCategoryMeta(food?.category);
  const qualityMeta = QUALITY_BADGE_MAP[food?.qualityRating] || QUALITY_BADGE_MAP.IYI;
  const isFav = food?.id ? favoriteIds.includes(food.id) : false;

  const ratio = activeGrams / 100.0;
  const round1 = (n) => Math.round((n || 0) * 10) / 10;

  const liveScaled = food
    ? {
        kcal: round1((food.kcal || 0) * ratio),
        protein: round1((food.protein || 0) * ratio),
        carbs: round1((food.carbs || 0) * ratio),
        fat: round1((food.fat || 0) * ratio),
        fiber: round1((food.fiber || 0) * ratio),
      }
    : null;

  const foodMicros = buildFoodMicronutrients(
    food,
    activeGrams,
    inspectData?.micronutrientRdaTargets,
    profile?.gender
  );

  const scaleImpactPct = (serverPct) => {
    if (serverPct === null || serverPct === undefined) return null;
    const baseG = inspectData?.grams || 100;
    if (baseG <= 0) return round1(serverPct);
    return round1(serverPct * (activeGrams / baseG));
  };

  const pctDailyKcal = scaleImpactPct(inspectData?.percentOfDailyKcal);
  const pctRemainingKcal = scaleImpactPct(inspectData?.percentOfRemainingKcal);
  const pctDailyProtein = scaleImpactPct(inspectData?.percentOfDailyProtein);

  const allergenMatches = inspectData?.allergenMatches || [];
  const chronicWarnings = inspectData?.chronicWarnings || [];
  const hasSafetyAlert =
    inspectData?.isSafeForUser === false ||
    allergenMatches.length > 0 ||
    chronicWarnings.length > 0;

  const alternatives = inspectData?.alternatives || [];

  const formatDiffText = (alt) => {
    const parts = [];
    if (alt.kcalDiffPer100 && Math.abs(alt.kcalDiffPer100) >= 1) {
      parts.push(`${alt.kcalDiffPer100 > 0 ? '+' : ''}${Math.round(alt.kcalDiffPer100)} kcal`);
    }
    if (alt.proteinDiffPer100 && Math.abs(alt.proteinDiffPer100) >= 0.5) {
      parts.push(`${alt.proteinDiffPer100 > 0 ? '+' : ''}${round1(alt.proteinDiffPer100)}g P`);
    }
    if (alt.fiberDiffPer100 && Math.abs(alt.fiberDiffPer100) >= 0.5) {
      parts.push(`${alt.fiberDiffPer100 > 0 ? '+' : ''}${round1(alt.fiberDiffPer100)}g Lif`);
    }
    return parts.join(' • ');
  };

  return (
    <Modal visible={Boolean(visible)} transparent animationType="slide" onRequestClose={onClose}>
      <View style={styles.backdrop}>
        <View
          style={[
            styles.sheet,
            { backgroundColor: colors.surface, borderColor: colors.border },
          ]}
        >
          {/* Üst Çubuk */}
          <View style={[styles.topBar, { borderBottomColor: colors.border }]}>
            {historyStack.length > 0 ? (
              <Pressable style={styles.backLink} onPress={handleBackInHistory} hitSlop={8}>
                <Feather name="arrow-left" size={16} color={colors.primary} />
                <Text style={[styles.backLinkText, { color: colors.primary }]}>
                  Önceki Besine Dön
                </Text>
              </Pressable>
            ) : (
              <Text style={[styles.eyebrow, { color: colors.textSubtle }]}>
                BESİN İNCELEME (SALT-OKUNUR)
              </Text>
            )}

            <View style={styles.topRight}>
              <Pressable
                style={styles.topIconBtn}
                onPress={handleToggleFavorite}
                disabled={togglingFav}
                hitSlop={8}
              >
                <Ionicons
                  name={isFav ? 'heart' : 'heart-outline'}
                  size={19}
                  color={isFav ? colors.protein : colors.textSecondary}
                />
              </Pressable>
              <Pressable style={styles.topIconBtn} onPress={onClose} hitSlop={8}>
                <Feather name="x" size={19} color={colors.textPrimary} />
              </Pressable>
            </View>
          </View>

          <ScrollView
            showsVerticalScrollIndicator={false}
            keyboardShouldPersistTaps="handled"
            contentContainerStyle={styles.scrollBody}
          >
            {!food && loading ? (
              <View style={styles.centerBox}>
                <ActivityIndicator size="large" color={colors.primary} />
              </View>
            ) : food ? (
              <>
                {/* Temiz Besin Başlığı */}
                <Text style={[styles.catSubLine, { color: colors.textSecondary }]}>
                  {catMeta.shortLabel} • {qualityMeta.label} • 100g: {Math.round(food.kcal || 0)} kcal
                </Text>
                <Text style={[styles.foodTitle, { color: colors.textPrimary }]}>{food.name}</Text>

                {/* Alerjen / Kronik Uyarı (Sol 3px şeritli temiz banner) */}
                {hasSafetyAlert && (
                  <View
                    style={[
                      styles.leftStripAlert,
                      {
                        borderLeftColor:
                          allergenMatches.length > 0 ? colors.danger : colors.warning,
                      },
                    ]}
                  >
                    <Text
                      style={[
                        styles.alertHeading,
                        {
                          color: allergenMatches.length > 0 ? colors.danger : colors.warning,
                        },
                      ]}
                    >
                      {allergenMatches.length > 0 ? 'Alerjen Uyarısı' : 'Sağlık Durumu Notu'}
                    </Text>
                    {allergenMatches.length > 0 && (
                      <Text style={[styles.alertLine, { color: colors.textPrimary }]}>
                        Eşleşen alerjenler: {allergenMatches.join(', ')}
                      </Text>
                    )}
                    {chronicWarnings.map((w, idx) => (
                      <Text key={idx} style={[styles.alertLine, { color: colors.textSecondary }]}>
                        • {w}
                      </Text>
                    ))}
                  </View>
                )}

                {/* Tema Uyumlu Canlı Besin Özeti Bloğu */}
                {liveScaled && (
                  <View
                    style={[
                      styles.liveHero,
                      { backgroundColor: colors.heroSubtleBg, borderColor: colors.heroBorder },
                    ]}
                  >
                    <View style={styles.liveHeroTop}>
                      <View style={styles.liveHeroKcalRow}>
                        <Text style={[styles.liveHeroKcal, { color: colors.primary }]}>
                          {Math.round(liveScaled.kcal)}
                        </Text>
                        <Text style={[styles.liveHeroUnit, { color: colors.textSecondary }]}>
                          kcal
                        </Text>
                      </View>
                      <Text style={[styles.liveHeroGrams, { color: colors.textSecondary }]}>
                        {Math.round(activeGrams)}g için
                      </Text>
                    </View>

                    <View style={[styles.liveHeroMacros, { borderTopColor: colors.heroBorder }]}>
                      {[
                        { label: 'Protein', val: `${liveScaled.protein}g`, color: colors.protein },
                        { label: 'Karb', val: `${liveScaled.carbs}g`, color: colors.carbs },
                        { label: 'Yağ', val: `${liveScaled.fat}g`, color: colors.fat },
                        { label: 'Lif', val: `${liveScaled.fiber}g`, color: colors.primary },
                      ].map((m) => (
                        <View key={m.label} style={styles.liveHeroMacroCol}>
                          <View style={styles.dotLbl}>
                            <View style={[styles.dot6, { backgroundColor: m.color }]} />
                            <Text style={[styles.liveMacroLbl, { color: colors.textSecondary }]}>
                              {m.label}
                            </Text>
                          </View>
                          <Text style={[styles.liveMacroVal, { color: colors.textPrimary }]}>
                            {m.val}
                          </Text>
                        </View>
                      ))}
                    </View>
                  </View>
                )}

                {/* Porsiyon Çipleri + Serbest Gramaj */}
                {Array.isArray(food.portionOptions) && food.portionOptions.length > 0 && (
                  <View style={styles.portionGrid}>
                    {food.portionOptions.map((opt, idx) => {
                      const isSel =
                        selectedPortionLabel === opt.label &&
                        Math.abs(activeGrams - (opt.gramWeight || 0)) < 0.5;
                      return (
                        <Pressable
                          key={`${opt.label}-${idx}`}
                          style={[
                            styles.portionChip,
                            {
                              backgroundColor: isSel ? colors.primaryBg : colors.bg,
                              borderColor: isSel ? colors.primary : colors.border,
                            },
                          ]}
                          onPress={() => handleSelectPortion(opt)}
                        >
                          <Text
                            style={[
                              styles.portionChipText,
                              { color: isSel ? colors.primary : colors.textPrimary },
                            ]}
                          >
                            {opt.label}
                          </Text>
                        </Pressable>
                      );
                    })}
                  </View>
                )}

                <View
                  style={[
                    styles.gramLine,
                    { borderTopColor: colors.borderSubtle, borderBottomColor: colors.borderSubtle },
                    isOverMaxGrams && { marginBottom: 4 },
                  ]}
                >
                  <Text style={[styles.gramLbl, { color: colors.textPrimary }]}>
                    Serbest Gramaj Simülasyonu
                  </Text>
                  <View
                    style={[
                      styles.gramBox,
                      {
                        backgroundColor: colors.bg,
                        borderColor: isOverMaxGrams ? colors.danger : colors.primary,
                      },
                    ]}
                  >
                    <TextInput
                      style={[styles.gramInput, { color: colors.textPrimary }]}
                      keyboardType="numeric"
                      value={gramsText}
                      onChangeText={handleGramsChange}
                    />
                    <Text style={[styles.gramUnit, { color: colors.textSecondary }]}>g</Text>
                  </View>
                </View>

                {isOverMaxGrams && (
                  <Text style={[styles.gramWarnText, { color: colors.danger }]}>
                    Simülasyon ve ekleme için üst sınır 5000 g&apos;dır (değer 5000 g olarak hesaplandı).
                  </Text>
                )}

                {/* Günlük Hedefe Etkisi (3 İnce Bar) */}
                {pctDailyKcal !== null && (
                  <View style={[styles.sectionBlock, { borderBottomColor: colors.borderSubtle }]}>
                    <View style={styles.sectionHeader}>
                      <Text style={[styles.sectionTitle, { color: colors.textPrimary }]}>
                        Günlük Hedefe Etkisi
                      </Text>
                      {loading && <ActivityIndicator size="small" color={colors.primary} />}
                    </View>
                    <Text style={[styles.impactSentence, { color: colors.textSecondary }]}>
                      Günlük kalorinin %{pctDailyKcal}&apos;ini, kalan kalorinin %
                      {pctRemainingKcal ?? 0}&apos;sini ve protein hedefinin %{pctDailyProtein ?? 0}
                      &apos;sini karşılar.
                    </Text>

                    {[
                      { label: 'Günlük Kalori Payı', pct: pctDailyKcal, color: colors.primary },
                      {
                        label: 'Kalan Kalori Payı',
                        pct: pctRemainingKcal,
                        color: (pctRemainingKcal || 0) > 100 ? colors.danger : colors.fat,
                      },
                      { label: 'Protein Hedefi Payı', pct: pctDailyProtein, color: colors.protein },
                    ]
                      .filter((b) => b.pct !== null)
                      .map((bar) => (
                        <View key={bar.label} style={styles.barItem}>
                          <View style={styles.barTop}>
                            <Text style={[styles.barLbl, { color: colors.textSecondary }]}>
                              {bar.label}
                            </Text>
                            <Text style={[styles.barPct, { color: colors.textPrimary }]}>
                              %{bar.pct}
                            </Text>
                          </View>
                          <View style={[styles.barTrack, { backgroundColor: colors.surfaceMuted }]}>
                            <View
                              style={[
                                styles.barFill,
                                {
                                  width: `${Math.min(100, Math.max(0, bar.pct))}%`,
                                  backgroundColor: bar.color,
                                },
                              ]}
                            />
                          </View>
                        </View>
                      ))}
                  </View>
                )}

                {/* 12 Vitamin ve Mineral + %RDA (Canlı Ölçekli) */}
                <View style={[styles.sectionBlock, { borderBottomColor: colors.borderSubtle }]}>
                  <Text style={[styles.sectionTitle, { color: colors.textPrimary, marginBottom: 8 }]}>
                    Vitaminler ve Mineraller ({Math.round(activeGrams)}g • %RDA)
                  </Text>

                  {!foodMicros.hasMeaningfulMicros ? (
                    <Text style={[styles.emptySwap, { color: colors.textSecondary }]}>
                      Bu üründe kayda değer mikro besin bulunmuyor.
                    </Text>
                  ) : (
                    <>
                      <Text style={[styles.microSubGroup, { color: colors.textSubtle }]}>
                        VİTAMİNLER (6)
                      </Text>
                      <View style={styles.microGrid}>
                        {foodMicros.vitamins.map((m) => (
                          <View
                            key={m.code}
                            style={[styles.microCell, { borderColor: colors.borderSubtle }]}
                          >
                            <Text style={[styles.microCellLbl, { color: colors.textSecondary }]} numberOfLines={1}>
                              {m.name}
                            </Text>
                            <Text style={[styles.microCellVal, { color: colors.textPrimary }]}>
                              {m.formattedAmount} {m.unit}{' '}
                              <Text style={{ color: colors.primary, fontWeight: '700' }}>
                                %{m.pct}
                              </Text>
                            </Text>
                          </View>
                        ))}
                      </View>

                      <Text style={[styles.microSubGroup, { color: colors.textSubtle, marginTop: 10 }]}>
                        MİNERALLER (6)
                      </Text>
                      <View style={styles.microGrid}>
                        {foodMicros.minerals.map((m) => (
                          <View
                            key={m.code}
                            style={[styles.microCell, { borderColor: colors.borderSubtle }]}
                          >
                            <Text style={[styles.microCellLbl, { color: colors.textSecondary }]} numberOfLines={1}>
                              {m.name}
                            </Text>
                            <Text style={[styles.microCellVal, { color: colors.textPrimary }]}>
                              {m.formattedAmount} {m.unit}{' '}
                              <Text
                                style={{
                                  color: m.upperLimit && m.pct > 100 ? colors.danger : colors.primary,
                                  fontWeight: '700',
                                }}
                              >
                                %{m.pct}
                              </Text>
                            </Text>
                          </View>
                        ))}
                      </View>
                    </>
                  )}
                </View>

                {/* Bunun Yerine Ne Yesem? (Smart Swap — 1px hairline satırlar) */}
                <View style={styles.swapBlock}>
                  <Text style={[styles.sectionTitle, { color: colors.textPrimary, marginBottom: 4 }]}>
                    Bunun Yerine Ne Yesem?
                  </Text>
                  <Text style={[styles.swapSubtitle, { color: colors.textSubtle }]}>
                    Alternatifi incelemek için satıra dokunun
                  </Text>

                  {alternatives.length === 0 ? (
                    <Text style={[styles.emptySwap, { color: colors.textSecondary }]}>
                      Bu besin kendi kategorisinde zaten dengeli bir seçenek.
                    </Text>
                  ) : (
                    <View style={[styles.swapList, { borderTopColor: colors.borderSubtle }]}>
                      {alternatives.map((alt, idx) => {
                        const diffStr = formatDiffText(alt);
                        return (
                          <Pressable
                            key={alt.id}
                            style={({ pressed }) => [
                              styles.swapRow,
                              idx > 0 && { borderTopWidth: 1, borderTopColor: colors.borderSubtle },
                              { opacity: pressed ? 0.7 : 1 },
                            ]}
                            onPress={() => handleInspectAlternative(alt)}
                          >
                            <View style={{ flex: 1, minWidth: 0 }}>
                              <Text style={[styles.swapName, { color: colors.textPrimary }]}>
                                {alt.name}
                              </Text>
                              {alt.swapReason ? (
                                <Text style={[styles.swapReason, { color: colors.primary }]}>
                                  {alt.swapReason}
                                </Text>
                              ) : null}
                              <Text style={[styles.swapMeta, { color: colors.textSecondary }]}>
                                100g: {Math.round(alt.kcal || 0)} kcal
                                {diffStr ? `  •  ${diffStr}` : ''}
                              </Text>
                            </View>
                            <Feather name="chevron-right" size={16} color={colors.textSubtle} />
                          </Pressable>
                        );
                      })}
                    </View>
                  )}
                </View>
              </>
            ) : null}
          </ScrollView>
        </View>
      </View>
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
    maxHeight: '92%',
    borderTopLeftRadius: 24,
    borderTopRightRadius: 24,
    borderTopWidth: 1,
    overflow: 'hidden',
  },
  topBar: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 18,
    paddingVertical: 13,
    borderBottomWidth: 1,
  },
  eyebrow: { fontSize: 10, fontWeight: '700', letterSpacing: 0.7 },
  backLink: { flexDirection: 'row', alignItems: 'center', gap: 6 },
  backLinkText: { fontSize: 13, fontWeight: '700' },
  topRight: { flexDirection: 'row', alignItems: 'center', gap: 12 },
  topIconBtn: { padding: 4 },
  scrollBody: { padding: 18, paddingBottom: 38 },
  centerBox: { paddingVertical: 48, alignItems: 'center' },
  catSubLine: { fontSize: 12, fontWeight: '500', marginBottom: 4, fontVariant: ['tabular-nums'] },
  foodTitle: { fontSize: 20, fontWeight: '700', letterSpacing: -0.3, marginBottom: 14 },
  leftStripAlert: {
    borderLeftWidth: 3,
    paddingLeft: 10,
    paddingVertical: 4,
    marginBottom: 14,
  },
  alertHeading: { fontSize: 12, fontWeight: '700', marginBottom: 2 },
  alertLine: { fontSize: 12, lineHeight: 17 },
  // Live Hero Block
  liveHero: {
    borderRadius: 18,
    padding: 16,
    borderWidth: 1,
    marginBottom: 14,
  },
  liveHeroTop: {
    flexDirection: 'row',
    alignItems: 'baseline',
    justifyContent: 'space-between',
    marginBottom: 14,
  },
  liveHeroKcalRow: { flexDirection: 'row', alignItems: 'baseline', gap: 5 },
  liveHeroKcal: {
    fontSize: 32,
    fontWeight: '700',
    letterSpacing: -0.8,
    fontVariant: ['tabular-nums'],
  },
  liveHeroUnit: { fontSize: 13, fontWeight: '500' },
  liveHeroGrams: { fontSize: 12, fontWeight: '600', fontVariant: ['tabular-nums'] },
  liveHeroMacros: {
    flexDirection: 'row',
    borderTopWidth: 1,
    paddingTop: 12,
  },
  liveHeroMacroCol: { flex: 1, alignItems: 'center' },
  dotLbl: { flexDirection: 'row', alignItems: 'center', gap: 5, marginBottom: 3 },
  dot6: { width: 6, height: 6, borderRadius: 3 },
  liveMacroLbl: { fontSize: 11, fontWeight: '500' },
  liveMacroVal: { fontSize: 14, fontWeight: '700', fontVariant: ['tabular-nums'] },
  portionGrid: { flexDirection: 'row', flexWrap: 'wrap', gap: 7, marginBottom: 12 },
  portionChip: {
    paddingHorizontal: 11,
    paddingVertical: 7,
    borderRadius: 10,
    borderWidth: 1,
  },
  portionChipText: { fontSize: 12, fontWeight: '600', fontVariant: ['tabular-nums'] },
  gramLine: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingVertical: 11,
    borderTopWidth: 1,
    borderBottomWidth: 1,
    marginBottom: 16,
  },
  gramLbl: { fontSize: 13, fontWeight: '600', flexShrink: 1, marginRight: 8 },
  gramBox: {
    flexDirection: 'row',
    alignItems: 'center',
    borderWidth: 1.5,
    borderRadius: 10,
    paddingHorizontal: 10,
    width: 92,
    height: 38,
  },
  gramInput: {
    flex: 1,
    minWidth: 0,
    fontSize: 15,
    fontWeight: '700',
    textAlign: 'right',
    fontVariant: ['tabular-nums'],
  },
  gramUnit: { fontSize: 12, fontWeight: '600', marginLeft: 4 },
  gramWarnText: { fontSize: 11, fontWeight: '600', marginBottom: 12 },
  microSubGroup: {
    fontSize: 10,
    fontWeight: '700',
    letterSpacing: 0.7,
    marginBottom: 6,
  },
  microGrid: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    justifyContent: 'space-between',
    gap: 6,
  },
  microCell: {
    width: '48.8%',
    borderBottomWidth: 1,
    paddingVertical: 6,
    minWidth: 0,
  },
  microCellLbl: {
    fontSize: 11,
    fontWeight: '500',
  },
  microCellVal: {
    fontSize: 12,
    fontWeight: '600',
    marginTop: 2,
    fontVariant: ['tabular-nums'],
  },
  sectionBlock: {
    paddingBottom: 14,
    borderBottomWidth: 1,
    marginBottom: 16,
  },
  sectionHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 4,
  },
  sectionTitle: { fontSize: 14, fontWeight: '700' },
  impactSentence: { fontSize: 12, lineHeight: 18, marginBottom: 12 },
  barItem: { marginBottom: 9 },
  barTop: { flexDirection: 'row', justifyContent: 'space-between', marginBottom: 4 },
  barLbl: { fontSize: 12, fontWeight: '500' },
  barPct: { fontSize: 12, fontWeight: '700', fontVariant: ['tabular-nums'] },
  barTrack: { height: 4, borderRadius: 2, overflow: 'hidden' },
  barFill: { height: '100%', borderRadius: 2 },
  swapBlock: {},
  swapSubtitle: { fontSize: 11, marginBottom: 10 },
  emptySwap: { fontSize: 12, paddingVertical: 8 },
  swapList: { borderTopWidth: 1 },
  swapRow: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingVertical: 12,
    gap: 10,
  },
  swapName: { fontSize: 14, fontWeight: '600' },
  swapReason: { fontSize: 12, fontWeight: '600', marginTop: 2 },
  swapMeta: { fontSize: 11, marginTop: 3, fontVariant: ['tabular-nums'] },
});

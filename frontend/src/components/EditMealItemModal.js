import React, { useState, useEffect, useMemo } from 'react';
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
import { mealApi } from '../api/services';
import { getCategoryMeta, QUALITY_BADGE_MAP } from '../utils/foodMeta';
import { buildFoodMicronutrients, formatMicroAmount, RDA_TARGETS } from '../utils/nutritionUtils';

const QUICK_GRAM_PRESETS = [
  { label: '50g', gramWeight: 50 },
  { label: '100g', gramWeight: 100 },
  { label: '150g', gramWeight: 150 },
  { label: '200g', gramWeight: 200 },
];

/**
 * Öğüne Eklenmiş Besini Düzenleme & Öğün Taşıma Modalı
 * - Mevcut gramaj, porsiyon açıklaması ve öğün kategorisiyle dolu açılır.
 * - Porsiyon/gramaj değişikliğinde kalori, makrolar ve 12 vitamin/minerali canlı hesaplar.
 * - Besini başka bir aktif öğüne taşıyabilir veya modal içinden öğünden kaldırabilir.
 */
export default function EditMealItemModal({
  visible,
  item,
  currentCategoryId = null,
  activeCategories = [],
  onClose,
  onSaved,
}) {
  const { profile } = useAuth();
  const { colors } = useTheme();
  const { showToast } = useToast();

  const [selectedCategoryId, setSelectedCategoryId] = useState(null);
  const [selectionMode, setSelectionMode] = useState('GRAMS'); // 'GRAMS' | 'PORTION'
  const [selectedPortion, setSelectedPortion] = useState(null);
  const [gramsText, setGramsText] = useState('100');
  const [saving, setSaving] = useState(false);
  const [deleting, setDeleting] = useState(false);

  useEffect(() => {
    if (!visible || !item) return;

    const initialCatId = currentCategoryId || item.mealCategoryId || activeCategories?.[0]?.mealCategoryId || null;
    setSelectedCategoryId(initialCatId);

    const initGrams = Number(item.grams ?? item.quantity ?? 100);
    const cleanGrams = Number.isFinite(initGrams) && initGrams > 0 ? Math.round(initGrams * 10) / 10 : 100;
    setGramsText(String(cleanGrams));

    const opts = Array.isArray(item.portionOptions) ? item.portionOptions : [];
    const matchedOpt = opts.find(
      (opt) =>
        opt.label === item.portionDescription &&
        Math.abs(Number(opt.gramWeight || 0) - cleanGrams) < 0.6
    );
    if (matchedOpt) {
      setSelectionMode('PORTION');
      setSelectedPortion(matchedOpt);
    } else {
      setSelectionMode('GRAMS');
      setSelectedPortion(null);
    }
  }, [visible, item, currentCategoryId, activeCategories]);

  // Item içindeki 100g referans değerlerini çıkar (yoksa mevcut hesaplanmış/gramaj oranından türet)
  const foodLikePer100 = useMemo(() => {
    if (!item) return null;
    const origGrams = Number(item.grams ?? item.quantity ?? 100);
    const safeOrig = Number.isFinite(origGrams) && origGrams > 0 ? origGrams : 100;
    const derive = (per100Val, calcVal) => {
      if (per100Val !== null && per100Val !== undefined) return Number(per100Val) || 0;
      return ((Number(calcVal) || 0) * 100.0) / safeOrig;
    };

    return {
      id: item.foodId,
      name: item.foodName,
      category: item.foodCategory,
      qualityRating: item.qualityRating,
      kcal: derive(item.foodKcalPer100, item.calculatedKcal),
      protein: derive(item.foodProteinPer100, item.calculatedProtein),
      carbs: derive(item.foodCarbsPer100, item.calculatedCarbs),
      fat: derive(item.foodFatPer100, item.calculatedFat),
      fiber: derive(item.foodFiberPer100, item.calculatedFiber),
      vitaminA: derive(item.foodVitaminAPer100, item.calculatedVitaminA),
      vitaminC: derive(item.foodVitaminCPer100, item.calculatedVitaminC),
      vitaminD: derive(item.foodVitaminDPer100, item.calculatedVitaminD),
      vitaminE: derive(item.foodVitaminEPer100, item.calculatedVitaminE),
      vitaminB12: derive(item.foodVitaminB12Per100, item.calculatedVitaminB12),
      folate: derive(item.foodFolatePer100, item.calculatedFolate),
      calcium: derive(item.foodCalciumPer100, item.calculatedCalcium),
      iron: derive(item.foodIronPer100, item.calculatedIron),
      magnesium: derive(item.foodMagnesiumPer100, item.calculatedMagnesium),
      potassium: derive(item.foodPotassiumPer100, item.calculatedPotassium),
      zinc: derive(item.foodZincPer100, item.calculatedZinc),
      sodium: derive(item.foodSodiumPer100, item.calculatedSodium),
      portionOptions: Array.isArray(item.portionOptions) ? item.portionOptions : [],
    };
  }, [item]);

  const sanitizeGramsInput = (val) => {
    const replaced = String(val || '').replace(',', '.').replace(/[^0-9.]/g, '');
    const dotIdx = replaced.indexOf('.');
    if (dotIdx === -1) return replaced;
    return replaced.slice(0, dotIdx + 1) + replaced.slice(dotIdx + 1).replace(/\./g, '');
  };

  const handleGramsChange = (val) => {
    const cleaned = sanitizeGramsInput(val);
    setSelectionMode('GRAMS');
    setSelectedPortion(null);
    setGramsText(cleaned);
  };

  const handleSelectPortion = (opt) => {
    const weight = Math.round(Number(opt.gramWeight || 100) * 10) / 10;
    const hasCustomLabel = Boolean(opt.label && !/^\d+g$/i.test(opt.label));
    setSelectionMode(hasCustomLabel ? 'PORTION' : 'GRAMS');
    setSelectedPortion(hasCustomLabel ? opt : null);
    setGramsText(String(weight));
  };

  const rawGrams = parseFloat(String(gramsText || '').replace(',', '.'));
  const isInvalidGrams = !Number.isFinite(rawGrams) || rawGrams <= 0;
  const isOverMaxGrams = Number.isFinite(rawGrams) && rawGrams > 5000;
  const effectiveGrams =
    selectionMode === 'PORTION' && selectedPortion?.gramWeight
      ? Number(selectedPortion.gramWeight)
      : isInvalidGrams
      ? 0
      : Math.min(5000, rawGrams);

  const ratio = effectiveGrams / 100.0;
  const scale1 = (val) => Math.round((Number(val) || 0) * ratio * 10) / 10;

  const liveMacros = foodLikePer100
    ? {
        kcal: scale1(foodLikePer100.kcal),
        protein: scale1(foodLikePer100.protein),
        carbs: scale1(foodLikePer100.carbs),
        fat: scale1(foodLikePer100.fat),
        fiber: scale1(foodLikePer100.fiber),
      }
    : null;

  const liveMicros = foodLikePer100
    ? buildFoodMicronutrients(foodLikePer100, effectiveGrams, null, profile?.gender)
    : null;

  const portionChips =
    foodLikePer100?.portionOptions?.length > 0 ? foodLikePer100.portionOptions : QUICK_GRAM_PRESETS;

  const handleSave = async () => {
    if (!item || saving || deleting) return;
    if (isInvalidGrams || effectiveGrams <= 0) {
      showToast('Geçersiz miktar', 'warning', 'Lütfen 0 gramdan büyük bir değer girin.');
      return;
    }
    if (isOverMaxGrams) {
      showToast('Miktar sınırı aşıldı', 'warning', 'Tek seferde en fazla 5000 gram girebilirsiniz.');
      return;
    }

    const roundedGrams = Math.round(effectiveGrams * 10) / 10;
    const finalLabel =
      selectionMode === 'PORTION' && selectedPortion?.label
        ? selectedPortion.label
        : `${Math.round(roundedGrams)}g`;

    setSaving(true);
    try {
      await mealApi.updateItem(item.id, {
        portionType: selectionMode,
        grams: roundedGrams,
        quantity: 1,
        portionLabel: finalLabel,
        ...(selectedCategoryId ? { mealCategoryId: selectedCategoryId } : {}),
      });

      const chosenCat = activeCategories.find((c) => c.mealCategoryId === selectedCategoryId);
      const moved =
        selectedCategoryId &&
        (currentCategoryId || item.mealCategoryId) &&
        Number(selectedCategoryId) !== Number(currentCategoryId || item.mealCategoryId);

      showToast(
        'Besin güncellendi',
        'success',
        moved && chosenCat
          ? `${chosenCat.categoryName || chosenCat.title} öğününe ${finalLabel} (${Math.round(liveMacros.kcal)} kcal) olarak taşındı.`
          : `${finalLabel} • ${Math.round(liveMacros.kcal)} kcal kaydedildi.`
      );
      if (typeof onSaved === 'function') await onSaved();
      onClose();
    } catch (err) {
      showToast(
        'Güncelleme başarısız',
        'error',
        err.response?.data?.message || 'Besin güncellenirken bir hata oluştu.'
      );
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async () => {
    if (!item || saving || deleting) return;
    setDeleting(true);
    try {
      await mealApi.deleteItem(item.id);
      showToast('Besin öğünden kaldırıldı', 'info');
      if (typeof onSaved === 'function') await onSaved();
      onClose();
    } catch (err) {
      showToast(
        'Besin silinemedi',
        'error',
        err.response?.data?.message || 'Kayıt silinirken bir hata oluştu.'
      );
    } finally {
      setDeleting(false);
    }
  };

  const catMeta = getCategoryMeta(item?.foodCategory);
  const qualityMeta = QUALITY_BADGE_MAP[item?.qualityRating] || QUALITY_BADGE_MAP.IYI;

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
            { backgroundColor: colors.surface, borderColor: colors.border },
          ]}
        >
          {/* Üst Başlık */}
          <View style={[styles.header, { borderBottomColor: colors.border }]}>
            <View style={{ flex: 1, minWidth: 0 }}>
              <Text style={[styles.catLine, { color: colors.textSecondary }]}>
                {catMeta.shortLabel} • {qualityMeta.label} • 100g: {Math.round(foodLikePer100?.kcal || 0)} kcal
              </Text>
              <Text style={[styles.title, { color: colors.textPrimary }]} numberOfLines={2}>
                {item?.foodName || 'Besin Düzenle'}
              </Text>
            </View>

            <Pressable
              style={({ pressed }) => [
                styles.closeBtn,
                { backgroundColor: colors.surfaceMuted, opacity: pressed ? 0.7 : 1 },
              ]}
              onPress={onClose}
              hitSlop={8}
            >
              <Feather name="x" size={18} color={colors.textPrimary} />
            </Pressable>
          </View>

          <ScrollView
            showsVerticalScrollIndicator={false}
            keyboardShouldPersistTaps="handled"
            contentContainerStyle={styles.body}
          >
            {/* Aktif Öğün Seçici (Öğün Taşıma) */}
            {activeCategories.length > 0 && (
              <View style={styles.sectionWrap}>
                <Text style={[styles.eyebrow, { color: colors.textSubtle }]}>ÖĞÜN SEÇİMİ</Text>
                <ScrollView
                  horizontal
                  showsHorizontalScrollIndicator={false}
                  contentContainerStyle={{ gap: 6 }}
                >
                  {activeCategories.map((cat) => {
                    const isSel = Number(selectedCategoryId) === Number(cat.mealCategoryId);
                    return (
                      <Pressable
                        key={cat.mealCategoryId || cat.mealType}
                        style={[
                          styles.catPill,
                          {
                            backgroundColor: isSel ? colors.pillActiveBg : colors.bg,
                            borderColor: isSel ? colors.pillActiveBg : colors.border,
                          },
                        ]}
                        onPress={() => setSelectedCategoryId(cat.mealCategoryId)}
                      >
                        <Text
                          style={[
                            styles.catPillText,
                            { color: isSel ? colors.pillActiveText : colors.textSecondary },
                          ]}
                        >
                          {cat.categoryName || cat.title}
                        </Text>
                      </Pressable>
                    );
                  })}
                </ScrollView>
              </View>
            )}

            {/* Porsiyon Çipleri */}
            <Text style={[styles.eyebrow, { color: colors.textSubtle }]}>PORSİYON / MİKTAR</Text>
            <View style={styles.portionGrid}>
              {portionChips.map((opt, idx) => {
                const isSel =
                  Math.abs(effectiveGrams - Number(opt.gramWeight || 0)) < 0.5 &&
                  (selectionMode === 'GRAMS' || selectedPortion?.label === opt.label);
                return (
                  <Pressable
                    key={`${opt.label}-${idx}`}
                    style={[
                      styles.portionChip,
                      {
                        backgroundColor: isSel ? colors.primaryBg : colors.surfaceMuted,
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

            {/* Serbest Gramaj Satırı */}
            <View
              style={[
                styles.gramRow,
                { borderTopColor: colors.borderSubtle, borderBottomColor: colors.borderSubtle },
                isOverMaxGrams && { marginBottom: 4 },
              ]}
            >
              <Text style={[styles.gramRowLbl, { color: colors.textPrimary }]}>
                Özel Miktar (gram)
              </Text>
              <View
                style={[
                  styles.gramInputBox,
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
                Tek seferde en fazla 5000 g girilebilir.
              </Text>
            )}

            {/* Canlı Makro Özeti */}
            {liveMacros && (
              <>
                <View
                  style={[
                    styles.liveSummaryBox,
                    { backgroundColor: colors.heroSubtleBg, borderColor: colors.heroBorder },
                  ]}
                >
                  <View style={styles.liveMacroCol}>
                    <Text style={[styles.liveMacroVal, { color: colors.primary }]}>
                      {Math.round(liveMacros.kcal)}
                    </Text>
                    <Text style={[styles.liveMacroLbl, { color: colors.textSecondary }]}>kcal</Text>
                  </View>
                  <View style={styles.liveMacroCol}>
                    <Text style={[styles.liveMacroVal, { color: colors.protein }]}>
                      {liveMacros.protein}g
                    </Text>
                    <Text style={[styles.liveMacroLbl, { color: colors.textSecondary }]}>
                      Protein
                    </Text>
                  </View>
                  <View style={styles.liveMacroCol}>
                    <Text style={[styles.liveMacroVal, { color: colors.carbs }]}>
                      {liveMacros.carbs}g
                    </Text>
                    <Text style={[styles.liveMacroLbl, { color: colors.textSecondary }]}>Karb</Text>
                  </View>
                  <View style={styles.liveMacroCol}>
                    <Text style={[styles.liveMacroVal, { color: colors.fat }]}>
                      {liveMacros.fat}g
                    </Text>
                    <Text style={[styles.liveMacroLbl, { color: colors.textSecondary }]}>Yağ</Text>
                  </View>
                </View>

                <View style={[styles.fiberLine, { borderBottomColor: colors.borderSubtle }]}>
                  <Text style={[styles.fiberLbl, { color: colors.textSecondary }]}>Diyet Lifi</Text>
                  <Text style={[styles.fiberVal, { color: colors.textPrimary }]}>
                    {formatMicroAmount(liveMacros.fiber, 'fiber')} g (%
                    {Math.round((liveMacros.fiber / RDA_TARGETS.fiber) * 100)} RDA)
                  </Text>
                </View>

                {liveMicros && (
                  <View style={styles.microSection}>
                    <Text style={[styles.microTitle, { color: colors.textPrimary }]}>
                      Vitaminler ve Mineraller ({Math.round(effectiveGrams)}g • %RDA)
                    </Text>
                    {!liveMicros.hasMeaningfulMicros ? (
                      <Text style={[styles.microEmpty, { color: colors.textSecondary }]}>
                        Bu üründe kayda değer mikro besin bulunmuyor.
                      </Text>
                    ) : (
                      <>
                        <Text style={[styles.microSubGroup, { color: colors.textSubtle }]}>
                          VİTAMİNLER (6)
                        </Text>
                        <View style={styles.microGrid}>
                          {liveMicros.vitamins.map((m) => (
                            <View
                              key={m.code}
                              style={[styles.microCell, { borderColor: colors.borderSubtle }]}
                            >
                              <Text
                                style={[styles.microCellLbl, { color: colors.textSecondary }]}
                                numberOfLines={1}
                              >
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

                        <Text
                          style={[styles.microSubGroup, { color: colors.textSubtle, marginTop: 10 }]}
                        >
                          MİNERALLER (6)
                        </Text>
                        <View style={styles.microGrid}>
                          {liveMicros.minerals.map((m) => (
                            <View
                              key={m.code}
                              style={[styles.microCell, { borderColor: colors.borderSubtle }]}
                            >
                              <Text
                                style={[styles.microCellLbl, { color: colors.textSecondary }]}
                                numberOfLines={1}
                              >
                                {m.name}
                              </Text>
                              <Text style={[styles.microCellVal, { color: colors.textPrimary }]}>
                                {m.formattedAmount} {m.unit}{' '}
                                <Text
                                  style={{
                                    color:
                                      m.upperLimit && m.pct > 100
                                        ? colors.danger
                                        : colors.primary,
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
                )}
              </>
            )}

            {/* Kaydet & Öğünden Kaldır Butonları */}
            <Pressable
              style={({ pressed }) => [
                styles.saveBtn,
                {
                  backgroundColor: colors.primary,
                  opacity: pressed || saving || deleting ? 0.84 : 1,
                },
              ]}
              onPress={handleSave}
              disabled={saving || deleting}
            >
              {saving ? (
                <ActivityIndicator size="small" color={colors.primaryOn} />
              ) : (
                <Text style={[styles.saveBtnText, { color: colors.primaryOn }]}>
                  Değişiklikleri Kaydet
                </Text>
              )}
            </Pressable>

            <Pressable
              style={({ pressed }) => [
                styles.removeBtn,
                {
                  backgroundColor: colors.dangerLight,
                  borderColor: colors.danger,
                  opacity: pressed || saving || deleting ? 0.78 : 1,
                },
              ]}
              onPress={handleDelete}
              disabled={saving || deleting}
            >
              {deleting ? (
                <ActivityIndicator size="small" color={colors.danger} />
              ) : (
                <>
                  <Feather name="trash-2" size={14} color={colors.danger} />
                  <Text style={[styles.removeBtnText, { color: colors.danger }]}>
                    Öğünden Kaldır
                  </Text>
                </>
              )}
            </Pressable>
          </ScrollView>
        </View>
      </KeyboardAvoidingView>
    </Modal>
  );
}

const styles = StyleSheet.create({
  backdrop: {
    flex: 1,
    backgroundColor: 'rgba(17, 24, 39, 0.45)',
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
    alignItems: 'flex-start',
    justifyContent: 'space-between',
    paddingHorizontal: 18,
    paddingVertical: 15,
    borderBottomWidth: 1,
    gap: 12,
  },
  catLine: {
    fontSize: 11,
    fontWeight: '600',
    marginBottom: 4,
    fontVariant: ['tabular-nums'],
  },
  title: {
    fontSize: 18,
    fontWeight: '700',
    letterSpacing: -0.2,
    lineHeight: 23,
  },
  closeBtn: {
    width: 34,
    height: 34,
    borderRadius: 10,
    justifyContent: 'center',
    alignItems: 'center',
  },
  body: {
    padding: 18,
    paddingBottom: 34,
  },
  sectionWrap: {
    marginBottom: 14,
  },
  eyebrow: {
    fontSize: 10,
    fontWeight: '700',
    letterSpacing: 0.7,
    marginBottom: 7,
  },
  catPill: {
    paddingHorizontal: 12,
    paddingVertical: 7,
    borderRadius: 999,
    borderWidth: 1,
  },
  catPillText: {
    fontSize: 12,
    fontWeight: '600',
  },
  portionGrid: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: 7,
    marginBottom: 14,
  },
  portionChip: {
    paddingHorizontal: 11,
    paddingVertical: 7,
    borderRadius: 10,
    borderWidth: 1,
  },
  portionChipText: {
    fontSize: 12,
    fontWeight: '600',
    fontVariant: ['tabular-nums'],
  },
  gramRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingVertical: 12,
    borderTopWidth: 1,
    borderBottomWidth: 1,
    marginBottom: 14,
  },
  gramRowLbl: {
    fontSize: 13,
    fontWeight: '600',
    flexShrink: 1,
    marginRight: 8,
  },
  gramInputBox: {
    flexDirection: 'row',
    alignItems: 'center',
    borderWidth: 1.5,
    borderRadius: 10,
    paddingHorizontal: 10,
    width: 96,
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
  gramUnit: {
    fontSize: 12,
    fontWeight: '600',
    marginLeft: 4,
  },
  gramWarnText: {
    fontSize: 11,
    fontWeight: '600',
    marginBottom: 12,
  },
  liveSummaryBox: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    borderRadius: 14,
    borderWidth: 1,
    paddingVertical: 12,
    paddingHorizontal: 10,
    marginBottom: 10,
  },
  liveMacroCol: {
    flex: 1,
    alignItems: 'center',
  },
  liveMacroVal: {
    fontSize: 16,
    fontWeight: '700',
    fontVariant: ['tabular-nums'],
  },
  liveMacroLbl: {
    fontSize: 11,
    fontWeight: '500',
    marginTop: 2,
  },
  fiberLine: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    paddingVertical: 8,
    borderBottomWidth: 1,
    marginBottom: 12,
  },
  fiberLbl: { fontSize: 12 },
  fiberVal: { fontSize: 12, fontWeight: '600', fontVariant: ['tabular-nums'] },
  microSection: {
    marginBottom: 16,
  },
  microTitle: {
    fontSize: 13,
    fontWeight: '700',
    marginBottom: 8,
  },
  microEmpty: {
    fontSize: 12,
    paddingVertical: 6,
  },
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
  microCellLbl: { fontSize: 11, fontWeight: '500' },
  microCellVal: {
    fontSize: 12,
    fontWeight: '600',
    marginTop: 2,
    fontVariant: ['tabular-nums'],
  },
  saveBtn: {
    height: 46,
    borderRadius: 12,
    justifyContent: 'center',
    alignItems: 'center',
    marginBottom: 10,
  },
  saveBtnText: {
    fontSize: 14,
    fontWeight: '700',
  },
  removeBtn: {
    flexDirection: 'row',
    height: 42,
    borderRadius: 12,
    borderWidth: 1,
    justifyContent: 'center',
    alignItems: 'center',
    gap: 7,
  },
  removeBtnText: {
    fontSize: 13,
    fontWeight: '700',
  },
});

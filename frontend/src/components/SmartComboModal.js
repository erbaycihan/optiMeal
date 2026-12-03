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
  KeyboardAvoidingView,
  Platform,
} from 'react-native';
import { Feather } from '@expo/vector-icons';
import { useTheme } from '../context/ThemeContext';
import { useToast } from '../context/ToastContext';
import { mealApi } from '../api/services';

/**
 * Editorial Performance Akıllı Öğün Tamamlayıcı (Smart Combo) Modalı (Tur 2)
 * - Opsiyonel kalori bütçesi + sade kalan ihtiyaç satırı + 1px hairline ayrılmış kombinasyon öğeleri + tek tıkla ekleme.
 */
export default function SmartComboModal({
  visible,
  date,
  activeCategories = [],
  onClose,
  onComboAdded,
}) {
  const { colors } = useTheme();
  const { showToast } = useToast();

  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(false);
  const [kcalOverrideInput, setKcalOverrideInput] = useState('');
  const [selectedCategoryId, setSelectedCategoryId] = useState(null);
  const [addingIndex, setAddingIndex] = useState(null);

  useEffect(() => {
    if (visible && activeCategories.length > 0) {
      const firstEmpty = activeCategories.find((c) => !c.items || c.items.length === 0);
      const chosen = firstEmpty || activeCategories[activeCategories.length - 1];
      setSelectedCategoryId(chosen.mealCategoryId || null);
    }
  }, [visible, activeCategories]);

  const fetchCombos = useCallback(
    async (overrideVal = '') => {
      setLoading(true);
      try {
        const res = await mealApi.getSmartCombo({
          date,
          comboCount: 3,
          targetKcalOverride: overrideVal,
        });
        setData(res);
      } catch (err) {
        showToast(
          'Kombinasyonlar üretilemedi',
          'error',
          err.response?.data?.message || 'Lütfen bağlantınızı kontrol edin.'
        );
      } finally {
        setLoading(false);
      }
    },
    [date, showToast]
  );

  useEffect(() => {
    if (visible) {
      setKcalOverrideInput('');
      fetchCombos('');
    }
  }, [visible, fetchCombos]);

  const handleApplyFilter = () => {
    fetchCombos(kcalOverrideInput.trim());
  };

  const handleAddCombo = async (combo, idx) => {
    if (!combo?.items?.length) return;
    const chosenCat =
      activeCategories.find((c) => c.mealCategoryId === selectedCategoryId) ||
      activeCategories[0];

    if (!chosenCat) {
      showToast('Aktif öğün bulunamadı', 'warning');
      return;
    }

    setAddingIndex(idx);
    try {
      await mealApi.addItemsBatch({
        date,
        mealCategoryId: chosenCat.mealCategoryId,
        mealType: chosenCat.mealType,
        items: combo.items.map((it) => ({
          foodId: it.foodId,
          grams: it.grams,
          quantity: it.portionType === 'PORTION' && it.quantity ? it.quantity : 1,
          portionType: it.portionType || 'GRAMS',
          portionLabel: it.portionLabel || `${Math.round(it.grams)}g`,
        })),
      });
      showToast(
        `"${combo.title}" eklendi`,
        'success',
        `${chosenCat.categoryName || chosenCat.title} öğününe ${Math.round(combo.totalKcal || 0)} kcal kaydedildi.`
      );
      if (typeof onComboAdded === 'function') await onComboAdded();
      onClose();
    } catch (err) {
      showToast(
        'Kombinasyon eklenemedi',
        'error',
        err.response?.data?.message || 'Kayıt sırasında hata oluştu.'
      );
    } finally {
      setAddingIndex(null);
    }
  };

  const rem = data?.remainingTargets || {};

  return (
    <Modal visible={Boolean(visible)} transparent animationType="slide" onRequestClose={onClose}>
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
          {/* Header */}
          <View
            style={[
              styles.header,
              { backgroundColor: colors.surface, borderBottomColor: colors.border },
            ]}
          >
            <View style={{ flex: 1 }}>
              <Text style={[styles.title, { color: colors.textPrimary }]}>
                Akıllı Öğün Tamamlayıcı
              </Text>
              <Text style={[styles.subtitle, { color: colors.textSecondary }]}>
                Kalan açığa göre optimize öğün kombinasyonları
              </Text>
            </View>
            <Pressable onPress={onClose} hitSlop={8}>
              <Feather name="x" size={19} color={colors.textPrimary} />
            </Pressable>
          </View>

          <ScrollView
            contentContainerStyle={styles.body}
            keyboardShouldPersistTaps="handled"
            showsVerticalScrollIndicator={false}
          >
            {/* Opsiyonel Kalori Bütçesi + Kalan İhtiyaç Özeti (Tek yüzey) */}
            <View
              style={[
                styles.topCard,
                { backgroundColor: colors.surface, borderColor: colors.border },
              ]}
            >
              <View style={styles.filterRow}>
                <TextInput
                  style={[
                    styles.filterInput,
                    { backgroundColor: colors.bg, borderColor: colors.border, color: colors.textPrimary },
                  ]}
                  keyboardType="numeric"
                  placeholder="İsteğe bağlı bütçe (örn. 600 kcal)"
                  placeholderTextColor={colors.textSubtle}
                  value={kcalOverrideInput}
                  onChangeText={setKcalOverrideInput}
                  returnKeyType="done"
                  onSubmitEditing={handleApplyFilter}
                />
                <Pressable
                  style={({ pressed }) => [
                    styles.filterBtn,
                    { backgroundColor: colors.primary, opacity: pressed || loading ? 0.8 : 1 },
                  ]}
                  onPress={handleApplyFilter}
                  disabled={loading}
                >
                  <Text style={[styles.filterBtnText, { color: colors.primaryOn }]}>Hesapla</Text>
                </Pressable>
              </View>

              {data && (
                <Text style={[styles.remLine, { color: colors.textSecondary }]}>
                  <Text style={{ color: colors.textPrimary, fontWeight: '700' }}>
                    Hedef {Math.round(rem.kcal || 0)} kcal
                  </Text>
                  {'  |  '}P {Math.round(rem.protein || 0)}g • K {Math.round(rem.carbs || 0)}g • Y{' '}
                  {Math.round(rem.fat || 0)}g
                </Text>
              )}
            </View>

            {/* Aktif Dinamik Öğün Seçici */}
            {activeCategories.length > 0 && (
              <View style={styles.catSelectorWrap}>
                <Text style={[styles.catSelectorLbl, { color: colors.textSubtle }]}>
                  EKLENECEK ÖĞÜN
                </Text>
                <ScrollView
                  horizontal
                  showsHorizontalScrollIndicator={false}
                  contentContainerStyle={{ gap: 6 }}
                >
                  {activeCategories.map((cat) => {
                    const isSel = selectedCategoryId === cat.mealCategoryId;
                    return (
                      <Pressable
                        key={cat.mealCategoryId || cat.mealType}
                        style={[
                          styles.catPill,
                          {
                            backgroundColor: isSel ? colors.pillActiveBg : colors.surface,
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

            {/* Kombinasyon Listesi */}
            {loading ? (
              <View style={styles.centerBox}>
                <ActivityIndicator size="large" color={colors.primary} />
                <Text style={[styles.centerMsg, { color: colors.textSecondary }]}>
                  Kombinasyonlar optimize ediliyor...
                </Text>
              </View>
            ) : data && data.feasible === false ? (
              <View
                style={[
                  styles.infeasibleCard,
                  { backgroundColor: colors.surface, borderColor: colors.border, borderLeftColor: colors.warning },
                ]}
              >
                <Text style={[styles.infeasibleTitle, { color: colors.textPrimary }]}>
                  Kombinasyon Önerisi Oluşturulmadı
                </Text>
                <Text style={[styles.infeasibleMsg, { color: colors.textSecondary }]}>
                  {data.message || 'Bugün için kalan kalori hedefi tamamlanmış görünüyor.'}
                </Text>
              </View>
            ) : (data?.combos || []).length === 0 ? (
              <View style={styles.centerBox}>
                <Text style={[styles.centerMsg, { color: colors.textSecondary }]}>
                  Uygun kombinasyon bulunamadı.
                </Text>
              </View>
            ) : (
              (data?.combos || []).map((combo, idx) => (
                <View
                  key={`${combo.title}-${idx}`}
                  style={[
                    styles.comboCard,
                    { backgroundColor: colors.surface, borderColor: colors.border },
                  ]}
                >
                  <View style={styles.comboHeader}>
                    <Text style={[styles.comboTitle, { color: colors.textPrimary }]}>
                      {combo.title}
                    </Text>
                    <View style={[styles.matchTag, { backgroundColor: colors.primaryBg }]}>
                      <Text style={[styles.matchTagText, { color: colors.primary }]}>
                        %{combo.matchPercentage || 0} Uyum
                      </Text>
                    </View>
                  </View>

                  {combo.explanation ? (
                    <Text style={[styles.explanation, { color: colors.textSecondary }]}>
                      {combo.explanation}
                    </Text>
                  ) : null}

                  {/* 1px Hairline Besin Satırları */}
                  <View style={[styles.itemsList, { borderTopColor: colors.borderSubtle }]}>
                    {(combo.items || []).map((item, itemIdx) => (
                      <View
                        key={`${item.foodId}-${itemIdx}`}
                        style={[
                          styles.itemRow,
                          itemIdx > 0 && { borderTopWidth: 1, borderTopColor: colors.borderSubtle },
                        ]}
                      >
                        <View style={{ flex: 1 }}>
                          <Text style={[styles.itemName, { color: colors.textPrimary }]}>
                            {item.foodName}
                          </Text>
                          <Text style={[styles.itemMeta, { color: colors.textSubtle }]}>
                            {item.portionLabel || `${Math.round(item.grams)}g`} • P{' '}
                            {Math.round(item.protein || 0)}g • K {Math.round(item.carbs || 0)}g • Y{' '}
                            {Math.round(item.fat || 0)}g
                          </Text>
                        </View>
                        <Text style={[styles.itemKcal, { color: colors.textPrimary }]}>
                          {Math.round(item.kcal || 0)} kcal
                        </Text>
                      </View>
                    ))}
                  </View>

                  <View style={[styles.totalsRow, { borderTopColor: colors.borderSubtle }]}>
                    <Text style={[styles.totalsText, { color: colors.textSecondary }]}>
                      <Text style={{ color: colors.textPrimary, fontWeight: '700' }}>
                        Toplam {Math.round(combo.totalKcal || 0)} kcal
                      </Text>
                      {'  •  '}P {Math.round(combo.totalProtein || 0)}g • K{' '}
                      {Math.round(combo.totalCarbs || 0)}g • Y {Math.round(combo.totalFat || 0)}g
                    </Text>
                  </View>

                  <Pressable
                    style={({ pressed }) => [
                      styles.addBtn,
                      {
                        backgroundColor: colors.primary,
                        opacity: pressed || addingIndex !== null ? 0.85 : 1,
                      },
                    ]}
                    onPress={() => handleAddCombo(combo, idx)}
                    disabled={addingIndex !== null}
                  >
                    {addingIndex === idx ? (
                      <ActivityIndicator size="small" color={colors.primaryOn} />
                    ) : (
                      <Text style={[styles.addBtnText, { color: colors.primaryOn }]}>
                        Tek Tıkla Öğüne Ekle
                      </Text>
                    )}
                  </Pressable>
                </View>
              ))
            )}
          </ScrollView>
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
    paddingVertical: 14,
    borderBottomWidth: 1,
    gap: 10,
  },
  title: { fontSize: 16, fontWeight: '700', letterSpacing: -0.2 },
  subtitle: { fontSize: 12, marginTop: 1 },
  body: { padding: 16, paddingBottom: 34 },
  topCard: {
    borderRadius: 16,
    borderWidth: 1,
    padding: 13,
    marginBottom: 14,
  },
  filterRow: { flexDirection: 'row', gap: 8 },
  filterInput: {
    flex: 1,
    minWidth: 0,
    height: 40,
    borderRadius: 10,
    borderWidth: 1,
    paddingHorizontal: 11,
    fontSize: 13,
    fontWeight: '600',
    fontVariant: ['tabular-nums'],
  },
  filterBtn: {
    paddingHorizontal: 14,
    height: 40,
    borderRadius: 10,
    justifyContent: 'center',
    alignItems: 'center',
  },
  filterBtnText: { fontSize: 12, fontWeight: '700' },
  remLine: { fontSize: 12, marginTop: 10, fontVariant: ['tabular-nums'] },
  catSelectorWrap: { marginBottom: 14 },
  catSelectorLbl: { fontSize: 10, fontWeight: '700', letterSpacing: 0.7, marginBottom: 7 },
  catPill: {
    paddingHorizontal: 12,
    paddingVertical: 7,
    borderRadius: 999,
    borderWidth: 1,
  },
  catPillText: { fontSize: 12, fontWeight: '600' },
  centerBox: { paddingVertical: 40, alignItems: 'center', gap: 10 },
  centerMsg: { fontSize: 13, fontWeight: '500' },
  infeasibleCard: {
    borderRadius: 14,
    borderWidth: 1,
    borderLeftWidth: 3,
    padding: 14,
  },
  infeasibleTitle: { fontSize: 14, fontWeight: '700', marginBottom: 4 },
  infeasibleMsg: { fontSize: 12, lineHeight: 18 },
  comboCard: {
    borderRadius: 18,
    borderWidth: 1,
    padding: 15,
    marginBottom: 12,
  },
  comboHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 8,
    marginBottom: 4,
  },
  comboTitle: { flex: 1, fontSize: 15, fontWeight: '700' },
  matchTag: { paddingHorizontal: 8, paddingVertical: 3, borderRadius: 7 },
  matchTagText: { fontSize: 11, fontWeight: '700', fontVariant: ['tabular-nums'] },
  explanation: { fontSize: 12, lineHeight: 17, marginBottom: 10 },
  itemsList: { borderTopWidth: 1 },
  itemRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingVertical: 9,
    gap: 10,
  },
  itemName: { fontSize: 13, fontWeight: '600' },
  itemMeta: { fontSize: 11, marginTop: 2, fontVariant: ['tabular-nums'] },
  itemKcal: { fontSize: 13, fontWeight: '700', fontVariant: ['tabular-nums'] },
  totalsRow: {
    borderTopWidth: 1,
    paddingTop: 10,
    marginBottom: 12,
  },
  totalsText: { fontSize: 12, fontVariant: ['tabular-nums'] },
  addBtn: {
    height: 44,
    borderRadius: 12,
    justifyContent: 'center',
    alignItems: 'center',
  },
  addBtnText: { fontSize: 13, fontWeight: '700' },
});

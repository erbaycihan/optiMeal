import React, { useState, useEffect, useCallback, useRef } from 'react';
import {
  View,
  Text,
  TextInput,
  StyleSheet,
  ScrollView,
  Pressable,
  RefreshControl,
  ActivityIndicator,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { Feather } from '@expo/vector-icons';
import api from '../api/client';
import { mealApi, foodApi, analyticsApi } from '../api/services';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';
import { useToast } from '../context/ToastContext';
import CalorieRingCard from '../components/CalorieRingCard';
import WaterTrackerCard from '../components/WaterTrackerCard';
import MealSection from '../components/MealSection';
import MicroNutrientModal from '../components/MicroNutrientModal';
import DailyScoreCard from '../components/DailyScoreCard';
import MealCategoryManagerModal from '../components/MealCategoryManagerModal';
import FoodInspectModal from '../components/FoodInspectModal';
import SmartComboModal from '../components/SmartComboModal';
import EditMealItemModal from '../components/EditMealItemModal';
import { getCardElevation } from '../theme/colors';
import { calculateMicroScore } from '../utils/nutritionUtils';
import {
  getLocalDateIso,
  shiftDateIso,
  formatTurkishDate,
  getCategoryMeta,
} from '../utils/foodMeta';

/**
 * Editorial Performance Ana Ekranı (UI Tur 1)
 * - İlk ekranda (Above the Fold) tek parça koyu Hero Dashboard (Halka + Kalori + 3 Makro).
 * - Hemen altında 3'lü kompakt hızlı aksiyon şeridi (Besin İncele, Akıllı Tamamlayıcı, Dünü Kopyala).
 * - Kompakt açılır/kapanır Beslenme Skoru + tek satır Su Takibi + sade hairline Dinamik Öğünler.
 */
export default function DailyScreen({ navigation }) {
  const { profile } = useAuth();
  const { colors } = useTheme();
  const { showToast } = useToast();

  const [currentDate, setCurrentDate] = useState(getLocalDateIso());
  const [dailyData, setDailyData] = useState(null);
  const [dailyScore, setDailyScore] = useState(null);
  const [loading, setLoading] = useState(true);
  const [scoreLoading, setScoreLoading] = useState(false);
  const [refreshing, setRefreshing] = useState(false);
  const [waterLoading, setWaterLoading] = useState(false);
  const [copyingKey, setCopyingKey] = useState(null);
  const [showMicroModal, setShowMicroModal] = useState(false);
  const [showCategoryManager, setShowCategoryManager] = useState(false);
  const [showSmartCombo, setShowSmartCombo] = useState(false);
  const [editingEntry, setEditingEntry] = useState(null);

  // Tıklanınca açılan salt-okunur besin arama barı
  const [searchOpen, setSearchOpen] = useState(false);
  const [inspectQuery, setInspectQuery] = useState('');
  const [inspectResults, setInspectResults] = useState([]);
  const [inspectSearching, setInspectSearching] = useState(false);
  const [inspectTarget, setInspectTarget] = useState(null);
  const searchInputRef = useRef(null);

  const fetchDailyData = useCallback(
    async (isSilent = false) => {
      try {
        if (!isSilent) setLoading(true);
        setScoreLoading(true);
        const [mealsRes, scoreRes] = await Promise.all([
          mealApi.getDaily(currentDate),
          analyticsApi.getDailyScore(currentDate).catch(() => null),
        ]);
        setDailyData(mealsRes);
        if (scoreRes) {
          setDailyScore(scoreRes);
        }
      } catch (err) {
        console.warn('Günlük veriler alınamadı:', err?.message);
      } finally {
        setLoading(false);
        setScoreLoading(false);
        setRefreshing(false);
      }
    },
    [currentDate]
  );

  useEffect(() => {
    fetchDailyData();
  }, [fetchDailyData]);

  useEffect(() => {
    const unsubscribe = navigation.addListener('focus', () => {
      fetchDailyData(true);
    });
    return unsubscribe;
  }, [navigation, fetchDailyData]);

  // Debounced salt-okunur besin arama (GET /api/foods/search?q=...)
  useEffect(() => {
    const q = inspectQuery.trim();
    if (q.length < 2) {
      setInspectResults([]);
      setInspectSearching(false);
      return;
    }

    let active = true;
    setInspectSearching(true);
    const timer = setTimeout(async () => {
      try {
        const list = await foodApi.search(q);
        if (active) {
          setInspectResults((list || []).slice(0, 8));
        }
      } catch (err) {
        if (active) setInspectResults([]);
      } finally {
        if (active) setInspectSearching(false);
      }
    }, 280);

    return () => {
      active = false;
      clearTimeout(timer);
    };
  }, [inspectQuery]);

  const openReadOnlySearch = () => {
    setSearchOpen(true);
    setTimeout(() => {
      searchInputRef.current?.focus?.();
    }, 60);
  };

  const closeReadOnlySearch = () => {
    setSearchOpen(false);
    setInspectQuery('');
    setInspectResults([]);
  };

  const handlePrevDay = () => setCurrentDate((prev) => shiftDateIso(prev, -1));
  const handleNextDay = () => setCurrentDate((prev) => shiftDateIso(prev, 1));
  const handleToday = () => setCurrentDate(getLocalDateIso());
  const isToday = currentDate === getLocalDateIso();

  const refreshScoreOnly = useCallback(async () => {
    try {
      const scoreRes = await analyticsApi.getDailyScore(currentDate);
      setDailyScore(scoreRes);
    } catch (e) {
      // silent
    }
  }, [currentDate]);

  const handleAddWater = async (amountMl = 250) => {
    if (waterLoading) return;
    const step = Number(amountMl) > 0 ? Number(amountMl) : 250;

    setDailyData((prev) => {
      if (!prev || !prev.water) return prev;
      const nextMl = (prev.water.currentMl || 0) + step;
      const targetMl = prev.water.targetMl || 2500;
      return {
        ...prev,
        water: {
          ...prev.water,
          currentMl: nextMl,
          glassCount: Math.round(nextMl / 250),
          percentage: targetMl > 0 ? Math.round((nextMl * 100) / targetMl) : 0,
        },
      };
    });

    setWaterLoading(true);
    try {
      const res = await api.post('/water/add', { date: currentDate, amountMl: step });
      if (res.data) {
        setDailyData((prev) => (prev ? { ...prev, water: res.data } : prev));
      } else {
        fetchDailyData(true);
      }
      refreshScoreOnly();
      showToast(`+${step} ml su eklendi`, 'info');
    } catch (err) {
      fetchDailyData(true);
      showToast('Su kaydı güncellenemedi', 'error');
    } finally {
      setWaterLoading(false);
    }
  };

  const handleRemoveWater = async (amountMl = 250) => {
    if (waterLoading) return;
    const step = Number(amountMl) > 0 ? Number(amountMl) : 250;

    setDailyData((prev) => {
      if (!prev || !prev.water) return prev;
      const nextMl = Math.max(0, (prev.water.currentMl || 0) - step);
      const targetMl = prev.water.targetMl || 2500;
      return {
        ...prev,
        water: {
          ...prev.water,
          currentMl: nextMl,
          glassCount: Math.round(nextMl / 250),
          percentage: targetMl > 0 ? Math.round((nextMl * 100) / targetMl) : 0,
        },
      };
    });

    setWaterLoading(true);
    try {
      const res = await api.post('/water/remove', { date: currentDate, amountMl: step });
      if (res.data) {
        setDailyData((prev) => (prev ? { ...prev, water: res.data } : prev));
      } else {
        fetchDailyData(true);
      }
      refreshScoreOnly();
    } catch (err) {
      fetchDailyData(true);
      showToast('Su kaydı güncellenemedi', 'error');
    } finally {
      setWaterLoading(false);
    }
  };

  const handleDeleteItem = async (itemId) => {
    try {
      await mealApi.deleteItem(itemId);
      await fetchDailyData(true);
      showToast('Besin öğünden kaldırıldı', 'info');
    } catch (err) {
      showToast('Besin silinirken bir hata oluştu', 'error');
    }
  };

  const handleOpenAddFood = (meal) => {
    navigation.navigate('AddFoodModal', {
      mealCategoryId: meal.mealCategoryId || null,
      categoryName: meal.categoryName || meal.title || 'Öğün',
      mealType: meal.mealType,
      date: currentDate,
    });
  };

  const handleCopyYesterday = async (meal = null) => {
    const key = meal ? String(meal.mealCategoryId || meal.mealType) : 'ALL';
    if (copyingKey) return;
    setCopyingKey(key);
    try {
      const res = await mealApi.copyYesterday({
        targetDate: currentDate,
        ...(meal?.mealCategoryId ? { mealCategoryId: meal.mealCategoryId } : {}),
        ...(meal?.mealType && !meal?.mealCategoryId ? { mealType: meal.mealType } : {}),
        skipDuplicates: true,
      });

      await fetchDailyData(true);

      const copied = res?.copiedCount || 0;
      const skippedDup = res?.skippedDuplicates || 0;
      if (copied > 0) {
        const sub =
          skippedDup > 0
            ? `${copied} besin kopyalandı, ${skippedDup} mükerrer atlandı.`
            : `${copied} besin başarıyla aktarıldı.`;
        showToast(res?.message || 'Dünkü öğün kopyalandı', 'success', sub);
      } else if (skippedDup > 0) {
        showToast(
          'Tüm besinler zaten mevcut',
          'info',
          res?.message || `${skippedDup} mükerrer kayıt tekrar eklenmedi.`
        );
      } else {
        showToast(
          'Kopyalanacak kayıt bulunamadı',
          'warning',
          res?.message || 'Önceki güne ait aktif öğün kaydı bulunamadı.'
        );
      }
    } catch (err) {
      showToast(
        'Öğün kopyalanamadı',
        'error',
        err.response?.data?.message || 'Lütfen bağlantınızı kontrol edin.'
      );
    } finally {
      setCopyingKey(null);
    }
  };

  const microScore = calculateMicroScore(
    dailyData?.totals,
    dailyData?.targets,
    dailyData?.micronutrients,
    profile?.gender
  );
  const mealsList = [...(dailyData?.meals || [])].sort(
    (a, b) => (a.displayOrder ?? 999) - (b.displayOrder ?? 999)
  );
  const activeMealCategories = mealsList.filter((m) => m.isActive !== false);

  return (
    <SafeAreaView style={[styles.safeArea, { backgroundColor: colors.bg }]} edges={['top']}>
      {/* Minimal Üst Tarih Çubuğu + Sağda Sade Arama (İncele) İkonu */}
      <View
        style={[
          styles.topHeader,
          { backgroundColor: colors.bg, borderBottomColor: colors.border },
        ]}
      >
        <View style={styles.dateCluster}>
          <Pressable
            style={({ pressed }) => [styles.navChevron, { opacity: pressed ? 0.5 : 1 }]}
            onPress={handlePrevDay}
            hitSlop={10}
          >
            <Feather name="chevron-left" size={19} color={colors.textPrimary} />
          </Pressable>

          <Pressable onPress={isToday ? undefined : handleToday} style={styles.dateLabelBtn}>
            <Text style={[styles.dateText, { color: colors.textPrimary }]}>
              {formatTurkishDate(currentDate, { day: 'numeric', month: 'short', weekday: 'short' })}
            </Text>
            {!isToday && (
              <Text style={[styles.todayInlineText, { color: colors.primary }]}>Bugüne dön</Text>
            )}
          </Pressable>

          <Pressable
            style={({ pressed }) => [styles.navChevron, { opacity: pressed ? 0.5 : 1 }]}
            onPress={handleNextDay}
            hitSlop={10}
          >
            <Feather name="chevron-right" size={19} color={colors.textPrimary} />
          </Pressable>
        </View>

        <Pressable
          style={({ pressed }) => [
            styles.headerSearchBtn,
            {
              backgroundColor: searchOpen ? colors.surfaceMuted : 'transparent',
              opacity: pressed ? 0.65 : 1,
            },
          ]}
          onPress={() => (searchOpen ? closeReadOnlySearch() : openReadOnlySearch())}
          hitSlop={8}
        >
          <Feather
            name={searchOpen ? 'x' : 'search'}
            size={18}
            color={searchOpen ? colors.textPrimary : colors.textSecondary}
          />
        </Pressable>
      </View>

      {/* İsteğe Bağlı Açılan Salt-Okunur Besin İnceleme Arama Satırı */}
      {searchOpen && (
        <View
          style={[
            styles.searchDrawer,
            { backgroundColor: colors.surface, borderBottomColor: colors.border },
          ]}
        >
          <View
            style={[
              styles.searchField,
              { backgroundColor: colors.bg, borderColor: colors.border },
            ]}
          >
            <Feather name="search" size={15} color={colors.textSubtle} />
            <TextInput
              ref={searchInputRef}
              style={[styles.searchInput, { color: colors.textPrimary }]}
              placeholder="Besin ara ve incele (öğüne eklemeden)..."
              placeholderTextColor={colors.textSubtle}
              value={inspectQuery}
              onChangeText={setInspectQuery}
              returnKeyType="search"
            />
            {inspectSearching ? (
              <ActivityIndicator size="small" color={colors.primary} />
            ) : inspectQuery.length > 0 ? (
              <Pressable onPress={() => setInspectQuery('')} hitSlop={8}>
                <Feather name="x-circle" size={15} color={colors.textSubtle} />
              </Pressable>
            ) : null}
          </View>

          {inspectQuery.trim().length >= 2 && !inspectSearching && (
            <View style={styles.searchResultsWrap}>
              {inspectResults.length === 0 ? (
                <Text style={[styles.searchEmpty, { color: colors.textSecondary }]}>
                  &quot;{inspectQuery.trim()}&quot; için yayındaki besin bulunamadı.
                </Text>
              ) : (
                inspectResults.map((food, idx) => {
                  const catMeta = getCategoryMeta(food.category);
                  return (
                    <Pressable
                      key={food.id}
                      style={({ pressed }) => [
                        styles.searchResultRow,
                        idx > 0 && { borderTopWidth: 1, borderTopColor: colors.borderSubtle },
                        { opacity: pressed ? 0.7 : 1 },
                      ]}
                      onPress={() => setInspectTarget(food)}
                    >
                      <View style={{ flex: 1, minWidth: 0 }}>
                        <Text
                          style={[styles.searchResName, { color: colors.textPrimary }]}
                          numberOfLines={1}
                        >
                          {food.name}
                        </Text>
                        <Text style={[styles.searchResMeta, { color: colors.textSecondary }]}>
                          100g • {Math.round(food.kcal || 0)} kcal • P {food.protein}g • K {food.carbs}g • Y {food.fat}g • {catMeta.shortLabel}
                        </Text>
                      </View>
                      <Feather name="chevron-right" size={16} color={colors.textSubtle} />
                    </Pressable>
                  );
                })
              )}
            </View>
          )}
        </View>
      )}

      {/* Ana İçerik */}
      {loading && !dailyData ? (
        <View style={styles.loadingContainer}>
          <ActivityIndicator size="large" color={colors.primary} />
          <Text style={[styles.loadingText, { color: colors.textSecondary }]}>
            Günlük özet yükleniyor...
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
                fetchDailyData(true);
              }}
              colors={[colors.primary]}
              tintColor={colors.primary}
            />
          }
        >
          {/* 1. Tek Parça Koyu Obsidyen Hero Dashboard (Halka + Kalori + 3 Makro) */}
          <CalorieRingCard
            totals={dailyData?.totals}
            targets={dailyData?.targets}
            profile={profile}
            calorieBankingEnabled={Boolean(dailyData?.calorieBankingEnabled)}
            effectiveTargetKcal={dailyData?.effectiveTargetKcal}
            calorieBankingAdjustment={dailyData?.calorieBankingAdjustment}
          />

          {/* 2. Kompakt Hızlı Aksiyon Şeridi (Tek yatay satırda 3 sade hairline buton) */}
          <View style={styles.quickStrip}>
            <Pressable
              style={({ pressed }) => [
                styles.quickStripBtn,
                {
                  backgroundColor: colors.surface,
                  borderColor: colors.border,
                  opacity: pressed ? 0.78 : 1,
                },
                getCardElevation(colors),
              ]}
              onPress={openReadOnlySearch}
            >
              <Feather name="eye" size={14} color={colors.primary} />
              <Text style={[styles.quickStripText, { color: colors.textPrimary }]} numberOfLines={1}>
                Besin İncele
              </Text>
            </Pressable>

            <Pressable
              style={({ pressed }) => [
                styles.quickStripBtn,
                {
                  backgroundColor: colors.surface,
                  borderColor: colors.border,
                  opacity: pressed ? 0.78 : 1,
                },
                getCardElevation(colors),
              ]}
              onPress={() => setShowSmartCombo(true)}
            >
              <Feather name="layers" size={14} color={colors.primary} />
              <Text style={[styles.quickStripText, { color: colors.textPrimary }]} numberOfLines={1}>
                Tamamlayıcı
              </Text>
            </Pressable>

            <Pressable
              style={({ pressed }) => [
                styles.quickStripBtn,
                {
                  backgroundColor: colors.surface,
                  borderColor: colors.border,
                  opacity: pressed || copyingKey === 'ALL' ? 0.7 : 1,
                },
                getCardElevation(colors),
              ]}
              onPress={() => handleCopyYesterday(null)}
              disabled={!!copyingKey}
            >
              {copyingKey === 'ALL' ? (
                <ActivityIndicator size="small" color={colors.primary} />
              ) : (
                <Feather name="copy" size={14} color={colors.primary} />
              )}
              <Text style={[styles.quickStripText, { color: colors.textPrimary }]} numberOfLines={1}>
                Dünü Kopyala
              </Text>
            </Pressable>
          </View>

          {/* 3. Kompakt Açılır/Kapanır Günlük Beslenme Skoru Kartı */}
          <DailyScoreCard
            scoreData={dailyScore}
            loading={scoreLoading}
            onOpenAnalytics={() => navigation.navigate('Analytics')}
            onInspectFood={(sug) =>
              sug?.foodId && setInspectTarget({ id: sug.foodId, name: sug.foodName })
            }
          />

          {/* 4. Minimal Tek Satır Su Takibi */}
          <WaterTrackerCard
            water={dailyData?.water}
            onAddWater={handleAddWater}
            onRemoveWater={handleRemoveWater}
            loading={waterLoading}
          />

          {/* 5. Dinamik Öğünler Bölümü */}
          <View style={styles.sectionHeader}>
            <Text style={[styles.sectionTitle, { color: colors.textPrimary }]}>Öğünler</Text>
            <Pressable
              style={({ pressed }) => ({ opacity: pressed ? 0.6 : 1 })}
              onPress={() => setShowCategoryManager(true)}
              hitSlop={8}
            >
              <Text style={[styles.sectionAction, { color: colors.primary }]}>Düzenle</Text>
            </Pressable>
          </View>

          {mealsList.map((meal) => {
            const mealKey = String(meal.mealCategoryId || meal.mealType);
            return (
              <MealSection
                key={mealKey}
                meal={meal}
                onAddFood={handleOpenAddFood}
                onEditItem={(item, targetMeal) => setEditingEntry({ item, meal: targetMeal })}
                onDeleteItem={handleDeleteItem}
                onCopyYesterday={handleCopyYesterday}
                copying={copyingKey === mealKey}
              />
            );
          })}

          {/* İkincil Tek Satır Mikro Besin / RDA Detay Bağlantısı */}
          <Pressable
            style={({ pressed }) => [
              styles.microLineCard,
              {
                backgroundColor: colors.surface,
                borderColor: colors.border,
                opacity: pressed ? 0.78 : 1,
              },
              getCardElevation(colors),
            ]}
            onPress={() => setShowMicroModal(true)}
          >
            <Text style={[styles.microLineLabel, { color: colors.textSecondary }]}>
              Mikro Besin ve Lif (RDA)
            </Text>
            <View style={styles.microLineRight}>
              <Text style={[styles.microLineVal, { color: colors.textPrimary }]}>
                %{microScore.overallScore}
              </Text>
              <Feather name="chevron-right" size={15} color={colors.textSubtle} />
            </View>
          </Pressable>
        </ScrollView>
      )}

      {/* Modallar */}
      <MicroNutrientModal
        visible={showMicroModal}
        onClose={() => setShowMicroModal(false)}
        totals={dailyData?.totals}
        targets={dailyData?.targets}
        micronutrients={dailyData?.micronutrients}
        gender={profile?.gender}
      />

      <MealCategoryManagerModal
        visible={showCategoryManager}
        onClose={() => setShowCategoryManager(false)}
        todayMeals={mealsList}
        onCategoriesChanged={() => fetchDailyData(true)}
      />

      <FoodInspectModal
        visible={!!inspectTarget}
        initialFoodId={inspectTarget?.id}
        initialFood={inspectTarget}
        date={currentDate}
        onClose={() => setInspectTarget(null)}
      />

      <SmartComboModal
        visible={showSmartCombo}
        date={currentDate}
        activeCategories={activeMealCategories}
        onClose={() => setShowSmartCombo(false)}
        onComboAdded={() => fetchDailyData(true)}
      />

      <EditMealItemModal
        visible={!!editingEntry}
        item={editingEntry?.item}
        currentCategoryId={editingEntry?.meal?.mealCategoryId}
        activeCategories={activeMealCategories}
        onClose={() => setEditingEntry(null)}
        onSaved={() => fetchDailyData(true)}
      />
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  safeArea: {
    flex: 1,
  },
  topHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 16,
    paddingVertical: 10,
    borderBottomWidth: 1,
  },
  dateCluster: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
  },
  navChevron: {
    padding: 4,
  },
  dateLabelBtn: {
    alignItems: 'center',
  },
  dateText: {
    fontSize: 15,
    fontWeight: '700',
    letterSpacing: -0.2,
    fontVariant: ['tabular-nums'],
  },
  todayInlineText: {
    fontSize: 11,
    fontWeight: '600',
    marginTop: 1,
  },
  headerSearchBtn: {
    width: 34,
    height: 34,
    borderRadius: 17,
    justifyContent: 'center',
    alignItems: 'center',
  },
  searchDrawer: {
    paddingHorizontal: 16,
    paddingVertical: 10,
    borderBottomWidth: 1,
  },
  searchField: {
    flexDirection: 'row',
    alignItems: 'center',
    height: 40,
    borderRadius: 12,
    borderWidth: 1,
    paddingHorizontal: 12,
    gap: 8,
  },
  searchInput: {
    flex: 1,
    fontSize: 13,
    fontWeight: '500',
  },
  searchResultsWrap: {
    marginTop: 8,
  },
  searchEmpty: {
    fontSize: 12,
    paddingVertical: 10,
  },
  searchResultRow: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingVertical: 10,
    gap: 10,
  },
  searchResName: {
    fontSize: 14,
    fontWeight: '600',
  },
  searchResMeta: {
    fontSize: 11,
    marginTop: 2,
    fontVariant: ['tabular-nums'],
  },
  loadingContainer: {
    flex: 1,
    justifyContent: 'center',
    alignItems: 'center',
    gap: 10,
  },
  loadingText: {
    fontSize: 13,
    fontWeight: '500',
  },
  scrollContent: {
    paddingTop: 6,
    paddingBottom: 32,
  },
  quickStrip: {
    flexDirection: 'row',
    marginHorizontal: 16,
    marginBottom: 12,
    gap: 8,
  },
  quickStripBtn: {
    flex: 1,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 6,
    height: 40,
    borderRadius: 12,
    borderWidth: 1,
    paddingHorizontal: 8,
  },
  quickStripText: {
    fontSize: 12,
    fontWeight: '600',
  },
  sectionHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 18,
    marginTop: 4,
    marginBottom: 8,
  },
  sectionTitle: {
    fontSize: 16,
    fontWeight: '700',
    letterSpacing: -0.3,
  },
  sectionAction: {
    fontSize: 13,
    fontWeight: '600',
  },
  microLineCard: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginHorizontal: 16,
    marginTop: 4,
    paddingHorizontal: 16,
    paddingVertical: 13,
    borderRadius: 16,
    borderWidth: 1,
  },
  microLineLabel: {
    fontSize: 13,
    fontWeight: '600',
  },
  microLineRight: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
  },
  microLineVal: {
    fontSize: 13,
    fontWeight: '700',
    fontVariant: ['tabular-nums'],
  },
});

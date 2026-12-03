import React, { useState, useEffect, useCallback } from 'react';
import {
  View,
  Text,
  TextInput,
  Pressable,
  StyleSheet,
  FlatList,
  ActivityIndicator,
  KeyboardAvoidingView,
  Platform,
  Modal,
  ScrollView,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { Ionicons, Feather } from '@expo/vector-icons';
import { foodApi, mealApi, recommendationApi } from '../api/services';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';
import { useToast } from '../context/ToastContext';
import {
  QUALITY_BADGE_MAP,
  CATALOG_CATEGORIES,
  getCategoryMeta,
  getLocalDateIso,
  getDominantNeedMeta,
  rankLocalFoodsByQuery,
} from '../utils/foodMeta';
import { buildFoodMicronutrients, formatMicroAmount, RDA_TARGETS } from '../utils/nutritionUtils';

// Geriye dönük uyumluluk için dışa aktarılır
export { getCategoryMeta };

const RECENT_SEARCHES_KEY = 'optiMeal_recent_searches_v1';

/**
 * Editorial Performance Besin Ekleme ve Önerilenler Ekranı (UI Tur 1)
 * - Linear/iOS tarzı tek parçalı Segmented Control (Tümü | Önerilenler | Favorilerim).
 * - Önerilenler sekmesinde tek kompakt ihtiyaç şeridi + pastel kutusuz, satır başı max 1 rozetli liste.
 */
export default function AddFoodModalScreen({ route, navigation }) {
  const {
    mealCategoryId = null,
    categoryName = null,
    mealType = 'KAHVALTI',
    date = getLocalDateIso(),
  } = route.params || {};

  const { profile } = useAuth();
  const { colors } = useTheme();
  const { showToast } = useToast();

  const [activeTab, setActiveTab] = useState('search');
  const [searchQuery, setSearchQuery] = useState('');
  const [foods, setFoods] = useState([]);
  const [recommendationSummary, setRecommendationSummary] = useState(null);
  const [favoriteFoods, setFavoriteFoods] = useState([]);
  const [favoriteIds, setFavoriteIds] = useState([]);
  const [recentSearches, setRecentSearches] = useState([]);
  const [loading, setLoading] = useState(false);

  // Besin Detay Modalı state
  const [detailFood, setDetailFood] = useState(null);
  const [selectionMode, setSelectionMode] = useState('GRAMS'); // 'GRAMS' | 'PORTION'
  const [selectedPortion, setSelectedPortion] = useState(null);
  const [selectedPortionLabel, setSelectedPortionLabel] = useState('');
  const [customGrams, setCustomGrams] = useState('100');

  // Çoklu Seçim Geçici Listesi (Staging)
  const [stagedItems, setStagedItems] = useState([]);
  const [submittingBatch, setSubmittingBatch] = useState(false);

  const loadRecentSearches = async () => {
    try {
      const saved = await AsyncStorage.getItem(RECENT_SEARCHES_KEY);
      if (saved) {
        const parsed = JSON.parse(saved);
        if (Array.isArray(parsed)) setRecentSearches(parsed);
      }
    } catch (e) {
      // ignore
    }
  };

  const saveRecentSearch = async (term) => {
    const cleaned = (term || '').trim();
    if (!cleaned || cleaned.length < 2) return;
    try {
      const updated = [
        cleaned,
        ...recentSearches.filter((item) => item.toLowerCase() !== cleaned.toLowerCase()),
      ].slice(0, 8);
      setRecentSearches(updated);
      await AsyncStorage.setItem(RECENT_SEARCHES_KEY, JSON.stringify(updated));
    } catch (e) {
      // ignore
    }
  };

  const fetchFavorites = useCallback(async () => {
    try {
      const favList = await foodApi.getFavorites();
      setFavoriteFoods(favList);
      setFavoriteIds(favList.map((f) => f.id));
    } catch (err) {
      console.warn('Favoriler yüklenemedi:', err?.message);
    }
  }, []);

  useEffect(() => {
    loadRecentSearches();
    fetchFavorites();
  }, [fetchFavorites]);

  // Sekme ve arama sorgusuna göre besinleri getir
  useEffect(() => {
    let active = true;

    const loadTabFoods = async () => {
      if (activeTab === 'favorites') {
        setLoading(true);
        try {
          const favList = await foodApi.getFavorites();
          if (!active) return;
          setFavoriteFoods(favList);
          setFavoriteIds(favList.map((f) => f.id));
          if (searchQuery.trim()) {
            setFoods(rankLocalFoodsByQuery(favList, searchQuery));
          } else {
            setFoods(favList);
          }
        } catch (err) {
          console.warn('Favoriler alınamadı:', err?.message);
        } finally {
          if (active) setLoading(false);
        }
        return;
      }

      if (activeTab === 'recommended') {
        setLoading(true);
        try {
          const recResp = await recommendationApi.getDailyRecommendations({
            date,
            limit: 15,
          });
          if (!active) return;
          setRecommendationSummary(recResp);
          const recList = recResp?.items || [];
          if (searchQuery.trim()) {
            setFoods(rankLocalFoodsByQuery(recList, searchQuery));
          } else {
            setFoods(recList);
          }
        } catch (err) {
          console.warn('Önerilen besinler alınamadı:', err?.message);
        } finally {
          if (active) setLoading(false);
        }
        return;
      }

      setLoading(true);
      try {
        const list = searchQuery.trim()
          ? await foodApi.search(searchQuery.trim())
          : await foodApi.getAll();
        if (!active) return;
        setFoods(list || []);
      } catch (err) {
        console.warn('Arama hatası:', err?.message);
      } finally {
        if (active) setLoading(false);
      }
    };

    const timer = setTimeout(loadTabFoods, searchQuery.trim() ? 280 : 40);
    return () => {
      active = false;
      clearTimeout(timer);
    };
  }, [activeTab, searchQuery, date]);

  const toggleFavorite = async (food) => {
    if (!food) return;
    const isFav = favoriteIds.includes(food.id);
    try {
      if (isFav) {
        await foodApi.removeFavorite(food.id);
        const nextFavs = favoriteFoods.filter((f) => f.id !== food.id);
        setFavoriteFoods(nextFavs);
        setFavoriteIds(nextFavs.map((f) => f.id));
        if (activeTab === 'favorites') setFoods(nextFavs);
      } else {
        await foodApi.addFavorite(food.id);
        const nextFavs = [...favoriteFoods, food];
        setFavoriteFoods(nextFavs);
        setFavoriteIds(nextFavs.map((f) => f.id));
      }
    } catch (err) {
      showToast('Favori güncellenemedi', 'error');
    }
  };

  // Besine dokunulduğunda detay modalını aç (önerilenlerde suggestedGrams dolu gelir)
  const openFoodDetail = (food) => {
    if (activeTab === 'search' && searchQuery.trim().length >= 2) {
      saveRecentSearch(searchQuery.trim());
    }
    setDetailFood(food);

    if (food.suggestedGrams && Number(food.suggestedGrams) > 0) {
      const sg = Math.round(Number(food.suggestedGrams));
      setSelectionMode('GRAMS');
      setSelectedPortion(null);
      setCustomGrams(String(sg));
      setSelectedPortionLabel(food.suggestedPortionLabel || `${sg}g`);
      return;
    }

    const options = food.portionOptions || [];
    if (options.length > 0) {
      const firstOpt = options[0];
      setSelectionMode('PORTION');
      setSelectedPortion(firstOpt);
      setSelectedPortionLabel(firstOpt.label);
      setCustomGrams(String(Math.round(Number(firstOpt.gramWeight || 100) * 10) / 10));
    } else {
      setSelectionMode('GRAMS');
      setSelectedPortion(null);
      setSelectedPortionLabel('100g');
      setCustomGrams('100');
    }
  };

  const handleSelectPortionOption = (opt) => {
    setSelectionMode('PORTION');
    setSelectedPortion(opt);
    setSelectedPortionLabel(opt.label);
    setCustomGrams(String(Math.round(Number(opt.gramWeight || 100) * 10) / 10));
  };

  const sanitizeGramsInput = (val) => {
    const replaced = String(val || '').replace(',', '.').replace(/[^0-9.]/g, '');
    const dotIdx = replaced.indexOf('.');
    if (dotIdx === -1) return replaced;
    return replaced.slice(0, dotIdx + 1) + replaced.slice(dotIdx + 1).replace(/\./g, '');
  };

  const handleCustomGramsChange = (val) => {
    const cleaned = sanitizeGramsInput(val);
    setSelectionMode('GRAMS');
    setSelectedPortion(null);
    setCustomGrams(cleaned);
    const parsed = parseFloat(cleaned);
    setSelectedPortionLabel(`${Number.isFinite(parsed) ? Math.round(parsed) : 0}g`);
  };

  const matchedAllergies =
    detailFood?.allergens?.filter((a) => profile?.allergies?.includes(a)) || [];

  const rawGrams = parseFloat(String(customGrams || '').replace(',', '.'));
  const isInvalidGrams = !Number.isFinite(rawGrams) || rawGrams <= 0;
  const isOverMaxGrams = Number.isFinite(rawGrams) && rawGrams > 5000;
  const effectiveGrams =
    selectionMode === 'PORTION' && selectedPortion?.gramWeight
      ? Number(selectedPortion.gramWeight)
      : isInvalidGrams
      ? 0
      : Math.min(5000, rawGrams);
  const ratio = effectiveGrams / 100.0;
  const scaleVal = (val) => Math.round((Number(val) || 0) * ratio * 10) / 10;

  const liveNutrition = detailFood
    ? {
        kcal: scaleVal(detailFood.kcal),
        protein: scaleVal(detailFood.protein),
        carbs: scaleVal(detailFood.carbs),
        fat: scaleVal(detailFood.fat),
        fiber: scaleVal(detailFood.fiber),
      }
    : null;

  const detailMicros = detailFood
    ? buildFoodMicronutrients(detailFood, effectiveGrams, null, profile?.gender)
    : null;

  const handleAddToStagingList = () => {
    if (!detailFood || isInvalidGrams || effectiveGrams <= 0) {
      showToast('Geçersiz miktar', 'warning', 'Lütfen 0 gramdan büyük bir miktar girin.');
      return;
    }
    if (isOverMaxGrams) {
      showToast('Miktar sınırı aşıldı', 'warning', 'Tek seferde en fazla 5000 gram ekleyebilirsiniz.');
      return;
    }

    const roundedGrams = Math.round(effectiveGrams * 10) / 10;
    const finalLabel =
      selectionMode === 'PORTION' && selectedPortion?.label
        ? selectedPortion.label
        : `${Math.round(roundedGrams)}g`;

    const stagedEntry = {
      tempId: `${detailFood.id}-${Date.now()}-${Math.random()}`,
      food: detailFood,
      foodId: detailFood.id,
      portionType: selectionMode,
      grams: roundedGrams,
      quantity: 1,
      portionLabel: finalLabel,
      kcal: liveNutrition.kcal,
      protein: liveNutrition.protein,
      carbs: liveNutrition.carbs,
      fat: liveNutrition.fat,
    };

    setStagedItems((prev) => [...prev, stagedEntry]);
    showToast(
      `${detailFood.name} listeye eklendi`,
      'success',
      `${finalLabel} • ${Math.round(liveNutrition.kcal)} kcal`
    );
    setDetailFood(null);
  };

  const removeStagedItem = (tempId) => {
    setStagedItems((prev) => prev.filter((item) => item.tempId !== tempId));
  };

  const handleCompleteBatch = async () => {
    if (stagedItems.length === 0) {
      navigation.goBack();
      return;
    }

    setSubmittingBatch(true);
    try {
      await mealApi.addItemsBatch({
        date,
        mealCategoryId,
        mealType,
        items: stagedItems.map((it) => ({
          foodId: it.foodId,
          grams: it.grams,
          portionLabel: it.portionLabel,
          portionType: it.portionType || 'GRAMS',
          quantity: it.quantity || 1,
        })),
      });
      showToast(
        `${stagedItems.length} besin öğüne kaydedildi`,
        'success',
        `Toplam ${totalStagedKcal} kcal eklendi.`
      );
      navigation.goBack();
    } catch (err) {
      showToast(
        'Kayıt hatası',
        'error',
        err.response?.data?.message || 'Besinler öğüne kaydedilemedi.'
      );
    } finally {
      setSubmittingBatch(false);
    }
  };

  const totalStagedKcal = Math.round(
    stagedItems.reduce((acc, item) => acc + (item.kcal || 0), 0)
  );

  const legacyMealTitles = {
    KAHVALTI: 'Kahvaltı',
    OGLE: 'Öğle Yemeği',
    AKSAM: 'Akşam Yemeği',
    ARA_OGUN: 'Ara Öğün',
  };

  const mealHeading = categoryName || legacyMealTitles[mealType] || 'Öğün';
  const detailCategoryMeta = detailFood ? getCategoryMeta(detailFood.category) : null;
  const detailQuality = QUALITY_BADGE_MAP[detailFood?.qualityRating] || QUALITY_BADGE_MAP.IYI;
  const dominantNeedMeta = recommendationSummary
    ? getDominantNeedMeta(recommendationSummary.dominantNeed, colors)
    : null;

  // Önerilenler sekmesinin üstündeki tek kompakt ihtiyaç şeridi (4 pastel kutu YOK!)
  const renderCompactNeedStrip = () => {
    if (activeTab !== 'recommended' || !recommendationSummary) return null;
    return (
      <View
        style={[
          styles.needStripCard,
          { backgroundColor: colors.surface, borderColor: colors.border },
        ]}
      >
        <View style={styles.needStripTop}>
          <View
            style={[
              styles.needDot,
              { backgroundColor: dominantNeedMeta?.dotColor || colors.primary },
            ]}
          />
          <Text style={[styles.needStripTitle, { color: colors.textPrimary }]}>
            {dominantNeedMeta?.label || 'Dengeli Makro İhtiyacı'}
          </Text>
        </View>
        <Text style={[styles.needStripValues, { color: colors.textSecondary }]}>
          <Text style={{ color: colors.textPrimary, fontWeight: '700' }}>
            Kalan {Math.round(recommendationSummary.remainingKcal || 0)} kcal
          </Text>
          {'  |  '}
          P {Math.round(recommendationSummary.remainingProtein || 0)}g
          {'  •  '}
          K {Math.round(recommendationSummary.remainingCarbs || 0)}g
          {'  •  '}
          Y {Math.round(recommendationSummary.remainingFat || 0)}g
        </Text>
      </View>
    );
  };

  return (
    <SafeAreaView style={[styles.safeArea, { backgroundColor: colors.bg }]} edges={['top']}>
      <KeyboardAvoidingView
        behavior={Platform.OS === 'ios' ? 'padding' : undefined}
        style={{ flex: 1 }}
      >
        {/* Temiz Üst Başlık */}
        <View
          style={[
            styles.header,
            { backgroundColor: colors.bg, borderBottomColor: colors.border },
          ]}
        >
          <Pressable
            style={({ pressed }) => [styles.headerCloseBtn, { opacity: pressed ? 0.5 : 1 }]}
            onPress={() => navigation.goBack()}
            hitSlop={8}
          >
            <Feather name="x" size={20} color={colors.textPrimary} />
          </Pressable>

          <View style={styles.headerCenter}>
            <Text style={[styles.headerTitle, { color: colors.textPrimary }]} numberOfLines={1}>
              {mealHeading}
            </Text>
            <Text style={[styles.headerSub, { color: colors.textSubtle }]}>Besin Ekle</Text>
          </View>

          <Pressable
            style={({ pressed }) => [
              styles.headerDoneBtn,
              {
                backgroundColor: stagedItems.length > 0 ? colors.primary : 'transparent',
                opacity: pressed || submittingBatch ? 0.75 : 1,
              },
            ]}
            onPress={handleCompleteBatch}
            disabled={submittingBatch}
          >
            {submittingBatch ? (
              <ActivityIndicator size="small" color={colors.primaryOn} />
            ) : (
              <Text
                style={[
                  styles.headerDoneText,
                  { color: stagedItems.length > 0 ? colors.primaryOn : colors.textSubtle },
                ]}
              >
                {stagedItems.length > 0 ? `Kaydet (${stagedItems.length})` : 'Kapat'}
              </Text>
            )}
          </Pressable>
        </View>

        {/* Sade Arama Kutusu */}
        <View
          style={[
            styles.searchWrap,
            { backgroundColor: colors.surface, borderColor: colors.border },
          ]}
        >
          <Feather name="search" size={16} color={colors.textSubtle} />
          <TextInput
            style={[styles.searchInput, { color: colors.textPrimary }]}
            placeholder="Besin, yemek veya kategori ara..."
            placeholderTextColor={colors.textSubtle}
            value={searchQuery}
            onChangeText={setSearchQuery}
            returnKeyType="search"
            onSubmitEditing={() => saveRecentSearch(searchQuery)}
          />
          {searchQuery ? (
            <Pressable onPress={() => setSearchQuery('')} hitSlop={8}>
              <Feather name="x-circle" size={16} color={colors.textSubtle} />
            </Pressable>
          ) : null}
        </View>

        {/* Linear / iOS Tarzı Tek Parçalı Segmented Control */}
        <View style={[styles.segmentedTrack, { backgroundColor: colors.surfaceMuted }]}>
          {[
            { id: 'search', label: 'Tümü' },
            { id: 'recommended', label: 'Önerilenler' },
            { id: 'favorites', label: 'Favorilerim' },
          ].map((t) => {
            const isActive = activeTab === t.id;
            return (
              <Pressable
                key={t.id}
                style={[
                  styles.segmentItem,
                  isActive && [
                    styles.segmentItemActive,
                    { backgroundColor: colors.surface },
                  ],
                ]}
                onPress={() => setActiveTab(t.id)}
              >
                <Text
                  style={[
                    styles.segmentLabel,
                    { color: isActive ? colors.textPrimary : colors.textSecondary },
                    isActive && { fontWeight: '700' },
                  ]}
                >
                  {t.label}
                </Text>
              </Pressable>
            );
          })}
        </View>

        {/* Ana Liste */}
        <View style={styles.listArea}>
          {loading ? (
            <View style={styles.centerBox}>
              <ActivityIndicator size="large" color={colors.primary} />
            </View>
          ) : foods.length === 0 ? (
            <View style={{ flex: 1 }}>
              {renderCompactNeedStrip()}
              <View style={styles.centerBox}>
                <Feather
                  name={activeTab === 'favorites' ? 'heart' : 'search'}
                  size={28}
                  color={colors.textSubtle}
                />
                <Text style={[styles.emptyText, { color: colors.textSecondary }]}>
                  {activeTab === 'favorites'
                    ? 'Henüz favori besin eklemediniz.'
                    : 'Aradığınız kriterde besin bulunamadı.'}
                </Text>
              </View>
            </View>
          ) : (
            <FlatList
              data={foods}
              keyExtractor={(item) => String(item.id)}
              keyboardShouldPersistTaps="handled"
              showsVerticalScrollIndicator={false}
              contentContainerStyle={{ paddingBottom: stagedItems.length > 0 ? 150 : 32 }}
              ListHeaderComponent={
                activeTab === 'recommended' ? (
                  renderCompactNeedStrip()
                ) : activeTab === 'search' && !searchQuery.trim() ? (
                  <ScrollView
                    horizontal
                    showsHorizontalScrollIndicator={false}
                    style={{ marginBottom: 10 }}
                    contentContainerStyle={{ gap: 6 }}
                  >
                    {CATALOG_CATEGORIES.map((catItem) => (
                      <Pressable
                        key={catItem.label}
                        style={({ pressed }) => [
                          styles.catFilterPill,
                          {
                            backgroundColor: colors.surface,
                            borderColor: colors.border,
                            opacity: pressed ? 0.75 : 1,
                          },
                        ]}
                        onPress={() => {
                          setSearchQuery(catItem.label);
                          saveRecentSearch(catItem.label);
                        }}
                      >
                        <Text style={[styles.catFilterText, { color: colors.textSecondary }]}>
                          {catItem.short}
                        </Text>
                      </Pressable>
                    ))}
                  </ScrollView>
                ) : null
              }
              renderItem={({ item }) => {
                const isFav = favoriteIds.includes(item.id);
                const hasAllergen = item.allergens?.some((a) => profile?.allergies?.includes(a));
                const isRec = activeTab === 'recommended' && item.matchScore !== undefined;
                const catMeta = getCategoryMeta(item.category);
                const portionText =
                  isRec && item.suggestedGrams
                    ? item.suggestedPortionLabel || `${Math.round(item.suggestedGrams)}g`
                    : '100g';
                const shownKcal = isRec && item.suggestedGrams ? item.suggestedKcal : item.kcal;
                const shownP = isRec && item.suggestedGrams ? item.suggestedProtein : item.protein;
                const shownC = isRec && item.suggestedGrams ? item.suggestedCarbs : item.carbs;
                const shownF = isRec && item.suggestedGrams ? item.suggestedFat : item.fat;

                return (
                  <Pressable
                    style={({ pressed }) => [
                      styles.foodItemCard,
                      {
                        backgroundColor: colors.surface,
                        borderColor: colors.border,
                        opacity: pressed ? 0.8 : 1,
                      },
                    ]}
                    onPress={() => openFoodDetail(item)}
                  >
                    {/* Üst Satır: Yemek Adı + Sağda MAX 1 sade % skor + Kalp + Kompakt + */}
                    <View style={styles.foodTopRow}>
                      <Text
                        style={[styles.foodName, { color: colors.textPrimary }]}
                        numberOfLines={2}
                      >
                        {item.name}
                      </Text>

                      <View style={styles.foodRightActions}>
                        {isRec && (
                          <View style={[styles.singleScorePill, { backgroundColor: colors.primaryBg }]}>
                            <Text style={[styles.singleScoreText, { color: colors.primary }]}>
                              %{item.matchScore}
                            </Text>
                          </View>
                        )}
                        <Pressable
                          onPress={() => toggleFavorite(item)}
                          hitSlop={8}
                          style={styles.iconHit}
                        >
                          <Ionicons
                            name={isFav ? 'heart' : 'heart-outline'}
                            size={18}
                            color={isFav ? colors.protein : colors.textSubtle}
                          />
                        </Pressable>
                        <View style={[styles.plusBtn, { backgroundColor: colors.primary }]}>
                          <Feather name="plus" size={14} color={colors.primaryOn} />
                        </View>
                      </View>
                    </View>

                    {/* Orta Satır: Porsiyon + Kalori (koyu) ve Makrolar (soluk) */}
                    <Text style={[styles.foodMidLine, { color: colors.textSecondary }]}>
                      <Text style={{ color: colors.textPrimary, fontWeight: '700' }}>
                        {portionText} • {Math.round(shownKcal || 0)} kcal
                      </Text>
                      {'  •  '}
                      P {Math.round(shownP || 0)}g • K {Math.round(shownC || 0)}g • Y{' '}
                      {Math.round(shownF || 0)}g
                    </Text>

                    {/* Alt Satır: Sade öneri nedeni (kutusuz!) + Kategori adı */}
                    <Text
                      style={[styles.foodBottomMeta, { color: colors.textSubtle }]}
                      numberOfLines={2}
                    >
                      {isRec && item.recommendationReason
                        ? `${item.recommendationReason} · ${catMeta.shortLabel}`
                        : catMeta.shortLabel}
                    </Text>

                    {hasAllergen && (
                      <Text style={[styles.inlineWarnText, { color: colors.danger }]}>
                        Alerjen uyarısı: profilinizle eşleşen içerik bulunuyor
                      </Text>
                    )}

                    {isRec && Array.isArray(item.healthWarnings) && item.healthWarnings.length > 0 && (
                      <Text style={[styles.inlineWarnText, { color: colors.warning }]}>
                        {item.healthWarnings.join(' • ')}
                      </Text>
                    )}
                  </Pressable>
                );
              }}
            />
          )}
        </View>

        {/* Çoklu Seçim Alt Barı */}
        {stagedItems.length > 0 && (
          <View
            style={[
              styles.stagingBar,
              { backgroundColor: colors.surface, borderTopColor: colors.border },
            ]}
          >
            <ScrollView
              horizontal
              showsHorizontalScrollIndicator={false}
              style={{ maxHeight: 36 }}
              contentContainerStyle={{ gap: 6, paddingBottom: 6 }}
            >
              {stagedItems.map((st) => (
                <View
                  key={st.tempId}
                  style={[
                    styles.stagedChip,
                    { backgroundColor: colors.surfaceMuted, borderColor: colors.border },
                  ]}
                >
                  <Text
                    style={[styles.stagedChipText, { color: colors.textPrimary }]}
                    numberOfLines={1}
                  >
                    {st.food.name} ({st.portionLabel})
                  </Text>
                  <Pressable onPress={() => removeStagedItem(st.tempId)} hitSlop={6}>
                    <Feather name="x" size={13} color={colors.textSecondary} />
                  </Pressable>
                </View>
              ))}
            </ScrollView>

            <View style={styles.stagingFooter}>
              <View>
                <Text style={[styles.stagingCount, { color: colors.textPrimary }]}>
                  {stagedItems.length} besin seçildi
                </Text>
                <Text style={[styles.stagingKcal, { color: colors.textSecondary }]}>
                  Toplam {totalStagedKcal} kcal
                </Text>
              </View>

              <Pressable
                style={({ pressed }) => [
                  styles.completeBtn,
                  { backgroundColor: colors.primary, opacity: pressed || submittingBatch ? 0.85 : 1 },
                ]}
                onPress={handleCompleteBatch}
                disabled={submittingBatch}
              >
                {submittingBatch ? (
                  <ActivityIndicator size="small" color={colors.primaryOn} />
                ) : (
                  <Text style={[styles.completeBtnText, { color: colors.primaryOn }]}>
                    Öğüne Kaydet
                  </Text>
                )}
              </Pressable>
            </View>
          </View>
        )}

        {/* Besin Miktarı & Detay Sheet Modalı */}
        <Modal
          visible={!!detailFood}
          animationType="slide"
          transparent
          onRequestClose={() => setDetailFood(null)}
        >
          <View style={styles.modalBackdrop}>
            <View
              style={[
                styles.detailSheet,
                { backgroundColor: colors.surface, borderColor: colors.border },
              ]}
            >
              {detailFood && detailCategoryMeta && (
                <ScrollView
                  showsVerticalScrollIndicator={false}
                  keyboardShouldPersistTaps="handled"
                  contentContainerStyle={{ paddingBottom: 34 }}
                >
                  <View style={[styles.detailHeader, { borderBottomColor: colors.border }]}>
                    <View style={{ flex: 1, minWidth: 0 }}>
                      <Text style={[styles.detailCatLabel, { color: colors.textSecondary }]}>
                        {detailCategoryMeta.fullLabel} • {detailQuality.label}
                      </Text>
                      <Text style={[styles.detailTitle, { color: colors.textPrimary }]}>
                        {detailFood.name}
                      </Text>
                      <Text style={[styles.detailBaseText, { color: colors.textSubtle }]}>
                        100g: {Math.round(detailFood.kcal || 0)} kcal • P {detailFood.protein}g • K {detailFood.carbs}g • Y {detailFood.fat}g
                      </Text>
                    </View>

                    <View style={styles.detailHeaderBtns}>
                      <Pressable
                        style={[styles.detailIconBtn, { backgroundColor: colors.surfaceMuted }]}
                        onPress={() => toggleFavorite(detailFood)}
                      >
                        <Ionicons
                          name={favoriteIds.includes(detailFood.id) ? 'heart' : 'heart-outline'}
                          size={18}
                          color={
                            favoriteIds.includes(detailFood.id)
                              ? colors.protein
                              : colors.textSecondary
                          }
                        />
                      </Pressable>
                      <Pressable
                        style={[styles.detailIconBtn, { backgroundColor: colors.surfaceMuted }]}
                        onPress={() => setDetailFood(null)}
                      >
                        <Feather name="x" size={18} color={colors.textPrimary} />
                      </Pressable>
                    </View>
                  </View>

                  <View style={styles.detailBody}>
                    {detailFood.recommendationReason ? (
                      <Text style={[styles.detailReasonText, { color: colors.primary }]}>
                        {detailFood.recommendationReason}
                      </Text>
                    ) : null}

                    {matchedAllergies.length > 0 && (
                      <View
                        style={[
                          styles.warnBanner,
                          { backgroundColor: colors.dangerLight, borderColor: colors.danger },
                        ]}
                      >
                        <Feather name="alert-triangle" size={15} color={colors.danger} />
                        <Text style={[styles.warnBannerText, { color: colors.danger }]}>
                          Alerjen uyarısı: [{matchedAllergies.join(', ')}] içerir.
                        </Text>
                      </View>
                    )}

                    {/* Porsiyon Seçenekleri */}
                    <Text style={[styles.detailSectionLbl, { color: colors.textSecondary }]}>
                      Porsiyon Seçimi
                    </Text>
                    <View style={styles.portionGrid}>
                      {detailFood.suggestedGrams ? (
                        <Pressable
                          style={[
                            styles.portionChip,
                            {
                              backgroundColor:
                                selectionMode === 'GRAMS' &&
                                Math.abs(effectiveGrams - Number(detailFood.suggestedGrams)) < 1
                                  ? colors.primaryBg
                                  : colors.surfaceMuted,
                              borderColor:
                                selectionMode === 'GRAMS' &&
                                Math.abs(effectiveGrams - Number(detailFood.suggestedGrams)) < 1
                                  ? colors.primary
                                  : colors.border,
                            },
                          ]}
                          onPress={() => {
                            const sg = Math.round(Number(detailFood.suggestedGrams));
                            setSelectionMode('GRAMS');
                            setSelectedPortion(null);
                            setCustomGrams(String(sg));
                            setSelectedPortionLabel(detailFood.suggestedPortionLabel || `${sg}g`);
                          }}
                        >
                          <Text style={[styles.portionChipText, { color: colors.primary }]}>
                            Önerilen: {detailFood.suggestedPortionLabel || `${Math.round(detailFood.suggestedGrams)}g`}
                          </Text>
                        </Pressable>
                      ) : null}
                      {((detailFood.portionOptions && detailFood.portionOptions.length > 0)
                        ? detailFood.portionOptions
                        : [
                            { label: '50g', gramWeight: 50 },
                            { label: '100g', gramWeight: 100 },
                            { label: '150g', gramWeight: 150 },
                            { label: '200g', gramWeight: 200 },
                          ]
                      ).map((opt, idx) => {
                        const isSel =
                          (selectionMode === 'PORTION'
                            ? selectedPortionLabel === opt.label
                            : Math.abs(effectiveGrams - opt.gramWeight) < 0.5) &&
                          Math.abs(effectiveGrams - opt.gramWeight) < 0.5;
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
                            onPress={() => {
                              if (detailFood.portionOptions && detailFood.portionOptions.length > 0) {
                                handleSelectPortionOption(opt);
                              } else {
                                handleCustomGramsChange(String(opt.gramWeight));
                              }
                            }}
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

                    {/* Serbest Gramaj */}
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
                          value={customGrams}
                          onChangeText={handleCustomGramsChange}
                        />
                        <Text style={[styles.gramUnit, { color: colors.textSecondary }]}>g</Text>
                      </View>
                    </View>

                    {isOverMaxGrams && (
                      <Text style={[styles.gramWarnText, { color: colors.danger }]}>
                        Tek seferde en fazla 5000 g eklenebilir.
                      </Text>
                    )}

                    {/* Canlı Makro Özeti */}
                    {liveNutrition && (
                      <>
                        <View
                          style={[
                            styles.liveMacroBar,
                            {
                              backgroundColor: colors.heroSubtleBg,
                              borderColor: colors.heroBorder,
                            },
                          ]}
                        >
                          <View style={styles.liveMacroCol}>
                            <Text style={[styles.liveMacroVal, { color: colors.primary }]}>
                              {Math.round(liveNutrition.kcal)}
                            </Text>
                            <Text style={[styles.liveMacroLbl, { color: colors.textSecondary }]}>
                              kcal
                            </Text>
                          </View>
                          <View style={styles.liveMacroCol}>
                            <Text style={[styles.liveMacroVal, { color: colors.protein }]}>
                              {liveNutrition.protein}g
                            </Text>
                            <Text style={[styles.liveMacroLbl, { color: colors.textSecondary }]}>
                              Protein
                            </Text>
                          </View>
                          <View style={styles.liveMacroCol}>
                            <Text style={[styles.liveMacroVal, { color: colors.carbs }]}>
                              {liveNutrition.carbs}g
                            </Text>
                            <Text style={[styles.liveMacroLbl, { color: colors.textSecondary }]}>
                              Karb
                            </Text>
                          </View>
                          <View style={styles.liveMacroCol}>
                            <Text style={[styles.liveMacroVal, { color: colors.fat }]}>
                              {liveNutrition.fat}g
                            </Text>
                            <Text style={[styles.liveMacroLbl, { color: colors.textSecondary }]}>
                              Yağ
                            </Text>
                          </View>
                        </View>

                        <View style={[styles.microList, { borderTopColor: colors.borderSubtle }]}>
                          <View style={styles.microRow}>
                            <Text style={[styles.microRowLbl, { color: colors.textSecondary }]}>
                              Diyet Lifi
                            </Text>
                            <Text style={[styles.microRowVal, { color: colors.textPrimary }]}>
                              {formatMicroAmount(liveNutrition.fiber, 'fiber')} g (%{Math.round((liveNutrition.fiber / RDA_TARGETS.fiber) * 100)} RDA)
                            </Text>
                          </View>
                        </View>

                        {detailMicros && (
                          <View style={styles.detailMicroSection}>
                            <Text style={[styles.detailMicroTitle, { color: colors.textPrimary }]}>
                              Vitaminler ve Mineraller ({Math.round(effectiveGrams)}g • %RDA)
                            </Text>
                            {!detailMicros.hasMeaningfulMicros ? (
                              <Text style={[styles.detailMicroEmpty, { color: colors.textSecondary }]}>
                                Bu üründe kayda değer mikro besin bulunmuyor.
                              </Text>
                            ) : (
                              <>
                                <Text style={[styles.microSubGroup, { color: colors.textSubtle }]}>
                                  VİTAMİNLER (6)
                                </Text>
                                <View style={styles.microGrid}>
                                  {detailMicros.vitamins.map((m) => (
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
                                  {detailMicros.minerals.map((m) => (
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

                    <Pressable
                      style={({ pressed }) => [
                        styles.stageBtn,
                        { backgroundColor: colors.primary, opacity: pressed ? 0.85 : 1 },
                      ]}
                      onPress={handleAddToStagingList}
                    >
                      <Text style={[styles.stageBtnText, { color: colors.primaryOn }]}>
                        Listeye Ekle ({liveNutrition ? `${Math.round(liveNutrition.kcal)} kcal` : ''})
                      </Text>
                    </Pressable>
                  </View>
                </ScrollView>
              )}
            </View>
          </View>
        </Modal>
      </KeyboardAvoidingView>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  safeArea: { flex: 1 },
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 16,
    paddingVertical: 11,
    borderBottomWidth: 1,
    gap: 10,
  },
  headerCloseBtn: {
    width: 34,
    height: 34,
    justifyContent: 'center',
    alignItems: 'center',
  },
  headerCenter: {
    flex: 1,
    alignItems: 'center',
  },
  headerTitle: {
    fontSize: 16,
    fontWeight: '700',
    letterSpacing: -0.2,
  },
  headerSub: {
    fontSize: 11,
    fontWeight: '500',
  },
  headerDoneBtn: {
    paddingHorizontal: 12,
    paddingVertical: 7,
    borderRadius: 10,
    minWidth: 64,
    alignItems: 'center',
  },
  headerDoneText: {
    fontSize: 12,
    fontWeight: '700',
  },
  searchWrap: {
    flexDirection: 'row',
    alignItems: 'center',
    marginHorizontal: 16,
    marginTop: 12,
    paddingHorizontal: 12,
    height: 42,
    borderRadius: 12,
    borderWidth: 1,
    gap: 8,
  },
  searchInput: {
    flex: 1,
    fontSize: 13,
    fontWeight: '500',
  },
  segmentedTrack: {
    flexDirection: 'row',
    marginHorizontal: 16,
    marginTop: 10,
    marginBottom: 12,
    padding: 3,
    borderRadius: 12,
  },
  segmentItem: {
    flex: 1,
    alignItems: 'center',
    justifyContent: 'center',
    paddingVertical: 8,
    borderRadius: 9,
  },
  segmentItemActive: {
    shadowColor: '#121417',
    shadowOffset: { width: 0, height: 1 },
    shadowOpacity: 0.06,
    shadowRadius: 3,
    elevation: 1,
  },
  segmentLabel: {
    fontSize: 12,
    fontWeight: '600',
  },
  listArea: {
    flex: 1,
    marginHorizontal: 16,
  },
  centerBox: {
    flex: 1,
    justifyContent: 'center',
    alignItems: 'center',
    paddingVertical: 48,
    gap: 10,
  },
  emptyText: {
    fontSize: 13,
    textAlign: 'center',
  },
  needStripCard: {
    borderRadius: 14,
    borderWidth: 1,
    paddingHorizontal: 14,
    paddingVertical: 12,
    marginBottom: 10,
  },
  needStripTop: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 7,
    marginBottom: 4,
  },
  needDot: {
    width: 6,
    height: 6,
    borderRadius: 3,
  },
  needStripTitle: {
    fontSize: 13,
    fontWeight: '700',
  },
  needStripValues: {
    fontSize: 12,
    fontWeight: '500',
    fontVariant: ['tabular-nums'],
  },
  catFilterPill: {
    paddingHorizontal: 11,
    paddingVertical: 6,
    borderRadius: 999,
    borderWidth: 1,
  },
  catFilterText: {
    fontSize: 12,
    fontWeight: '600',
  },
  foodItemCard: {
    borderRadius: 16,
    borderWidth: 1,
    paddingHorizontal: 14,
    paddingVertical: 13,
    marginBottom: 8,
  },
  foodTopRow: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    justifyContent: 'space-between',
    gap: 10,
  },
  foodName: {
    flex: 1,
    fontSize: 15,
    fontWeight: '600',
    lineHeight: 20,
    letterSpacing: -0.1,
  },
  foodRightActions: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
  },
  singleScorePill: {
    paddingHorizontal: 7,
    paddingVertical: 3,
    borderRadius: 7,
  },
  singleScoreText: {
    fontSize: 11,
    fontWeight: '700',
    fontVariant: ['tabular-nums'],
  },
  iconHit: {
    padding: 2,
  },
  plusBtn: {
    width: 26,
    height: 26,
    borderRadius: 13,
    justifyContent: 'center',
    alignItems: 'center',
  },
  foodMidLine: {
    fontSize: 12,
    marginTop: 5,
    fontVariant: ['tabular-nums'],
  },
  foodBottomMeta: {
    fontSize: 12,
    marginTop: 4,
    lineHeight: 17,
  },
  inlineWarnText: {
    fontSize: 11,
    fontWeight: '600',
    marginTop: 4,
  },
  stagingBar: {
    position: 'absolute',
    bottom: 0,
    left: 0,
    right: 0,
    borderTopWidth: 1,
    paddingHorizontal: 16,
    paddingTop: 10,
    paddingBottom: 16,
  },
  stagedChip: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    paddingHorizontal: 10,
    paddingVertical: 5,
    borderRadius: 8,
    borderWidth: 1,
  },
  stagedChipText: {
    fontSize: 11,
    fontWeight: '600',
    maxWidth: 180,
  },
  stagingFooter: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginTop: 6,
  },
  stagingCount: {
    fontSize: 13,
    fontWeight: '700',
    fontVariant: ['tabular-nums'],
  },
  stagingKcal: {
    fontSize: 12,
    fontWeight: '500',
    fontVariant: ['tabular-nums'],
  },
  completeBtn: {
    paddingHorizontal: 18,
    height: 42,
    borderRadius: 12,
    justifyContent: 'center',
    alignItems: 'center',
  },
  completeBtnText: {
    fontSize: 13,
    fontWeight: '700',
  },
  modalBackdrop: {
    flex: 1,
    backgroundColor: 'rgba(18, 20, 23, 0.56)',
    justifyContent: 'flex-end',
    alignItems: 'center',
  },
  detailSheet: {
    width: '100%',
    maxWidth: Platform.OS === 'web' ? 460 : '100%',
    alignSelf: 'center',
    maxHeight: '88%',
    borderTopLeftRadius: 24,
    borderTopRightRadius: 24,
    borderTopWidth: 1,
    overflow: 'hidden',
  },
  detailHeader: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    paddingHorizontal: 18,
    paddingVertical: 16,
    borderBottomWidth: 1,
    gap: 12,
  },
  detailCatLabel: {
    fontSize: 11,
    fontWeight: '600',
    marginBottom: 4,
  },
  detailTitle: {
    fontSize: 18,
    fontWeight: '700',
    lineHeight: 24,
  },
  detailBaseText: {
    fontSize: 12,
    marginTop: 4,
    fontVariant: ['tabular-nums'],
  },
  detailHeaderBtns: {
    flexDirection: 'row',
    gap: 8,
  },
  detailIconBtn: {
    width: 34,
    height: 34,
    borderRadius: 10,
    justifyContent: 'center',
    alignItems: 'center',
  },
  detailBody: {
    padding: 18,
  },
  detailReasonText: {
    fontSize: 12,
    fontWeight: '600',
    lineHeight: 18,
    marginBottom: 12,
  },
  warnBanner: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
    padding: 10,
    borderRadius: 10,
    borderWidth: 1,
    marginBottom: 12,
  },
  warnBannerText: {
    flex: 1,
    fontSize: 12,
    fontWeight: '600',
  },
  detailSectionLbl: {
    fontSize: 12,
    fontWeight: '600',
    marginBottom: 8,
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
    marginBottom: 16,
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
  liveMacroBar: {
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
  microList: {
    borderTopWidth: 1,
    marginBottom: 10,
  },
  microRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    paddingVertical: 8,
  },
  microRowLbl: {
    fontSize: 12,
  },
  microRowVal: {
    fontSize: 12,
    fontWeight: '600',
    fontVariant: ['tabular-nums'],
  },
  detailMicroSection: {
    marginBottom: 16,
  },
  detailMicroTitle: {
    fontSize: 13,
    fontWeight: '700',
    marginBottom: 8,
  },
  detailMicroEmpty: {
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
  stageBtn: {
    height: 48,
    borderRadius: 14,
    justifyContent: 'center',
    alignItems: 'center',
  },
  stageBtnText: {
    fontSize: 14,
    fontWeight: '700',
    fontVariant: ['tabular-nums'],
  },
});

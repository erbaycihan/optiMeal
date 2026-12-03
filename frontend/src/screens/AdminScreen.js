import React, { useState, useEffect, useCallback } from 'react';
import {
  View,
  Text,
  TextInput,
  Pressable,
  StyleSheet,
  ScrollView,
  FlatList,
  ActivityIndicator,
  Switch,
  Modal,
  KeyboardAvoidingView,
  Platform,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { Feather } from '@expo/vector-icons';
import { adminFoodApi } from '../api/services';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';
import { getCardElevation } from '../theme/colors';
import { useToast } from '../context/ToastContext';
import ConfirmModal from '../components/ConfirmModal';
import { ALLERGEN_OPTIONS, QUALITY_BADGE_MAP, CATALOG_CATEGORIES, getCategoryMeta } from '../utils/foodMeta';

const QUALITY_OPTIONS = [
  { id: 'COK_IYI', label: 'Çok İyi' },
  { id: 'IYI', label: 'İyi' },
  { id: 'ORTA', label: 'Orta' },
  { id: 'KOTU', label: 'Düşük' },
  { id: 'COK_KOTU', label: 'Sınırlı' },
];

const EMPTY_FORM = {
  id: null,
  name: '',
  isComposite: false,
  baseUnit: 'GRAM',
  servingSizeUnit: '100g',
  kcal: '',
  protein: '',
  carbs: '',
  fat: '',
  fiber: '',
  category: CATALOG_CATEGORIES[0].label,
  qualityRating: 'IYI',
  allergens: [],
};

/**
 * Editorial Performance Yönetici Besin Kütüphanesi (Tur 2)
 * - iOS/Linear Segmented Control (Yayında / Hazır Havuz)
 * - Tek yüzeyde 1px hairline ayraçlı kompakt satırlar + koyu heroBg sticky toplu yayınlama barı.
 */
export default function AdminScreen({ navigation }) {
  const { user } = useAuth();
  const { colors } = useTheme();
  const { showToast } = useToast();

  const [activeTab, setActiveTab] = useState('PUBLISHED');
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedCategory, setSelectedCategory] = useState('ALL');
  const [categories, setCategories] = useState(CATALOG_CATEGORIES.map((c) => c.label));

  const [items, setItems] = useState([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);
  const [publishedCount, setPublishedCount] = useState(0);
  const [catalogCount, setCatalogCount] = useState(0);
  const [loading, setLoading] = useState(true);
  const [loadingMore, setLoadingMore] = useState(false);

  const [selectedIds, setSelectedIds] = useState([]);
  const [batchPublishing, setBatchPublishing] = useState(false);
  const [actionBusyId, setActionBusyId] = useState(null);

  const [editorMode, setEditorMode] = useState(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [submittingForm, setSubmittingForm] = useState(false);

  const [deleteTarget, setDeleteTarget] = useState(null);
  const [deleting, setDeleting] = useState(false);

  const fetchList = useCallback(
    async ({ tab = activeTab, query = searchQuery, category = selectedCategory, pageNum = 0, append = false } = {}) => {
      try {
        if (append) setLoadingMore(true);
        else setLoading(true);

        const resp =
          tab === 'CATALOG'
            ? await adminFoodApi.getCatalog({ category, query, page: pageNum, size: 30 })
            : await adminFoodApi.getFoods({ status: 'PUBLISHED', category, query, page: pageNum, size: 30 });

        const nextItems = resp?.items || [];
        setItems((prev) => (append ? [...prev, ...nextItems] : nextItems));
        setPage(resp?.page ?? pageNum);
        setTotalPages(resp?.totalPages ?? 1);
        setTotalElements(resp?.totalElements ?? nextItems.length);
        setPublishedCount(resp?.publishedCount ?? 0);
        setCatalogCount(resp?.catalogCount ?? 0);
        if (Array.isArray(resp?.categories) && resp.categories.length > 0) {
          setCategories(resp.categories);
        }
      } catch (err) {
        showToast('Besin listesi alınamadı', 'error');
      } finally {
        setLoading(false);
        setLoadingMore(false);
      }
    },
    [activeTab, searchQuery, selectedCategory, showToast]
  );

  useEffect(() => {
    if (user?.role !== 'ADMIN') return;
    setSelectedIds([]);
    const timer = setTimeout(() => {
      fetchList({ tab: activeTab, query: searchQuery, category: selectedCategory, pageNum: 0, append: false });
    }, searchQuery.trim() ? 280 : 40);
    return () => clearTimeout(timer);
  }, [user?.role, activeTab, searchQuery, selectedCategory, fetchList]);

  if (user?.role !== 'ADMIN') {
    return (
      <SafeAreaView style={[styles.safeArea, { backgroundColor: colors.bg }]}>
        <View style={styles.centerBox}>
          <Feather name="shield-off" size={38} color={colors.danger} />
          <Text style={[styles.unauthorizedTitle, { color: colors.textPrimary }]}>
            Yetkisiz Erişim
          </Text>
          <Text style={[styles.unauthorizedSub, { color: colors.textSecondary }]}>
            Bu ekrana yalnızca sistem yöneticisi (ADMIN) hesapları erişebilir.
          </Text>
          <Pressable
            style={[styles.goBackBtn, { backgroundColor: colors.surfaceMuted }]}
            onPress={() => navigation.goBack()}
          >
            <Text style={[styles.goBackBtnText, { color: colors.textPrimary }]}>Geri Dön</Text>
          </Pressable>
        </View>
      </SafeAreaView>
    );
  }

  const openCreateModal = () => {
    setForm({ ...EMPTY_FORM });
    setEditorMode('create');
  };

  const openEditModal = (food, mode = 'edit') => {
    setForm({
      id: food.id,
      name: food.name || '',
      isComposite: Boolean(food.isComposite),
      baseUnit: food.baseUnit || 'GRAM',
      servingSizeUnit: food.servingSizeUnit || '100g',
      kcal: food.kcal !== null && food.kcal !== undefined ? String(food.kcal) : '',
      protein: food.protein !== null && food.protein !== undefined ? String(food.protein) : '',
      carbs: food.carbs !== null && food.carbs !== undefined ? String(food.carbs) : '',
      fat: food.fat !== null && food.fat !== undefined ? String(food.fat) : '',
      fiber: food.fiber !== null && food.fiber !== undefined ? String(food.fiber) : '0',
      category: food.category || CATALOG_CATEGORIES[0].label,
      qualityRating: food.qualityRating || 'IYI',
      allergens: Array.isArray(food.allergens) ? food.allergens : [],
    });
    setEditorMode(mode);
  };

  const toggleFormAllergen = (a) => {
    setForm((prev) => ({
      ...prev,
      allergens: prev.allergens.includes(a)
        ? prev.allergens.filter((x) => x !== a)
        : [...prev.allergens, a],
    }));
  };

  const handleSubmitEditor = async () => {
    if (!form.name.trim() || !form.kcal || !form.protein || !form.carbs || !form.fat) {
      showToast('Eksik bilgi', 'warning', 'Lütfen besin adı ve temel makro değerlerini girin.');
      return;
    }

    const payload = {
      name: form.name.trim(),
      isComposite: Boolean(form.isComposite),
      baseUnit: form.baseUnit || 'GRAM',
      servingSizeUnit: form.servingSizeUnit.trim() || '100g',
      kcal: parseFloat(form.kcal),
      protein: parseFloat(form.protein),
      carbs: parseFloat(form.carbs),
      fat: parseFloat(form.fat),
      fiber: parseFloat(form.fiber || '0'),
      vitaminA: 0,
      vitaminC: 0,
      calcium: 0,
      iron: 0,
      category: form.category.trim() || CATALOG_CATEGORIES[0].label,
      qualityRating: form.qualityRating || 'IYI',
      allergens: form.allergens,
    };

    setSubmittingForm(true);
    try {
      if (editorMode === 'create') {
        await adminFoodApi.create(payload);
        showToast('Yeni besin yayınlandı', 'success', `"${payload.name}" yayına alındı.`);
      } else if (editorMode === 'edit') {
        await adminFoodApi.update(form.id, payload);
        showToast('Besin güncellendi', 'success', `"${payload.name}" kaydedildi.`);
      } else if (editorMode === 'publishEdit') {
        await adminFoodApi.publish(form.id, payload);
        showToast('Düzenlendi ve yayınlandı', 'success', `"${payload.name}" artık kullanıcılara açık.`);
      }
      setEditorMode(null);
      fetchList({ pageNum: 0, append: false });
    } catch (err) {
      showToast(
        'İşlem başarısız',
        'error',
        err.response?.data?.message || 'Lütfen girdiğiniz değerleri kontrol edin.'
      );
    } finally {
      setSubmittingForm(false);
    }
  };

  const handleQuickPublish = async (food) => {
    setActionBusyId(food.id);
    try {
      await adminFoodApi.publish(food.id);
      setSelectedIds((prev) => prev.filter((id) => id !== food.id));
      showToast('Besin yayınlandı', 'success', `"${food.name}" yayına alındı.`);
      fetchList({ pageNum: 0, append: false });
    } catch (err) {
      showToast('Yayınlama hatası', 'error', err.response?.data?.message || 'Tekrar deneyin.');
    } finally {
      setActionBusyId(null);
    }
  };

  const handleUnpublish = async (food) => {
    setActionBusyId(food.id);
    try {
      await adminFoodApi.unpublish(food.id);
      showToast('Havuza çekildi', 'info', `"${food.name}" katalog havuzuna alındı.`);
      fetchList({ pageNum: 0, append: false });
    } catch (err) {
      showToast('İşlem başarısız', 'error', err.response?.data?.message || 'Tekrar deneyin.');
    } finally {
      setActionBusyId(null);
    }
  };

  const handleConfirmDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    try {
      await adminFoodApi.remove(deleteTarget.id);
      showToast('Besin silindi', 'info', `"${deleteTarget.name}" kalıcı olarak silindi.`);
      setDeleteTarget(null);
      fetchList({ pageNum: 0, append: false });
    } catch (err) {
      showToast(
        'Besin silinemedi',
        'error',
        err.response?.data?.message || 'Geçmiş öğünlerde kullanılan besinler için Havuza Çek kullanın.'
      );
    } finally {
      setDeleting(false);
    }
  };

  const toggleSelectCatalogItem = (id) => {
    setSelectedIds((prev) =>
      prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id]
    );
  };

  const handleToggleSelectPage = () => {
    const visibleIds = items.map((i) => i.id);
    const allSelected = visibleIds.length > 0 && visibleIds.every((id) => selectedIds.includes(id));
    if (allSelected) {
      setSelectedIds((prev) => prev.filter((id) => !visibleIds.includes(id)));
    } else {
      setSelectedIds((prev) => Array.from(new Set([...prev, ...visibleIds])));
    }
  };

  const handleBatchPublish = async () => {
    if (selectedIds.length === 0 || batchPublishing) return;
    setBatchPublishing(true);
    try {
      const res = await adminFoodApi.publishBatch(selectedIds);
      const count = res?.publishedCount ?? selectedIds.length;
      showToast(`${count} besin topluca yayınlandı`, 'success');
      setSelectedIds([]);
      fetchList({ pageNum: 0, append: false });
    } catch (err) {
      showToast('Toplu yayınlama başarısız', 'error', err.response?.data?.message || 'Tekrar deneyin.');
    } finally {
      setBatchPublishing(false);
    }
  };

  const hasMore = page + 1 < totalPages;

  return (
    <SafeAreaView style={[styles.safeArea, { backgroundColor: colors.bg }]} edges={['top']}>
      {/* Üst Başlık */}
      <View
        style={[
          styles.header,
          { backgroundColor: colors.bg, borderBottomColor: colors.border },
        ]}
      >
        <View style={styles.headerLeft}>
          {navigation.canGoBack() && (
            <Pressable style={styles.backBtn} onPress={() => navigation.goBack()} hitSlop={8}>
              <Feather name="arrow-left" size={19} color={colors.textPrimary} />
            </Pressable>
          )}
          <View>
            <Text style={[styles.headerTitle, { color: colors.textPrimary }]}>
              Besin Kütüphanesi
            </Text>
            <Text style={[styles.headerCounters, { color: colors.textSecondary }]}>
              {publishedCount} Yayında • {catalogCount} Havuzda
            </Text>
          </View>
        </View>

        <Pressable
          style={({ pressed }) => [
            styles.createBtn,
            { backgroundColor: colors.primary, opacity: pressed ? 0.82 : 1 },
          ]}
          onPress={openCreateModal}
        >
          <Feather name="plus" size={15} color={colors.primaryOn} />
          <Text style={[styles.createBtnText, { color: colors.primaryOn }]}>Yeni</Text>
        </Pressable>
      </View>

      {/* iOS / Linear Segmented Control */}
      <View style={[styles.segmentedTrack, { backgroundColor: colors.surfaceMuted }]}>
        {[
          { id: 'PUBLISHED', label: `Yayında (${publishedCount})` },
          { id: 'CATALOG', label: `Hazır Havuz (${catalogCount})` },
        ].map((t) => {
          const active = activeTab === t.id;
          return (
            <Pressable
              key={t.id}
              style={[
                styles.segmentItem,
                active && [styles.segmentItemActive, { backgroundColor: colors.surface }],
              ]}
              onPress={() => setActiveTab(t.id)}
            >
              <Text
                style={[
                  styles.segmentLabel,
                  { color: active ? colors.textPrimary : colors.textSecondary },
                  active && { fontWeight: '700' },
                ]}
              >
                {t.label}
              </Text>
            </Pressable>
          );
        })}
      </View>

      {/* Arama Kutusu */}
      <View
        style={[
          styles.searchBar,
          { backgroundColor: colors.surface, borderColor: colors.border },
        ]}
      >
        <Feather name="search" size={15} color={colors.textSubtle} />
        <TextInput
          style={[styles.searchInput, { color: colors.textPrimary }]}
          placeholder={
            activeTab === 'CATALOG' ? 'Hazır besin havuzunda ara...' : 'Yayındaki besinlerde ara...'
          }
          placeholderTextColor={colors.textSubtle}
          value={searchQuery}
          onChangeText={setSearchQuery}
        />
        {searchQuery ? (
          <Pressable onPress={() => setSearchQuery('')} hitSlop={8}>
            <Feather name="x-circle" size={15} color={colors.textSubtle} />
          </Pressable>
        ) : null}
      </View>

      {/* Yatay Kategori Çipleri */}
      <View style={{ maxHeight: 40, marginBottom: 8 }}>
        <ScrollView
          horizontal
          showsHorizontalScrollIndicator={false}
          contentContainerStyle={styles.catChipsScroll}
        >
          <Pressable
            style={[
              styles.catChip,
              {
                backgroundColor: selectedCategory === 'ALL' ? colors.pillActiveBg : colors.surface,
                borderColor: selectedCategory === 'ALL' ? colors.pillActiveBg : colors.border,
              },
            ]}
            onPress={() => setSelectedCategory('ALL')}
          >
            <Text
              style={[
                styles.catChipText,
                { color: selectedCategory === 'ALL' ? colors.pillActiveText : colors.textSecondary },
              ]}
            >
              Tümü
            </Text>
          </Pressable>
          {categories.map((cat) => {
            const isSel = selectedCategory === cat;
            const meta = getCategoryMeta(cat);
            return (
              <Pressable
                key={cat}
                style={[
                  styles.catChip,
                  {
                    backgroundColor: isSel ? colors.pillActiveBg : colors.surface,
                    borderColor: isSel ? colors.pillActiveBg : colors.border,
                  },
                ]}
                onPress={() => setSelectedCategory(cat)}
              >
                <Text
                  style={[
                    styles.catChipText,
                    { color: isSel ? colors.pillActiveText : colors.textSecondary },
                  ]}
                >
                  {meta.shortLabel}
                </Text>
              </Pressable>
            );
          })}
        </ScrollView>
      </View>

      {/* Sayaç ve Toplu Seçim Satırı */}
      <View style={styles.metaStrip}>
        <Text style={[styles.metaStripText, { color: colors.textSubtle }]}>
          {items.length} / {totalElements} besin
        </Text>
        {activeTab === 'CATALOG' && items.length > 0 && (
          <Pressable onPress={handleToggleSelectPage} hitSlop={8}>
            <Text style={[styles.selectAllText, { color: colors.primary }]}>
              {items.every((i) => selectedIds.includes(i.id))
                ? 'Seçimi Temizle'
                : 'Görünenleri Seç'}
            </Text>
          </Pressable>
        )}
      </View>

      {/* Kompakt Tek Yüzeyli Hairline Liste */}
      {loading ? (
        <View style={styles.centerBox}>
          <ActivityIndicator size="large" color={colors.primary} />
        </View>
      ) : (
        <FlatList
          data={items}
          keyExtractor={(item) => String(item.id)}
          showsVerticalScrollIndicator={false}
          contentContainerStyle={[
            styles.listContainer,
            selectedIds.length > 0 && { paddingBottom: 92 },
          ]}
          ListEmptyComponent={
            <View style={styles.centerBox}>
              <Feather name="inbox" size={28} color={colors.textSubtle} />
              <Text style={[styles.emptyListText, { color: colors.textSecondary }]}>
                Bu filtreye uygun besin bulunamadı.
              </Text>
            </View>
          }
          renderItem={({ item, index }) => {
            const isBusy = actionBusyId === item.id;
            const isChecked = selectedIds.includes(item.id);
            const qual = QUALITY_BADGE_MAP[item.qualityRating] || QUALITY_BADGE_MAP.IYI;
            const catMeta = getCategoryMeta(item.category);
            const isFirst = index === 0;
            const isLast = index === items.length - 1;

            return (
              <View
                style={[
                  styles.listRow,
                  {
                    backgroundColor: colors.surface,
                    borderColor: colors.border,
                    borderTopWidth: isFirst ? 1 : 0,
                    borderBottomWidth: 1,
                    borderLeftWidth: 1,
                    borderRightWidth: 1,
                    borderTopLeftRadius: isFirst ? 16 : 0,
                    borderTopRightRadius: isFirst ? 16 : 0,
                    borderBottomLeftRadius: isLast ? 16 : 0,
                    borderBottomRightRadius: isLast ? 16 : 0,
                  },
                ]}
              >
                {activeTab === 'CATALOG' && (
                  <Pressable
                    style={[
                      styles.checkboxBox,
                      {
                        backgroundColor: isChecked ? colors.primary : 'transparent',
                        borderColor: isChecked ? colors.primary : colors.borderDark,
                      },
                    ]}
                    onPress={() => toggleSelectCatalogItem(item.id)}
                    hitSlop={6}
                  >
                    {isChecked && <Feather name="check" size={12} color={colors.primaryOn} />}
                  </Pressable>
                )}

                <View style={styles.rowCenter}>
                  <View style={styles.rowTopLine}>
                    <Text
                      style={[styles.foodTitle, { color: colors.textPrimary }]}
                      numberOfLines={1}
                    >
                      {item.name}
                    </Text>
                    <Text style={[styles.qualLabel, { color: qual.color }]}>{qual.label}</Text>
                  </View>

                  <Text
                    style={[styles.foodMetaLine, { color: colors.textSecondary }]}
                    numberOfLines={1}
                  >
                    {catMeta.shortLabel} • {Math.round(item.kcal || 0)} kcal • P {item.protein} • K{' '}
                    {item.carbs} • Y {item.fat}
                  </Text>

                  {item.allergens && item.allergens.length > 0 && (
                    <Text style={[styles.allergenLine, { color: colors.danger }]} numberOfLines={1}>
                      Alerjen: {item.allergens.join(', ')}
                    </Text>
                  )}
                </View>

                {/* Kompakt Tek Satır Sağ Aksiyonlar */}
                <View style={styles.rowRightActions}>
                  {activeTab === 'CATALOG' ? (
                    <>
                      <Pressable
                        style={({ pressed }) => [
                          styles.publishInlineBtn,
                          {
                            backgroundColor: colors.primaryBg,
                            opacity: pressed || isBusy ? 0.65 : 1,
                          },
                        ]}
                        onPress={() => handleQuickPublish(item)}
                        disabled={isBusy}
                      >
                        {isBusy ? (
                          <ActivityIndicator size="small" color={colors.primary} />
                        ) : (
                          <Text style={[styles.publishInlineText, { color: colors.primary }]}>
                            Yayınla
                          </Text>
                        )}
                      </Pressable>
                      <Pressable
                        style={({ pressed }) => [styles.iconBtn, { opacity: pressed ? 0.55 : 1 }]}
                        onPress={() => openEditModal(item, 'publishEdit')}
                        disabled={isBusy}
                        hitSlop={6}
                      >
                        <Feather name="edit-2" size={15} color={colors.textSecondary} />
                      </Pressable>
                    </>
                  ) : (
                    <>
                      <Pressable
                        style={({ pressed }) => [styles.iconBtn, { opacity: pressed ? 0.55 : 1 }]}
                        onPress={() => openEditModal(item, 'edit')}
                        disabled={isBusy}
                        hitSlop={6}
                      >
                        <Feather name="edit-2" size={15} color={colors.textSecondary} />
                      </Pressable>
                      <Pressable
                        style={({ pressed }) => [styles.iconBtn, { opacity: pressed || isBusy ? 0.5 : 1 }]}
                        onPress={() => handleUnpublish(item)}
                        disabled={isBusy}
                        hitSlop={6}
                      >
                        {isBusy ? (
                          <ActivityIndicator size="small" color={colors.warning} />
                        ) : (
                          <Feather name="archive" size={15} color={colors.warning} />
                        )}
                      </Pressable>
                      <Pressable
                        style={({ pressed }) => [styles.iconBtn, { opacity: pressed ? 0.55 : 1 }]}
                        onPress={() => setDeleteTarget(item)}
                        disabled={isBusy}
                        hitSlop={6}
                      >
                        <Feather name="trash-2" size={15} color={colors.danger} />
                      </Pressable>
                    </>
                  )}
                </View>
              </View>
            );
          }}
          ListFooterComponent={
            hasMore ? (
              <Pressable
                style={({ pressed }) => [
                  styles.loadMoreBtn,
                  {
                    backgroundColor: colors.surface,
                    borderColor: colors.border,
                    opacity: pressed || loadingMore ? 0.75 : 1,
                  },
                ]}
                onPress={() =>
                  fetchList({
                    tab: activeTab,
                    query: searchQuery,
                    category: selectedCategory,
                    pageNum: page + 1,
                    append: true,
                  })
                }
                disabled={loadingMore}
              >
                {loadingMore ? (
                  <ActivityIndicator size="small" color={colors.primary} />
                ) : (
                  <Text style={[styles.loadMoreText, { color: colors.primary }]}>
                    Daha Fazla Yükle ({items.length}/{totalElements})
                  </Text>
                )}
              </Pressable>
            ) : null
          }
        />
      )}

      {/* Tema Uyumlu Sticky Toplu Yayınlama Çubuğu */}
      {activeTab === 'CATALOG' && selectedIds.length > 0 && (
        <View
          style={[
            styles.stickyBatchBar,
            { backgroundColor: colors.surface, borderTopColor: colors.border },
            getCardElevation(colors),
          ]}
        >
          <View>
            <Text style={[styles.batchCountTitle, { color: colors.textPrimary }]}>
              {selectedIds.length} besin seçildi
            </Text>
            <Pressable onPress={() => setSelectedIds([])} hitSlop={6}>
              <Text style={[styles.batchClearText, { color: colors.textSecondary }]}>Temizle</Text>
            </Pressable>
          </View>

          <Pressable
            style={({ pressed }) => [
              styles.batchPublishBtn,
              { backgroundColor: colors.primary, opacity: pressed || batchPublishing ? 0.85 : 1 },
            ]}
            onPress={handleBatchPublish}
            disabled={batchPublishing}
          >
            {batchPublishing ? (
              <ActivityIndicator size="small" color={colors.primaryOn} />
            ) : (
              <Text style={[styles.batchPublishBtnText, { color: colors.primaryOn }]}>
                Seçilenleri Yayınla
              </Text>
            )}
          </Pressable>
        </View>
      )}

      {/* Hairline Oluştur / Düzenle / Düzenleyip Yayınla Modalı */}
      <Modal
        visible={!!editorMode}
        transparent
        animationType="slide"
        onRequestClose={() => setEditorMode(null)}
      >
        <KeyboardAvoidingView
          behavior={Platform.OS === 'ios' ? 'padding' : undefined}
          style={styles.modalBackdrop}
        >
          <View
            style={[
              styles.modalSheet,
              { backgroundColor: colors.surface, borderColor: colors.border },
            ]}
          >
            <View style={[styles.modalHeader, { borderBottomColor: colors.border }]}>
              <Text style={[styles.modalTitle, { color: colors.textPrimary }]}>
                {editorMode === 'create'
                  ? 'Yeni Besin Ekle'
                  : editorMode === 'publishEdit'
                  ? 'Düzenleyip Yayınla'
                  : 'Besini Düzenle'}
              </Text>
              <Pressable onPress={() => setEditorMode(null)} hitSlop={8}>
                <Feather name="x" size={19} color={colors.textPrimary} />
              </Pressable>
            </View>

            <ScrollView
              contentContainerStyle={styles.modalBody}
              keyboardShouldPersistTaps="handled"
            >
              <Text style={[styles.fieldLabel, { color: colors.textSecondary }]}>Besin Adı</Text>
              <TextInput
                style={[
                  styles.input,
                  { backgroundColor: colors.bg, borderColor: colors.border, color: colors.textPrimary },
                ]}
                placeholder="Örn: Zeytinyağlı Enginar"
                placeholderTextColor={colors.textSubtle}
                value={form.name}
                onChangeText={(v) => setForm((p) => ({ ...p, name: v }))}
              />

              <Text style={[styles.fieldLabel, { color: colors.textSecondary, marginTop: 12 }]}>
                Kategori
              </Text>
              <ScrollView
                horizontal
                showsHorizontalScrollIndicator={false}
                contentContainerStyle={{ gap: 6, marginBottom: 12 }}
              >
                {categories.map((cat) => {
                  const sel = form.category === cat;
                  return (
                    <Pressable
                      key={cat}
                      style={[
                        styles.catChip,
                        {
                          backgroundColor: sel ? colors.pillActiveBg : colors.bg,
                          borderColor: sel ? colors.pillActiveBg : colors.border,
                        },
                      ]}
                      onPress={() => setForm((p) => ({ ...p, category: cat }))}
                    >
                      <Text
                        style={[
                          styles.catChipText,
                          { color: sel ? colors.pillActiveText : colors.textSecondary },
                        ]}
                      >
                        {getCategoryMeta(cat).shortLabel}
                      </Text>
                    </Pressable>
                  );
                })}
              </ScrollView>

              <Text style={[styles.fieldLabel, { color: colors.textSecondary }]}>
                100g Değerleri
              </Text>
              <View style={styles.rowInputs}>
                {[
                  { key: 'kcal', label: 'Kalori' },
                  { key: 'protein', label: 'Protein' },
                  { key: 'carbs', label: 'Karb' },
                ].map((f) => (
                  <View key={f.key} style={{ flex: 1, minWidth: 0 }}>
                    <Text style={[styles.microLbl, { color: colors.textSubtle }]}>{f.label}</Text>
                    <TextInput
                      style={[
                        styles.input,
                        { backgroundColor: colors.bg, borderColor: colors.border, color: colors.textPrimary },
                      ]}
                      keyboardType="numeric"
                      value={form[f.key]}
                      onChangeText={(v) => setForm((p) => ({ ...p, [f.key]: v }))}
                    />
                  </View>
                ))}
              </View>

              <View style={[styles.rowInputs, { marginTop: 8 }]}>
                {[
                  { key: 'fat', label: 'Yağ (g)' },
                  { key: 'fiber', label: 'Lif (g)' },
                ].map((f) => (
                  <View key={f.key} style={{ flex: 1, minWidth: 0 }}>
                    <Text style={[styles.microLbl, { color: colors.textSubtle }]}>{f.label}</Text>
                    <TextInput
                      style={[
                        styles.input,
                        { backgroundColor: colors.bg, borderColor: colors.border, color: colors.textPrimary },
                      ]}
                      keyboardType="numeric"
                      value={form[f.key]}
                      onChangeText={(v) => setForm((p) => ({ ...p, [f.key]: v }))}
                    />
                  </View>
                ))}
              </View>

              <Text style={[styles.fieldLabel, { color: colors.textSecondary, marginTop: 14 }]}>
                Kalite Derecesi
              </Text>
              <View style={styles.chipsWrap}>
                {QUALITY_OPTIONS.map((q) => {
                  const sel = form.qualityRating === q.id;
                  return (
                    <Pressable
                      key={q.id}
                      style={[
                        styles.optionChip,
                        {
                          backgroundColor: sel ? colors.primaryBg : colors.bg,
                          borderColor: sel ? colors.primary : colors.border,
                        },
                      ]}
                      onPress={() => setForm((p) => ({ ...p, qualityRating: q.id }))}
                    >
                      <Text
                        style={[
                          styles.optionChipText,
                          { color: sel ? colors.primary : colors.textSecondary },
                        ]}
                      >
                        {q.label}
                      </Text>
                    </Pressable>
                  );
                })}
              </View>

              <View
                style={[
                  styles.switchLine,
                  { borderTopColor: colors.borderSubtle, borderBottomColor: colors.borderSubtle },
                ]}
              >
                <Text style={[styles.switchLabel, { color: colors.textPrimary }]}>
                  Kompozit / Ev Yemeği
                </Text>
                <Switch
                  value={form.isComposite}
                  onValueChange={(v) => setForm((p) => ({ ...p, isComposite: v }))}
                  trackColor={{ false: colors.borderDark, true: colors.primary }}
                  thumbColor="#FFFFFF"
                />
              </View>

              <Text style={[styles.fieldLabel, { color: colors.textSecondary, marginTop: 12 }]}>
                Alerjen Etiketleri
              </Text>
              <View style={styles.chipsWrap}>
                {ALLERGEN_OPTIONS.map((a) => {
                  const sel = form.allergens.includes(a.id);
                  return (
                    <Pressable
                      key={a.id}
                      style={[
                        styles.optionChip,
                        {
                          backgroundColor: sel ? colors.dangerLight : colors.bg,
                          borderColor: sel ? colors.danger : colors.border,
                        },
                      ]}
                      onPress={() => toggleFormAllergen(a.id)}
                    >
                      <Text
                        style={[
                          styles.optionChipText,
                          { color: sel ? colors.danger : colors.textSecondary },
                        ]}
                      >
                        {a.label}
                      </Text>
                    </Pressable>
                  );
                })}
              </View>

              <Pressable
                style={({ pressed }) => [
                  styles.submitBtn,
                  { backgroundColor: colors.primary, opacity: pressed || submittingForm ? 0.85 : 1 },
                ]}
                onPress={handleSubmitEditor}
                disabled={submittingForm}
              >
                {submittingForm ? (
                  <ActivityIndicator color={colors.primaryOn} />
                ) : (
                  <Text style={[styles.submitBtnText, { color: colors.primaryOn }]}>
                    {editorMode === 'create'
                      ? 'Oluştur ve Yayınla'
                      : editorMode === 'publishEdit'
                      ? 'Güncelle ve Yayınla'
                      : 'Değişiklikleri Kaydet'}
                  </Text>
                )}
              </Pressable>
            </ScrollView>
          </View>
        </KeyboardAvoidingView>
      </Modal>

      <ConfirmModal
        visible={!!deleteTarget}
        title="Besin Kalıcı Olarak Silinsin mi?"
        message={
          deleteTarget
            ? `"${deleteTarget.name}" kalıcı olarak silinecek. Geçmiş kullanıcı kayıtlarını korumak istiyorsanız bunun yerine Havuza Çek seçeneğini kullanın.`
            : ''
        }
        confirmText="Kalıcı Sil"
        cancelText="Vazgeç"
        destructive
        loading={deleting}
        onConfirm={handleConfirmDelete}
        onCancel={() => setDeleteTarget(null)}
      />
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
  headerLeft: { flexDirection: 'row', alignItems: 'center', gap: 10, flex: 1 },
  backBtn: { padding: 4 },
  headerTitle: { fontSize: 17, fontWeight: '700', letterSpacing: -0.2 },
  headerCounters: { fontSize: 12, marginTop: 1, fontVariant: ['tabular-nums'] },
  createBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 5,
    paddingHorizontal: 12,
    height: 34,
    borderRadius: 10,
  },
  createBtnText: { fontSize: 12, fontWeight: '700' },
  segmentedTrack: {
    flexDirection: 'row',
    marginHorizontal: 16,
    marginTop: 12,
    marginBottom: 10,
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
  segmentLabel: { fontSize: 12, fontWeight: '600', fontVariant: ['tabular-nums'] },
  searchBar: {
    flexDirection: 'row',
    alignItems: 'center',
    marginHorizontal: 16,
    marginBottom: 8,
    paddingHorizontal: 12,
    height: 40,
    borderRadius: 12,
    borderWidth: 1,
    gap: 8,
  },
  searchInput: { flex: 1, fontSize: 13, fontWeight: '500' },
  catChipsScroll: { paddingHorizontal: 16, gap: 6, alignItems: 'center' },
  catChip: {
    paddingHorizontal: 11,
    paddingVertical: 6,
    borderRadius: 999,
    borderWidth: 1,
  },
  catChipText: { fontSize: 11, fontWeight: '600' },
  metaStrip: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    paddingHorizontal: 18,
    paddingBottom: 8,
  },
  metaStripText: { fontSize: 11, fontWeight: '500', fontVariant: ['tabular-nums'] },
  selectAllText: { fontSize: 12, fontWeight: '600' },
  listContainer: { paddingHorizontal: 16, paddingBottom: 36 },
  listRow: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingHorizontal: 14,
    paddingVertical: 12,
    gap: 10,
  },
  checkboxBox: {
    width: 20,
    height: 20,
    borderRadius: 6,
    borderWidth: 1.5,
    justifyContent: 'center',
    alignItems: 'center',
  },
  rowCenter: { flex: 1, minWidth: 0 },
  rowTopLine: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 8,
  },
  foodTitle: { flex: 1, fontSize: 15, fontWeight: '600', letterSpacing: -0.1 },
  qualLabel: { fontSize: 11, fontWeight: '600' },
  foodMetaLine: { fontSize: 11, marginTop: 3, fontVariant: ['tabular-nums'] },
  allergenLine: { fontSize: 10, fontWeight: '600', marginTop: 2 },
  rowRightActions: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
  },
  publishInlineBtn: {
    paddingHorizontal: 9,
    paddingVertical: 5,
    borderRadius: 8,
  },
  publishInlineText: { fontSize: 11, fontWeight: '700' },
  iconBtn: { padding: 4 },
  loadMoreBtn: {
    height: 42,
    borderRadius: 12,
    borderWidth: 1,
    justifyContent: 'center',
    alignItems: 'center',
    marginTop: 10,
  },
  loadMoreText: { fontSize: 12, fontWeight: '700', fontVariant: ['tabular-nums'] },
  stickyBatchBar: {
    position: 'absolute',
    left: 0,
    right: 0,
    bottom: 0,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 16,
    paddingVertical: 12,
    borderTopWidth: 1,
  },
  batchCountTitle: { fontSize: 13, fontWeight: '700', fontVariant: ['tabular-nums'] },
  batchClearText: { fontSize: 11, fontWeight: '600', marginTop: 2 },
  batchPublishBtn: {
    paddingHorizontal: 16,
    height: 40,
    borderRadius: 12,
    justifyContent: 'center',
    alignItems: 'center',
  },
  batchPublishBtnText: { fontSize: 13, fontWeight: '700' },
  centerBox: { flex: 1, justifyContent: 'center', alignItems: 'center', padding: 28, gap: 10 },
  emptyListText: { fontSize: 13, fontWeight: '500', textAlign: 'center' },
  unauthorizedTitle: { fontSize: 17, fontWeight: '700', marginTop: 8 },
  unauthorizedSub: { fontSize: 13, textAlign: 'center', marginBottom: 16 },
  goBackBtn: { paddingHorizontal: 18, paddingVertical: 10, borderRadius: 10 },
  goBackBtnText: { fontWeight: '600' },
  // Modal
  modalBackdrop: {
    flex: 1,
    backgroundColor: 'rgba(18, 20, 23, 0.56)',
    justifyContent: 'flex-end',
    alignItems: 'center',
  },
  modalSheet: {
    width: '100%',
    maxWidth: Platform.OS === 'web' ? 460 : '100%',
    alignSelf: 'center',
    maxHeight: '90%',
    borderTopLeftRadius: 24,
    borderTopRightRadius: 24,
    borderTopWidth: 1,
    overflow: 'hidden',
  },
  modalHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 18,
    paddingVertical: 15,
    borderBottomWidth: 1,
  },
  modalTitle: { fontSize: 16, fontWeight: '700' },
  modalBody: { padding: 18, paddingBottom: 34 },
  fieldLabel: { fontSize: 12, fontWeight: '600', marginBottom: 6 },
  microLbl: { fontSize: 11, fontWeight: '500', marginBottom: 4 },
  input: {
    borderWidth: 1,
    borderRadius: 11,
    paddingHorizontal: 11,
    height: 42,
    minWidth: 0,
    fontSize: 13,
    fontWeight: '600',
    fontVariant: ['tabular-nums'],
  },
  rowInputs: { flexDirection: 'row', gap: 8 },
  chipsWrap: { flexDirection: 'row', flexWrap: 'wrap', gap: 6, marginBottom: 12 },
  optionChip: {
    paddingHorizontal: 10,
    paddingVertical: 6,
    borderRadius: 9,
    borderWidth: 1,
  },
  optionChipText: { fontSize: 11, fontWeight: '600' },
  switchLine: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingVertical: 12,
    borderTopWidth: 1,
    borderBottomWidth: 1,
    marginTop: 4,
  },
  switchLabel: { fontSize: 13, fontWeight: '600' },
  submitBtn: {
    height: 46,
    borderRadius: 12,
    justifyContent: 'center',
    alignItems: 'center',
    marginTop: 8,
  },
  submitBtnText: { fontSize: 14, fontWeight: '700' },
});

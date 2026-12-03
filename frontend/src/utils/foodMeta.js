// Besin kategorisi kanonik eşleştirme haritası, kalite rozetleri ve tarih yardımcıları

export const QUALITY_BADGE_MAP = {
  COK_IYI: { label: 'Çok İyi', color: '#135D47', bg: 'rgba(19, 93, 71, 0.10)' },
  IYI: { label: 'İyi', color: '#135D47', bg: 'rgba(19, 93, 71, 0.08)' },
  ORTA: { label: 'Orta', color: '#D99B26', bg: 'rgba(217, 155, 38, 0.12)' },
  KOTU: { label: 'Düşük', color: '#E05A47', bg: 'rgba(224, 90, 71, 0.12)' },
  COK_KOTU: { label: 'Sınırlı', color: '#DC2626', bg: 'rgba(220, 38, 38, 0.12)' },
};

export const ALLERGEN_OPTIONS = [
  { id: 'GLUTEN', label: 'Gluten', desc: 'Buğday, arpa' },
  { id: 'LAKTOZ', label: 'Laktoz', desc: 'Süt ürünleri' },
  { id: 'FISTIK', label: 'Yer Fıstığı', desc: 'Fıstık, ezme' },
  { id: 'KABUKLU_YEMISLER', label: 'Sert Kabuklu', desc: 'Ceviz, badem' },
  { id: 'DENIZ_URUNLERI', label: 'Deniz Ürünleri', desc: 'Balık, karides' },
  { id: 'YUMURTA', label: 'Yumurta', desc: 'Tüm yumurta ürünleri' },
  { id: 'SOYA', label: 'Soya', desc: 'Soya sosu, tofu' },
];

export const CHRONIC_OPTIONS = [
  { id: 'DIYABET', label: 'Tip 1 / Tip 2 Diyabet' },
  { id: 'YUKSEK_TANSIYON', label: 'Yüksek Tansiyon (Hipertansiyon)' },
  { id: 'KOLESTEROL', label: 'Yüksek Kolesterol' },
  { id: 'TIROID', label: 'Tiroid / Hipotiroidi' },
  { id: 'COLYAK', label: 'Çölyak (Gluten Hassasiyeti)' },
  { id: 'LAKTOZ_INTOLERANSI', label: 'Laktoz İntoleransı' },
  { id: 'BOBREK', label: 'Böbrek Hassasiyeti' },
  { id: 'YEME_BOZUKLUGU', label: 'Yeme Bozukluğu Geçmişi' },
];

// Backend 10 JSON katalog kategorisinin birebir kanonik tanımları
export const CATALOG_CATEGORIES = [
  { label: 'Kahvaltılık, Süt & Yumurta', short: 'Kahvaltılık', icon: 'coffee' },
  { label: 'Et, Tavuk, Balık & Şarküteri', short: 'Et & Balık', icon: 'target' },
  { label: 'Türk Ev Yemekleri & Çorbalar', short: 'Ev Yemekleri', icon: 'award' },
  { label: 'Ekmek, Tahıl & Bakliyat', short: 'Tahıl & Bakliyat', icon: 'layers' },
  { label: 'Sebze, Salata & Mezeler', short: 'Sebze & Salata', icon: 'sun' },
  { label: 'Meyve, Kuruyemiş & Tohum', short: 'Meyve & Kuruyemiş', icon: 'droplet' },
  { label: 'İçecekler, Kahve & Çay', short: 'İçecekler', icon: 'droplet' },
  { label: 'Atıştırmalık & Tatlılar', short: 'Atıştırmalık', icon: 'star' },
  { label: 'Fast Food & Sokak Lezzetleri', short: 'Fast Food', icon: 'zap' },
  { label: 'Sporcu, Diyet & Ek Ürünler', short: 'Sporcu & Diyet', icon: 'activity' },
];

const normalizeKey = (raw) =>
  String(raw || '')
    .trim()
    .toLocaleLowerCase('tr-TR');

// Kesin birebir kategori eşleştirme haritası (asla "diyet" veya "lezzet" alt dizesiyle "Et & Balık" çakışmaz)
const CANONICAL_CATEGORY_META = {
  [normalizeKey('Kahvaltılık, Süt & Yumurta')]: {
    shortLabel: 'Kahvaltılık & Süt',
    fullLabel: 'Kahvaltılık, Süt & Yumurta',
    featherIcon: 'coffee',
    ionIcon: 'cafe-outline',
    color: '#135D47',
    bg: 'rgba(19, 93, 71, 0.10)',
  },
  [normalizeKey('Et, Tavuk, Balık & Şarküteri')]: {
    shortLabel: 'Et & Balık',
    fullLabel: 'Et, Tavuk, Balık & Şarküteri',
    featherIcon: 'target',
    ionIcon: 'fish-outline',
    color: '#E05A47',
    bg: 'rgba(224, 90, 71, 0.10)',
  },
  [normalizeKey('Türk Ev Yemekleri & Çorbalar')]: {
    shortLabel: 'Ev Yemekleri',
    fullLabel: 'Türk Ev Yemekleri & Çorbalar',
    featherIcon: 'award',
    ionIcon: 'restaurant-outline',
    color: '#D99B26',
    bg: 'rgba(217, 155, 38, 0.10)',
  },
  [normalizeKey('Ekmek, Tahıl & Bakliyat')]: {
    shortLabel: 'Tahıl & Bakliyat',
    fullLabel: 'Ekmek, Tahıl & Bakliyat',
    featherIcon: 'layers',
    ionIcon: 'grid-outline',
    color: '#3B82F6',
    bg: 'rgba(59, 130, 246, 0.10)',
  },
  [normalizeKey('Sebze, Salata & Mezeler')]: {
    shortLabel: 'Sebze & Salata',
    fullLabel: 'Sebze, Salata & Mezeler',
    featherIcon: 'sun',
    ionIcon: 'leaf-outline',
    color: '#135D47',
    bg: 'rgba(19, 93, 71, 0.10)',
  },
  [normalizeKey('Meyve, Kuruyemiş & Tohum')]: {
    shortLabel: 'Meyve & Kuruyemiş',
    fullLabel: 'Meyve, Kuruyemiş & Tohum',
    featherIcon: 'droplet',
    ionIcon: 'nutrition-outline',
    color: '#D99B26',
    bg: 'rgba(217, 155, 38, 0.10)',
  },
  [normalizeKey('İçecekler, Kahve & Çay')]: {
    shortLabel: 'İçecekler',
    fullLabel: 'İçecekler, Kahve & Çay',
    featherIcon: 'droplet',
    ionIcon: 'water-outline',
    color: '#0EA5E9',
    bg: 'rgba(14, 165, 233, 0.10)',
  },
  [normalizeKey('Atıştırmalık & Tatlılar')]: {
    shortLabel: 'Atıştırmalık',
    fullLabel: 'Atıştırmalık & Tatlılar',
    featherIcon: 'star',
    ionIcon: 'ice-cream-outline',
    color: '#D99B26',
    bg: 'rgba(217, 155, 38, 0.10)',
  },
  [normalizeKey('Fast Food & Sokak Lezzetleri')]: {
    shortLabel: 'Fast Food',
    fullLabel: 'Fast Food & Sokak Lezzetleri',
    featherIcon: 'zap',
    ionIcon: 'fast-food-outline',
    color: '#E05A47',
    bg: 'rgba(224, 90, 71, 0.10)',
  },
  [normalizeKey('Sporcu, Diyet & Ek Ürünler')]: {
    shortLabel: 'Sporcu & Diyet',
    fullLabel: 'Sporcu, Diyet & Ek Ürünler',
    featherIcon: 'activity',
    ionIcon: 'barbell-outline',
    color: '#135D47',
    bg: 'rgba(19, 93, 71, 0.10)',
  },
  // Eski sürüm kategori adları için geriye dönük eşleştirme
  [normalizeKey('Geleneksel Ev Yemekleri')]: {
    shortLabel: 'Ev Yemekleri',
    fullLabel: 'Geleneksel Ev Yemekleri',
    featherIcon: 'award',
    ionIcon: 'restaurant-outline',
    color: '#D99B26',
    bg: 'rgba(217, 155, 38, 0.10)',
  },
  [normalizeKey('Ev Yemekleri & Çorbalar')]: {
    shortLabel: 'Ev Yemekleri',
    fullLabel: 'Ev Yemekleri & Çorbalar',
    featherIcon: 'award',
    ionIcon: 'restaurant-outline',
    color: '#D99B26',
    bg: 'rgba(217, 155, 38, 0.10)',
  },
  [normalizeKey('Kahvaltılık & Şarküteri')]: {
    shortLabel: 'Kahvaltılık',
    fullLabel: 'Kahvaltılık & Şarküteri',
    featherIcon: 'coffee',
    ionIcon: 'cafe-outline',
    color: '#135D47',
    bg: 'rgba(19, 93, 71, 0.10)',
  },
  [normalizeKey('Et, Tavuk & Deniz Ürünleri')]: {
    shortLabel: 'Et & Balık',
    fullLabel: 'Et, Tavuk & Deniz Ürünleri',
    featherIcon: 'target',
    ionIcon: 'fish-outline',
    color: '#E05A47',
    bg: 'rgba(224, 90, 71, 0.10)',
  },
  [normalizeKey('Tahıllar, Bakliyat & Karbonhidratlar')]: {
    shortLabel: 'Tahıl & Bakliyat',
    fullLabel: 'Tahıllar, Bakliyat & Karbonhidratlar',
    featherIcon: 'layers',
    ionIcon: 'grid-outline',
    color: '#3B82F6',
    bg: 'rgba(59, 130, 246, 0.10)',
  },
  [normalizeKey('Meyve & Sebzeler')]: {
    shortLabel: 'Meyve & Sebze',
    fullLabel: 'Meyve & Sebzeler',
    featherIcon: 'sun',
    ionIcon: 'leaf-outline',
    color: '#135D47',
    bg: 'rgba(19, 93, 71, 0.10)',
  },
};

export const getCategoryMeta = (category) => {
  const raw = String(category || '').trim();
  if (!raw) {
    return {
      shortLabel: 'Genel',
      fullLabel: 'Genel',
      featherIcon: 'package',
      ionIcon: 'nutrition-outline',
      color: '#5B616E',
      bg: 'rgba(91, 97, 110, 0.10)',
    };
  }

  const key = normalizeKey(raw);
  if (CANONICAL_CATEGORY_META[key]) {
    return CANONICAL_CATEGORY_META[key];
  }

  // Bilinmeyen/özel kategori gelirse ASLA yanlış kategoriye düşme; gelen gerçek metni göster
  return {
    shortLabel: raw,
    fullLabel: raw,
    featherIcon: 'tag',
    ionIcon: 'pricetag-outline',
    color: '#5B616E',
    bg: 'rgba(91, 97, 110, 0.10)',
  };
};

export const getLocalDateIso = (date = new Date()) => {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, '0');
  const d = String(date.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
};

export const shiftDateIso = (dateStr, deltaDays) => {
  const [y, m, d] = (dateStr || getLocalDateIso()).split('-').map(Number);
  const dt = new Date(y, m - 1, d);
  dt.setDate(dt.getDate() + deltaDays);
  return getLocalDateIso(dt);
};

export const formatTurkishDate = (dateStr, options = { weekday: 'short', day: 'numeric', month: 'short' }) => {
  if (!dateStr) return '';
  const [y, m, d] = String(dateStr).split('-').map(Number);
  if (!y || !m || !d) return String(dateStr);
  const dt = new Date(y, m - 1, d);
  return dt.toLocaleDateString('tr-TR', options);
};

export const formatShortDayLabel = (dateStr) => {
  if (!dateStr) return '';
  const [y, m, d] = String(dateStr).split('-').map(Number);
  if (!y || !m || !d) return String(dateStr);
  const dt = new Date(y, m - 1, d);
  return dt.toLocaleDateString('tr-TR', { weekday: 'short', day: 'numeric', month: 'short' });
};

/**
 * Verilen YYYY-MM-DD tarihinin ait olduğu Pazartesi–Pazar takvim haftasını döndürür.
 */
export const getCalendarWeekRange = (dateStr) => {
  const iso = dateStr || getLocalDateIso();
  const [y, m, d] = String(iso).split('-').map(Number);
  const dt = new Date(y, m - 1, d);
  const jsDay = dt.getDay(); // 0=Paz .. 6=Cmt
  const diffToMonday = jsDay === 0 ? -6 : 1 - jsDay;
  const mon = new Date(dt);
  mon.setDate(dt.getDate() + diffToMonday);
  const sun = new Date(mon);
  sun.setDate(mon.getDate() + 6);

  const mondayIso = getLocalDateIso(mon);
  const sundayIso = getLocalDateIso(sun);
  const todayIso = getLocalDateIso();
  const isCurrentWeek = todayIso >= mondayIso && todayIso <= sundayIso;

  return { mondayIso, sundayIso, isCurrentWeek };
};

/**
 * Türkçe duyarlı yerel arama sıralaması (FoodSearchRanker ile uyumlu 5 kademeli öncelik):
 * 1: Adı sorguyla tam eşleşen -> 2: Adı sorguyla başlayan -> 3: Adındaki bir kelimesi başlayan
 * -> 4: Adında geçen -> 5: Kategori eşleşmesi (en sonda).
 */
export const rankLocalFoodsByQuery = (items = [], rawQuery = '') => {
  const q = String(rawQuery || '')
    .trim()
    .toLocaleLowerCase('tr-TR');
  if (!q) return Array.isArray(items) ? items : [];

  const scored = [];
  (items || []).forEach((item, idx) => {
    const name = String(item?.name || '').toLocaleLowerCase('tr-TR');
    const cat = String(item?.category || '').toLocaleLowerCase('tr-TR');
    let tier = 99;
    if (name === q) {
      tier = 1;
    } else if (name.startsWith(q)) {
      tier = 2;
    } else {
      const tokens = name.split(/[\s,()\-/]+/).filter(Boolean);
      if (tokens.some((t) => t.startsWith(q))) {
        tier = 3;
      } else if (name.includes(q)) {
        tier = 4;
      } else if (cat.includes(q)) {
        tier = 5;
      }
    }
    if (tier < 99) {
      scored.push({ item, tier, idx });
    }
  });

  scored.sort((a, b) => (a.tier !== b.tier ? a.tier - b.tier : a.idx - b.idx));
  return scored.map((s) => s.item);
};

export const formatHealthProfileSummary = (allergies = [], chronicConditions = []) => {
  const labelMap = new Map();
  ALLERGEN_OPTIONS.forEach((a) => labelMap.set(a.id, a.label));
  CHRONIC_OPTIONS.forEach((c) => {
    const shortLabel = c.label.split(' (')[0].replace('Tip 1 / Tip 2 ', '');
    labelMap.set(c.id, shortLabel);
  });

  const combined = [
    ...(Array.isArray(allergies) ? allergies : []),
    ...(Array.isArray(chronicConditions) ? chronicConditions : []),
  ]
    .map((id) => labelMap.get(id) || id)
    .filter(Boolean);

  if (combined.length === 0) return 'Kayıtlı kısıtlama yok';
  if (combined.length <= 3) return combined.join(' • ');
  return `${combined.slice(0, 2).join(' • ')} +${combined.length - 2}`;
};

export const getDominantNeedMeta = (dominantNeed, colors) => {
  const key = (dominantNeed || '').toUpperCase();
  switch (key) {
    case 'PROTEIN':
      return { label: 'Öncelik: Protein', color: colors.protein, dotColor: colors.protein };
    case 'CARBS':
      return { label: 'Öncelik: Karbonhidrat', color: colors.carbs, dotColor: colors.carbs };
    case 'FAT':
      return { label: 'Öncelik: Sağlıklı Yağ', color: colors.fat, dotColor: colors.fat };
    case 'FIBER':
      return { label: 'Öncelik: Lif & Yeşillik', color: colors.fiber, dotColor: colors.fiber };
    case 'GOAL_REACHED':
    case 'TARGET_REACHED':
      return { label: 'Günlük Hedef Tamamlandı', color: colors.primary, dotColor: colors.primary };
    case 'BALANCED':
    default:
      return { label: 'Dengeli Makro İhtiyacı', color: colors.primary, dotColor: colors.primary };
  }
};

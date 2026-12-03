import api from './client';

/**
 * OptiMeal Merkezi API Servis Katmanı
 * Tüm endpoint ve query/body alan adları backend Controller/DTO sözleşmeleriyle birebir uyumludur.
 */

// 1. Dinamik Öğün Kategorileri (/api/meal-categories)
export const mealCategoryApi = {
  getAll: () => api.get('/meal-categories').then((r) => r.data || []),
  create: ({ name, displayOrder }) =>
    api
      .post('/meal-categories', {
        name,
        ...(displayOrder !== undefined ? { displayOrder } : {}),
      })
      .then((r) => r.data),
  update: (id, { name, displayOrder }) =>
    api
      .put(`/meal-categories/${id}`, {
        name,
        ...(displayOrder !== undefined ? { displayOrder } : {}),
      })
      .then((r) => r.data),
  reorder: (categoryIds) =>
    api.put('/meal-categories/reorder', { categoryIds }).then((r) => r.data || []),
  remove: (id) => api.delete(`/meal-categories/${id}`).then((r) => r.data),
};

// 2. Öğün, Dünü Kopyala ve Akıllı Kombinasyon (/api/meals)
export const mealApi = {
  getDaily: (date) =>
    api.get('/meals/daily', { params: date ? { date } : {} }).then((r) => r.data),
  addItem: (payload) => api.post('/meals/items', payload).then((r) => r.data),
  updateItem: (itemId, payload) =>
    api.put(`/meals/items/${itemId}`, payload).then((r) => r.data),
  addItemsBatch: ({ date, mealCategoryId, mealType, items }) =>
    api
      .post('/meals/items/batch', {
        date,
        ...(mealCategoryId ? { mealCategoryId } : {}),
        ...(mealType ? { mealType } : {}),
        items,
      })
      .then((r) => r.data || []),
  copyYesterday: ({ targetDate, sourceDate, mealCategoryId, mealType, skipDuplicates = true } = {}) =>
    api
      .post('/meals/copy-yesterday', {
        ...(targetDate ? { targetDate } : {}),
        ...(sourceDate ? { sourceDate } : {}),
        ...(mealCategoryId ? { mealCategoryId } : {}),
        ...(mealType ? { mealType } : {}),
        skipDuplicates,
      })
      .then((r) => r.data),
  getSmartCombo: ({ date, comboCount = 3, targetKcalOverride } = {}) => {
    const params = { comboCount };
    if (date) params.date = date;
    if (
      targetKcalOverride !== undefined &&
      targetKcalOverride !== null &&
      String(targetKcalOverride).trim() !== '' &&
      Number(targetKcalOverride) > 0
    ) {
      params.targetKcalOverride = Number(targetKcalOverride);
    }
    return api.get('/meals/smart-combo', { params }).then((r) => r.data);
  },
  deleteItem: (id) => api.delete(`/meals/items/${id}`).then((r) => r.data),
};

// 3. Öneri Motoru (/api/recommendations & /api/foods/recommended)
export const recommendationApi = {
  getDailyRecommendations: ({ date, limit = 15 } = {}) =>
    api
      .get('/recommendations/daily', {
        params: { ...(date ? { date } : {}), limit },
      })
      .then((r) => r.data),
  getRecommendedFoods: ({ date, limit = 15 } = {}) =>
    api
      .get('/foods/recommended', {
        params: { ...(date ? { date } : {}), limit },
      })
      .then((r) => r.data || []),
};

// 4. Besin Arama, Salt-Okunur İnceleme, Smart Swap & Favoriler (/api/foods)
export const foodApi = {
  getAll: () => api.get('/foods').then((r) => r.data || []),
  search: (q = '') =>
    api.get('/foods/search', { params: { q } }).then((r) => r.data || []),
  getById: (id) => api.get(`/foods/${id}`).then((r) => r.data),
  inspect: (id, { grams = 100, date } = {}) =>
    api
      .get(`/foods/${id}/inspect`, {
        params: {
          grams: Number(grams) > 0 ? Number(grams) : 100,
          ...(date ? { date } : {}),
        },
      })
      .then((r) => r.data),
  getAlternatives: (id, limit = 4) =>
    api.get(`/foods/${id}/alternatives`, { params: { limit } }).then((r) => r.data || []),
  getFavorites: () => api.get('/foods/favorites').then((r) => r.data || []),
  addFavorite: (id) => api.post(`/foods/${id}/favorite`).then((r) => r.data),
  removeFavorite: (id) => api.delete(`/foods/${id}/favorite`).then((r) => r.data),
};

// 5. Analitik, Beslenme Skoru & Calorie Banking (/api/analytics)
export const analyticsApi = {
  getDailyScore: (date) =>
    api
      .get('/analytics/daily-score', { params: date ? { date } : {} })
      .then((r) => r.data),
  getWeekly: (weekDate) =>
    api
      .get('/analytics/weekly', { params: weekDate ? { weekDate } : {} })
      .then((r) => r.data),
  getCalorieBanking: (date) =>
    api
      .get('/analytics/calorie-banking', { params: date ? { date } : {} })
      .then((r) => r.data),
  toggleCalorieBanking: ({ enabled, date }) =>
    api
      .patch('/analytics/calorie-banking/toggle', {
        enabled: Boolean(enabled),
        ...(date ? { date } : {}),
      })
      .then((r) => r.data),
};

// 6. Profil & Kilo Geçmişi (/api/profile)
export const profileApi = {
  getProfile: () => api.get('/profile').then((r) => r.data),
  submitOnboarding: (payload) =>
    api.post('/profile/onboarding', payload).then((r) => r.data),
  updateProfile: (payload) =>
    api.put('/profile', payload).then((r) => r.data),
  getWeightHistory: () =>
    api.get('/profile/weight-history').then((r) => r.data || []),
  recordWeightLog: ({ weightKg, recordedDate, note }) =>
    api
      .post('/profile/weight-log', {
        weightKg: Number(weightKg),
        ...(recordedDate ? { recordedDate } : {}),
        ...(note && note.trim() ? { note: note.trim() } : {}),
      })
      .then((r) => r.data),
};

// 7. Admin Hazır Besin Havuzu & Yayın Yönetimi (/api/admin/foods)
export const adminFoodApi = {
  getFoods: ({ status = 'PUBLISHED', category, query, page = 0, size = 30 } = {}) => {
    const params = { status, page, size };
    if (category && category !== 'ALL') params.category = category;
    if (query && query.trim()) params.query = query.trim();
    return api.get('/admin/foods', { params }).then((r) => r.data);
  },
  getCatalog: ({ category, query, page = 0, size = 30 } = {}) => {
    const params = { page, size };
    if (category && category !== 'ALL') params.category = category;
    if (query && query.trim()) params.query = query.trim();
    return api.get('/admin/foods/catalog', { params }).then((r) => r.data);
  },
  getById: (id) => api.get(`/admin/foods/${id}`).then((r) => r.data),
  create: (payload) => api.post('/admin/foods', payload).then((r) => r.data),
  update: (id, payload) => api.put(`/admin/foods/${id}`, payload).then((r) => r.data),
  publish: (id, payload) =>
    api.patch(`/admin/foods/${id}/publish`, payload || {}).then((r) => r.data),
  unpublish: (id) => api.patch(`/admin/foods/${id}/unpublish`).then((r) => r.data),
  publishBatch: (foodIds) =>
    api.post('/admin/foods/publish-batch', { foodIds }).then((r) => r.data),
  remove: (id) => api.delete(`/admin/foods/${id}`).then((r) => r.data),
};

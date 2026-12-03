/**
 * OptiMeal — Editorial Performance Tasarım Sistemi Token'ları
 * Aydınlık (sıcak kemik/taş + derin obsidyen hero + derin çam yeşili) ve Karanlık tema tam destekli.
 */

export const lightColors = {
  mode: 'light',

  // Çekirdek Aydınlık Tema Token'ları (Apple Health / Cal AI ferahlığı)
  bg: '#F4F5F2',
  surface: '#FFFFFF',
  surfaceMuted: '#ECEEE9',
  border: '#E3E6E0',
  borderSubtle: '#EEF0EC',
  borderDark: '#CFD5CC',

  // Ana Özet Kartları (Aydınlıkta saf beyaz / ferah açık tonlar — siyah yama yok)
  heroBg: '#FFFFFF',
  heroSubtleBg: '#F6F8F5',
  heroBorder: '#E3E6E0',
  heroTrack: '#E8ECE8',
  heroText: '#111827',
  heroTextMuted: '#5B6470',
  heroAccent: '#135D47',
  ringAccent: '#16795B',
  pillActiveBg: '#135D47',
  pillActiveText: '#FFFFFF',

  // Ana Vurgu & CTA (Derin Çam Yeşili)
  primary: '#135D47',
  primaryOn: '#FFFFFF',
  primaryActive: '#0F4D3A',
  primaryDark: '#0D4433',
  primaryLight: '#D8EBE4',
  primaryBg: '#EBF4F0',

  // Tipografi Hiyerarşisi
  textPrimary: '#111827',
  textSecondary: '#525A65',
  textMuted: '#525A65',
  textSubtle: '#848D99',

  // Semantik Makro & Durum Renkleri (Yalnızca ince 4-5px bar ve 6px noktalarda)
  protein: '#E05A47',
  proteinBg: '#FCEEEB',
  carbs: '#3B82F6',
  carbsBg: '#EFF6FF',
  fat: '#D99B26',
  fatBg: '#FDF6E7',
  fiber: '#135D47',
  fiberBg: '#EBF4F0',
  water: '#0EA5E9',
  waterBg: '#EBF7FD',
  calories: '#111827',
  caloriesBg: '#ECEEE9',

  success: '#135D47',
  successBg: '#EBF4F0',
  warning: '#D99B26',
  warningLight: '#FDF6E7',
  danger: '#DC2626',
  dangerLight: '#FEECEC',
  dangerDark: '#991B1B',

  accent: '#135D47',
  accentLight: '#EBF4F0',
  secondary: '#111827',

  // Geriye dönük uyumlu alias'lar
  background: '#F4F5F2',
  card: '#FFFFFF',
  cardMuted: '#ECEEE9',
  cardElevated: '#FFFFFF',
  text: '#111827',
  textLight: '#848D99',
  webCanvas: '#E7E9E4',
  shadowColor: '#111827',
};

export const darkColors = {
  mode: 'dark',

  // Karanlık Tema Token'ları (Derin Antrasit / Gece Modu)
  bg: '#0A0C10',
  surface: '#13171F',
  surfaceMuted: '#1B202B',
  border: '#232936',
  borderSubtle: '#1B202B',
  borderDark: '#2F3747',

  // Özet Blokları (Karanlık Modda Derin Antrasit)
  heroBg: '#151A24',
  heroSubtleBg: '#191F2B',
  heroBorder: '#262E3D',
  heroTrack: '#242B38',
  heroText: '#F8FAFC',
  heroTextMuted: '#9CA3AF',
  heroAccent: '#2DD4A0',
  ringAccent: '#2DD4A0',
  pillActiveBg: '#2DD4A0',
  pillActiveText: '#062219',

  // Ana Vurgu & CTA
  primary: '#2DD4A0',
  primaryOn: '#062219',
  primaryActive: '#22C290',
  primaryDark: '#109E72',
  primaryLight: 'rgba(45, 212, 160, 0.22)',
  primaryBg: 'rgba(45, 212, 160, 0.12)',

  // Tipografi Hiyerarşisi
  textPrimary: '#F8FAFC',
  textSecondary: '#9CA3AF',
  textMuted: '#9CA3AF',
  textSubtle: '#6B7280',

  // Semantik Makro & Durum Renkleri
  protein: '#E05A47',
  proteinBg: 'rgba(224, 90, 71, 0.14)',
  carbs: '#3B82F6',
  carbsBg: 'rgba(59, 130, 246, 0.14)',
  fat: '#D99B26',
  fatBg: 'rgba(217, 155, 38, 0.14)',
  fiber: '#2DD4A0',
  fiberBg: 'rgba(45, 212, 160, 0.12)',
  water: '#0EA5E9',
  waterBg: 'rgba(14, 165, 233, 0.14)',
  calories: '#F8FAFC',
  caloriesBg: '#1B202B',

  success: '#2DD4A0',
  successBg: 'rgba(45, 212, 160, 0.12)',
  warning: '#D99B26',
  warningLight: 'rgba(217, 155, 38, 0.15)',
  danger: '#EF4444',
  dangerLight: 'rgba(239, 68, 68, 0.15)',
  dangerDark: '#FCA5A5',

  accent: '#2DD4A0',
  accentLight: 'rgba(45, 212, 160, 0.12)',
  secondary: '#F8FAFC',

  // Geriye dönük uyumlu alias'lar
  background: '#0A0C10',
  card: '#13171F',
  cardMuted: '#1B202B',
  cardElevated: '#1B202B',
  text: '#F8FAFC',
  textLight: '#6B7280',
  webCanvas: '#050608',
  shadowColor: '#000000',
};

export const spacing = {
  xs: 8,
  sm: 12,
  md: 16,
  lg: 20,
  xl: 28,
};

export const radii = {
  hero: 24,
  card: 18,
  control: 12,
  pill: 999,
};

export const cardElevation = {
  shadowColor: '#111827',
  shadowOffset: { width: 0, height: 2 },
  shadowOpacity: 0.04,
  shadowRadius: 8,
  elevation: 2,
};

export const getCardElevation = (themeColors) =>
  themeColors?.mode === 'dark' ? {} : cardElevation;

export const colors = lightColors;
export default lightColors;

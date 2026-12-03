import React, { useState, useEffect, useRef } from 'react';
import {
  View,
  Text,
  TextInput,
  Pressable,
  StyleSheet,
  ScrollView,
  ActivityIndicator,
  Switch,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { Feather } from '@expo/vector-icons';
import { profileApi } from '../api/services';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';
import { useToast } from '../context/ToastContext';
import { getCardElevation } from '../theme/colors';
import CircularProgressRing from '../components/CircularProgressRing';
import { calculateTargetTimeline } from '../utils/nutritionUtils';
import { ALLERGEN_OPTIONS, CHRONIC_OPTIONS, formatTurkishDate } from '../utils/foodMeta';

const STEP_META = [
  { id: 1, short: 'Ölçüler', title: 'Vücut Ölçüleri' },
  { id: 2, short: 'Hedef', title: 'Hedef ve Hız' },
  { id: 3, short: 'Sağlık', title: 'Alerji ve Sağlık' },
  { id: 4, short: 'Aktivite', title: 'Aktivite ve Kondisyon' },
  { id: 5, short: 'Özet', title: 'Telafi ve Onay' },
];

const CALCULATION_STEPS = [
  'Bazal metabolizma hızın (BMR) hesaplanıyor...',
  'Aktivite profiline göre günlük enerji ihtiyacın (TDEE) belirleniyor...',
  'Hedefine uygun makro (Protein / Karbonhidrat / Yağ) dağılımı oluşturuluyor...',
  'Günlük su hedefin ve tahmini hedef tarihin hazırlanıyor...',
];

/**
 * Onboarding & Profil Düzenleme Ekranı
 * - mode="create": 5 adım -> tam ekran koyu obsidyen 3 sn animasyon -> "Kişisel Planın Hazır!" özet ekranı.
 * - mode="edit": GET /api/profile ile tam pre-fill + serbest 1-5 adım geçişi + her adımdan "Değişiklikleri Kaydet".
 */
export default function OnboardingScreen({ route, navigation }) {
  const { user, profile, refreshProfile, completeOnboarding } = useAuth();
  const { colors } = useTheme();
  const { showToast } = useToast();

  const routeMode = route?.params?.mode;
  const isEditMode =
    routeMode === 'edit' || (routeMode !== 'create' && (Boolean(profile) || Boolean(user?.hasProfile)));

  const [step, setStep] = useState(1);
  const [phase, setPhase] = useState('form'); // 'form' | 'calculating' | 'ready'
  const [prefilling, setPrefilling] = useState(false);
  const [saving, setSaving] = useState(false);
  const [finishing, setFinishing] = useState(false);
  const [calculationResult, setCalculationResult] = useState(null);
  const [calcError, setCalcError] = useState(null);
  const [completedAnimCount, setCompletedAnimCount] = useState(0);
  const [ringProgress, setRingProgress] = useState(0);

  const animTimersRef = useRef([]);
  const ringIntervalRef = useRef(null);

  // Step 1
  const [gender, setGender] = useState(null);
  const [age, setAge] = useState('');
  const [height, setHeight] = useState('');
  const [currentWeight, setCurrentWeight] = useState('');

  // Step 2
  const [goal, setGoal] = useState(null);
  const [targetWeight, setTargetWeight] = useState('');
  const [pace, setPace] = useState(null);

  // Step 3
  const [allergies, setAllergies] = useState([]);
  const [chronicConditions, setChronicConditions] = useState([]);

  // Step 4
  const [activityFrequency, setActivityFrequency] = useState(null);
  const [activityIntensity, setActivityIntensity] = useState(null);
  const [conditionLevel, setConditionLevel] = useState(null);

  // Step 5
  const [calorieBankingEnabled, setCalorieBankingEnabled] = useState(false);

  const applyProfileToForm = (p) => {
    if (!p) return;
    if (p.gender) setGender(p.gender);
    if (p.age !== null && p.age !== undefined) setAge(String(p.age));
    if (p.height !== null && p.height !== undefined) setHeight(String(p.height));
    if (p.currentWeight !== null && p.currentWeight !== undefined) {
      setCurrentWeight(String(p.currentWeight));
    }
    if (p.goal) setGoal(p.goal);
    if (p.targetWeight !== null && p.targetWeight !== undefined) {
      setTargetWeight(String(p.targetWeight));
    }
    if (p.pace) setPace(p.pace);
    setAllergies(Array.isArray(p.allergies) ? p.allergies : []);
    setChronicConditions(Array.isArray(p.chronicConditions) ? p.chronicConditions : []);
    if (p.activityFrequency) setActivityFrequency(p.activityFrequency);
    if (p.activityIntensity) setActivityIntensity(p.activityIntensity);
    if (p.conditionLevel) setConditionLevel(p.conditionLevel);
    setCalorieBankingEnabled(Boolean(p.calorieBankingEnabled));
  };

  useEffect(() => {
    if (!isEditMode) return;
    let active = true;
    if (profile) applyProfileToForm(profile);

    const loadLiveProfile = async () => {
      setPrefilling(!profile);
      try {
        const fresh = await profileApi.getProfile();
        if (active && fresh) applyProfileToForm(fresh);
      } catch (err) {
        if (active && !profile) showToast('Profil bilgileri alınamadı', 'error');
      } finally {
        if (active) setPrefilling(false);
      }
    };

    loadLiveProfile();
    return () => {
      active = false;
    };
  }, [isEditMode]);

  const clearCalcTimers = () => {
    animTimersRef.current.forEach((t) => clearTimeout(t));
    animTimersRef.current = [];
    if (ringIntervalRef.current) {
      clearInterval(ringIntervalRef.current);
      ringIntervalRef.current = null;
    }
  };

  useEffect(() => {
    return () => clearCalcTimers();
  }, []);

  const toggleAllergy = (id) => {
    setAllergies((prev) => (prev.includes(id) ? prev.filter((a) => a !== id) : [...prev, id]));
  };

  const toggleChronic = (id) => {
    setChronicConditions((prev) =>
      prev.includes(id) ? prev.filter((c) => c !== id) : [...prev, id]
    );
  };

  const handleSelectGoal = (selectedGoal) => {
    setGoal(selectedGoal);
    if (selectedGoal === 'MAINTAIN_HEALTHY') {
      setPace(null);
      if (currentWeight) setTargetWeight(currentWeight);
    }
  };

  const isStepValid = (checkStep = step) => {
    if (checkStep === 1) {
      const parsedAge = parseInt(age, 10);
      const parsedHeight = parseFloat(height);
      const parsedWeight = parseFloat(currentWeight);
      return (
        gender !== null &&
        !isNaN(parsedAge) &&
        parsedAge >= 12 &&
        parsedAge <= 110 &&
        !isNaN(parsedHeight) &&
        parsedHeight >= 100 &&
        parsedHeight <= 250 &&
        !isNaN(parsedWeight) &&
        parsedWeight >= 30 &&
        parsedWeight <= 300
      );
    }
    if (checkStep === 2) {
      if (!goal) return false;
      if (goal === 'MAINTAIN_HEALTHY') return true;
      const parsedTarget = parseFloat(targetWeight);
      return !isNaN(parsedTarget) && parsedTarget >= 30 && parsedTarget <= 300 && pace !== null;
    }
    if (checkStep === 3) return true;
    if (checkStep === 4) {
      return (
        activityFrequency !== null &&
        activityIntensity !== null &&
        conditionLevel !== null
      );
    }
    if (checkStep === 5) {
      return isStepValid(1) && isStepValid(2) && isStepValid(4);
    }
    return true;
  };

  const getPaceOptionsForGoal = () => {
    if (goal === 'LOSE_WEIGHT') {
      return [
        { id: 'SLOW', label: 'Yavaş', sub: '-250 kcal' },
        { id: 'BALANCED', label: 'Dengeli', sub: '-500 kcal' },
        { id: 'AGGRESSIVE', label: 'Agresif', sub: '-750 kcal' },
      ];
    }
    if (goal === 'BUILD_MUSCLE_LOSE_FAT') {
      return [
        { id: 'SLOW', label: 'Yavaş', sub: '-150 kcal' },
        { id: 'BALANCED', label: 'Dengeli', sub: 'TDEE' },
        { id: 'AGGRESSIVE', label: 'Agresif', sub: '-300 kcal' },
      ];
    }
    if (goal === 'GAIN_WEIGHT') {
      return [
        { id: 'SLOW', label: 'Yavaş', sub: '+200 kcal' },
        { id: 'BALANCED', label: 'Dengeli', sub: '+350 kcal' },
        { id: 'AGGRESSIVE', label: 'Agresif', sub: '+500 kcal' },
      ];
    }
    return [];
  };

  const buildPayload = () => {
    const parsedCurrentWeight = parseFloat(currentWeight);
    const parsedTargetWeight =
      goal === 'MAINTAIN_HEALTHY'
        ? parsedCurrentWeight
        : parseFloat(targetWeight || currentWeight);

    return {
      gender,
      age: parseInt(age, 10),
      height: parseFloat(height),
      currentWeight: parsedCurrentWeight,
      targetWeight: parsedTargetWeight,
      goal,
      pace: goal === 'MAINTAIN_HEALTHY' ? 'BALANCED' : pace,
      activityFrequency,
      activityIntensity,
      conditionLevel,
      allergies,
      chronicConditions,
      calorieBankingEnabled,
    };
  };

  const handleSaveEdit = async () => {
    if (!isStepValid(1)) {
      setStep(1);
      showToast('Eksik bilgi', 'warning', 'Lütfen 1. adımdaki vücut ölçülerinizi kontrol edin.');
      return;
    }
    if (!isStepValid(2)) {
      setStep(2);
      showToast('Eksik bilgi', 'warning', 'Lütfen 2. adımdaki hedef ve hız bilgilerinizi kontrol edin.');
      return;
    }
    if (!isStepValid(4)) {
      setStep(4);
      showToast('Eksik bilgi', 'warning', 'Lütfen 4. adımdaki aktivite tercihlerinizi kontrol edin.');
      return;
    }

    setSaving(true);
    try {
      await profileApi.updateProfile(buildPayload());
      await refreshProfile();
      showToast('Profiliniz güncellendi', 'success', 'Günlük hedefleriniz yeniden hesaplandı.');
      if (navigation.canGoBack()) navigation.goBack();
      else navigation.navigate('MainTabs');
    } catch (err) {
      showToast(
        'Güncelleme hatası',
        'error',
        err.response?.data?.message || 'Profil güncellenirken bir sorun oluştu.'
      );
    } finally {
      setSaving(false);
    }
  };

  // mode="create": ~3 sn koyu obsidyen dairesel halka + 4 adımlı animasyon
  const startCreateOnboardingFlow = async () => {
    if (!isStepValid(5)) {
      showToast('Eksik alanlar var', 'warning', 'Lütfen tüm zorunlu adımları tamamlayın.');
      return;
    }

    clearCalcTimers();
    setCalcError(null);
    setCompletedAnimCount(0);
    setRingProgress(0.04);
    setPhase('calculating');

    const startTs = Date.now();
    const totalMs = 3400;
    ringIntervalRef.current = setInterval(() => {
      const elapsed = Date.now() - startTs;
      const pct = Math.min(1, elapsed / totalMs);
      setRingProgress(pct);
      if (pct >= 1 && ringIntervalRef.current) {
        clearInterval(ringIntervalRef.current);
        ringIntervalRef.current = null;
      }
    }, 50);

    [750, 1550, 2350, 3100].forEach((ms, idx) => {
      const t = setTimeout(() => setCompletedAnimCount(idx + 1), ms);
      animTimersRef.current.push(t);
    });

    const minAnimPromise = new Promise((resolve) => {
      const t = setTimeout(resolve, 3500);
      animTimersRef.current.push(t);
    });

    try {
      const [apiRes] = await Promise.all([
        profileApi.submitOnboarding(buildPayload()),
        minAnimPromise,
      ]);
      clearCalcTimers();
      setRingProgress(1);
      setCalculationResult(apiRes);
      setPhase('ready');
    } catch (err) {
      clearCalcTimers();
      setCalcError(
        err.response?.data?.message ||
          'Plan hesaplanırken sunucuya ulaşılamadı. Bağlantınızı kontrol edip tekrar deneyin.'
      );
    }
  };

  const handleStartApp = async () => {
    if (finishing) return;
    setFinishing(true);
    try {
      let resolvedProfile = null;
      try {
        resolvedProfile = await refreshProfile();
      } catch (refreshErr) {
        if (calculationResult) {
          resolvedProfile = calculationResult;
        } else {
          throw refreshErr;
        }
      }
      await completeOnboarding(resolvedProfile || calculationResult);
      showToast('Hoş geldiniz', 'success', 'Kişisel beslenme planınız hazır.');
    } catch (err) {
      showToast('Ana sayfaya geçilemedi', 'error');
    } finally {
      setFinishing(false);
    }
  };

  const handleNext = () => {
    if (!isStepValid(step)) return;
    if (step < 5) setStep(step + 1);
    else if (isEditMode) handleSaveEdit();
    else startCreateOnboardingFlow();
  };

  const handlePrev = () => {
    if (step > 1) setStep(step - 1);
  };

  const goalLabelMap = {
    LOSE_WEIGHT: 'Kilo Ver & Yağ Yak',
    BUILD_MUSCLE_LOSE_FAT: 'Kas Yap & Yağ Yak',
    MAINTAIN_HEALTHY: 'Formunu Koru',
    GAIN_WEIGHT: 'Kilo / Hacim Al',
  };

  const paceLabelMap = {
    SLOW: 'Yavaş',
    BALANCED: 'Dengeli',
    AGGRESSIVE: 'Agresif',
  };

  const freqLabelMap = {
    NEVER: 'Hiç (Masa başı)',
    DAYS_1_2: 'Haftada 1-2 Gün',
    DAYS_3_5: 'Haftada 3-5 Gün',
    DAYS_6_7: 'Haftada 6-7 Gün',
  };

  // --- TEMA UYUMLU 3.5s HESAPLAMA ANİMASYONU ---
  if (phase === 'calculating') {
    const pctNum = Math.round(ringProgress * 100);
    return (
      <SafeAreaView style={[styles.safeArea, { backgroundColor: colors.bg }]}>
        <View style={styles.calcCenter}>
          <View
            style={[
              styles.calcCard,
              { backgroundColor: colors.surface, borderColor: colors.border },
              getCardElevation(colors),
            ]}
          >
            {calcError ? (
              <View style={styles.calcInner}>
                <Feather name="alert-circle" size={38} color={colors.danger} />
                <Text style={[styles.calcTitle, { color: colors.textPrimary, marginTop: 14 }]}>
                  Hesaplama Tamamlanamadı
                </Text>
                <Text style={[styles.calcSub, { color: colors.textSecondary }]}>{calcError}</Text>
                <View style={styles.calcErrBtns}>
                  <Pressable
                    style={[
                      styles.calcSecBtn,
                      { backgroundColor: colors.bg, borderColor: colors.border },
                    ]}
                    onPress={() => {
                      setCalcError(null);
                      setPhase('form');
                    }}
                  >
                    <Text style={[styles.calcSecText, { color: colors.textPrimary }]}>
                      Düzenle
                    </Text>
                  </Pressable>
                  <Pressable
                    style={[styles.calcCtaBtn, { backgroundColor: colors.primary, flex: 1 }]}
                    onPress={startCreateOnboardingFlow}
                  >
                    <Text style={[styles.calcCtaText, { color: colors.primaryOn }]}>
                      Tekrar Dene
                    </Text>
                  </Pressable>
                </View>
              </View>
            ) : (
              <View style={styles.calcInner}>
                <CircularProgressRing
                  size={132}
                  strokeWidth={9}
                  progress={ringProgress}
                  activeColor={colors.ringAccent}
                  trackColor={colors.heroTrack}
                  innerBgColor={colors.surface}
                >
                  <Text style={[styles.ringPctNum, { color: colors.textPrimary }]}>%{pctNum}</Text>
                  <Text style={[styles.ringPctLbl, { color: colors.textSecondary }]}>analiz</Text>
                </CircularProgressRing>

                <Text style={[styles.calcTitle, { color: colors.textPrimary, marginTop: 22 }]}>
                  Kişisel Planın Hazırlanıyor
                </Text>
                <Text style={[styles.calcSub, { color: colors.textSecondary }]}>
                  Metabolizma ve makro hedeflerin hesaplanıyor
                </Text>

                <View style={[styles.calcList, { borderTopColor: colors.borderSubtle }]}>
                  {CALCULATION_STEPS.map((label, idx) => {
                    const isDone = completedAnimCount > idx;
                    const isCurrent = completedAnimCount === idx;
                    return (
                      <View
                        key={label}
                        style={[
                          styles.calcStepLine,
                          idx > 0 && { borderTopWidth: 1, borderTopColor: colors.borderSubtle },
                        ]}
                      >
                        {isDone ? (
                          <Feather name="check-circle" size={16} color={colors.primary} />
                        ) : isCurrent ? (
                          <ActivityIndicator size="small" color={colors.primary} />
                        ) : (
                          <Feather name="circle" size={15} color={colors.borderDark} />
                        )}
                        <Text
                          style={[
                            styles.calcStepText,
                            { color: isDone ? colors.textPrimary : colors.textSecondary },
                          ]}
                        >
                          {label}
                        </Text>
                      </View>
                    );
                  })}
                </View>
              </View>
            )}
          </View>
        </View>
      </SafeAreaView>
    );
  }

  // --- TEMA UYUMLU "KİŞİSEL PLANIN HAZIR" ÖZET EKRANI ---
  if (phase === 'ready' && calculationResult) {
    const timelineResult = calculateTargetTimeline(calculationResult);
    const formattedDate = calculationResult.estimatedTargetDate
      ? formatTurkishDate(calculationResult.estimatedTargetDate, {
          day: 'numeric',
          month: 'long',
          year: 'numeric',
        })
      : timelineResult.formattedDate;
    const daysToTargetVal =
      calculationResult.daysToTarget !== null && calculationResult.daysToTarget !== undefined
        ? calculationResult.daysToTarget
        : timelineResult.daysRemaining;

    return (
      <SafeAreaView style={[styles.safeArea, { backgroundColor: colors.bg }]}>
        <ScrollView contentContainerStyle={styles.readyScroll} showsVerticalScrollIndicator={false}>
          <Text style={[styles.readyEyebrow, { color: colors.primary }]}>
            KİŞİSEL PLANIN HAZIR
          </Text>
          <Text style={[styles.readyHeadline, { color: colors.textPrimary }]}>
            Günlük Kalori ve Makro Hedeflerin
          </Text>

          {/* Temiz Özet Kartı */}
          <View
            style={[
              styles.readyCard,
              { backgroundColor: colors.surface, borderColor: colors.border },
              getCardElevation(colors),
            ]}
          >
            {/* Büyük Günlük Kalori Hedefi */}
            <View style={styles.readyHeroNumWrap}>
              <Text style={[styles.readyBigKcal, { color: colors.primary }]}>
                {calculationResult.targetKcal}
              </Text>
              <Text style={[styles.readyBigUnit, { color: colors.textSecondary }]}>
                kcal / gün
              </Text>
            </View>

            {/* 3 Makro Sütunu */}
            <View
              style={[
                styles.readyMacroRow,
                { borderTopColor: colors.borderSubtle, borderBottomColor: colors.borderSubtle },
              ]}
            >
              {[
                { label: 'Protein', val: `${Math.round(calculationResult.targetProteinGrams || 0)}g`, color: colors.protein },
                { label: 'Karb', val: `${Math.round(calculationResult.targetCarbsGrams || 0)}g`, color: colors.carbs },
                { label: 'Yağ', val: `${Math.round(calculationResult.targetFatGrams || 0)}g`, color: colors.fat },
              ].map((m, i) => (
                <React.Fragment key={m.label}>
                  {i > 0 && <View style={[styles.readyMacroDiv, { backgroundColor: colors.borderSubtle }]} />}
                  <View style={styles.readyMacroCol}>
                    <View style={styles.readyMacroTop}>
                      <View style={[styles.dot6, { backgroundColor: m.color }]} />
                      <Text style={[styles.readyMacroLbl, { color: colors.textSecondary }]}>
                        {m.label}
                      </Text>
                    </View>
                    <Text style={[styles.readyMacroVal, { color: colors.textPrimary }]}>{m.val}</Text>
                  </View>
                </React.Fragment>
              ))}
            </View>

            {/* Hairline Özet Satırları */}
            <View style={styles.readyMetaList}>
              {[
                { label: 'Bazal Metabolizma (BMR)', val: `${Math.round(calculationResult.bmr || 0)} kcal` },
                { label: 'Günlük Enerji (TDEE)', val: `${Math.round(calculationResult.tdee || 0)} kcal` },
                { label: 'Günlük Lif Hedefi', val: `${Math.round(calculationResult.targetFiberGrams || 28)} g` },
                {
                  label: 'Günlük Su Hedefi',
                  val: `${calculationResult.dailyWaterTargetMl || 2500} ml`,
                },
                {
                  label: 'Tahmini Hedef Tarihi',
                  val:
                    daysToTargetVal > 0 && formattedDate
                      ? `${formattedDate} (${daysToTargetVal} gün)`
                      : formattedDate || 'Form Koruma',
                },
              ].map((row, idx) => (
                <View
                  key={row.label}
                  style={[
                    styles.readyMetaRow,
                    idx > 0 && { borderTopWidth: 1, borderTopColor: colors.borderSubtle },
                  ]}
                >
                  <Text style={[styles.readyMetaLbl, { color: colors.textSecondary }]}>
                    {row.label}
                  </Text>
                  <Text style={[styles.readyMetaVal, { color: colors.textPrimary }]}>{row.val}</Text>
                </View>
              ))}
            </View>
          </View>

          <Pressable
            style={({ pressed }) => [
              styles.readyStartBtn,
              { backgroundColor: colors.primary, opacity: pressed || finishing ? 0.85 : 1 },
            ]}
            onPress={handleStartApp}
            disabled={finishing}
          >
            {finishing ? (
              <ActivityIndicator color={colors.primaryOn} />
            ) : (
              <>
                <Text style={[styles.calcCtaText, { color: colors.primaryOn }]}>
                  Uygulamaya Başla
                </Text>
                <Feather name="arrow-right" size={17} color={colors.primaryOn} />
              </>
            )}
          </Pressable>
        </ScrollView>
      </SafeAreaView>
    );
  }

  // --- 5 ADIMLI FORM (CREATE & EDIT) ---
  const stepValid = isStepValid(step);
  const paceOptions = getPaceOptionsForGoal();
  const currentMeta = STEP_META.find((s) => s.id === step) || STEP_META[0];

  return (
    <SafeAreaView style={[styles.safeArea, { backgroundColor: colors.bg }]}>
      {/* Üst Başlık ve İnce İlerleme / Serbest Adım Çubuğu */}
      <View
        style={[
          styles.topHeader,
          { backgroundColor: colors.bg, borderBottomColor: colors.border },
        ]}
      >
        <View style={styles.topRow}>
          {isEditMode ? (
            <Pressable
              style={styles.topBackLink}
              onPress={() => navigation.goBack()}
              hitSlop={8}
            >
              <Feather name="arrow-left" size={17} color={colors.textPrimary} />
              <Text style={[styles.topBackText, { color: colors.textPrimary }]}>Profil</Text>
            </Pressable>
          ) : (
            <Text style={[styles.stepCounter, { color: colors.primary }]}>Adım {step} / 5</Text>
          )}

          <Text style={[styles.stepMetaTitle, { color: colors.textSecondary }]}>
            {currentMeta.title}
          </Text>

          {isEditMode ? (
            <Pressable
              style={({ pressed }) => [
                styles.topSaveBtn,
                { backgroundColor: colors.primary, opacity: pressed || saving ? 0.78 : 1 },
              ]}
              onPress={handleSaveEdit}
              disabled={saving}
            >
              {saving ? (
                <ActivityIndicator size="small" color={colors.primaryOn} />
              ) : (
                <Text style={[styles.topSaveText, { color: colors.primaryOn }]}>Kaydet</Text>
              )}
            </Pressable>
          ) : (
            <View style={{ width: 52 }} />
          )}
        </View>

        {isEditMode ? (
          <View style={[styles.editStepperTrack, { backgroundColor: colors.surfaceMuted }]}>
            {STEP_META.map((s) => {
              const active = step === s.id;
              return (
                <Pressable
                  key={s.id}
                  style={[
                    styles.editStepPill,
                    active && { backgroundColor: colors.surface },
                  ]}
                  onPress={() => setStep(s.id)}
                >
                  <Text
                    style={[
                      styles.editStepText,
                      { color: active ? colors.textPrimary : colors.textSecondary },
                      active && { fontWeight: '700' },
                    ]}
                    numberOfLines={1}
                  >
                    {s.id}. {s.short}
                  </Text>
                </Pressable>
              );
            })}
          </View>
        ) : (
          <View style={[styles.thinTrack, { backgroundColor: colors.surfaceMuted }]}>
            <View
              style={[
                styles.thinFill,
                { width: `${(step / 5) * 100}%`, backgroundColor: colors.primary },
              ]}
            />
          </View>
        )}
      </View>

      {prefilling ? (
        <View style={styles.loadingWrap}>
          <ActivityIndicator size="large" color={colors.primary} />
          <Text style={[styles.loadingLbl, { color: colors.textSecondary }]}>
            Profil yükleniyor...
          </Text>
        </View>
      ) : (
        <ScrollView
          contentContainerStyle={styles.scrollBody}
          keyboardShouldPersistTaps="handled"
          showsVerticalScrollIndicator={false}
        >
          {/* STEP 1: Vücut Ölçüleri */}
          {step === 1 && (
            <View
              style={[
                styles.formSurface,
                { backgroundColor: colors.surface, borderColor: colors.border },
              ]}
            >
              <Text style={[styles.cardHeading, { color: colors.textPrimary }]}>
                Vücut Ölçülerin
              </Text>
              <Text style={[styles.cardSub, { color: colors.textSecondary }]}>
                Günlük kalori ve makro hedeflerin için temel ölçülerini gir.
              </Text>

              <Text style={[styles.fieldLbl, { color: colors.textSecondary }]}>
                Biyolojik Cinsiyet
              </Text>
              <View style={styles.twoCol}>
                {[
                  { id: 'MALE', label: 'Erkek' },
                  { id: 'FEMALE', label: 'Kadın' },
                ].map((opt) => {
                  const sel = gender === opt.id;
                  return (
                    <Pressable
                      key={opt.id}
                      style={[
                        styles.choiceCard,
                        {
                          backgroundColor: colors.surface,
                          borderColor: sel ? colors.primary : colors.border,
                          borderWidth: sel ? 1.5 : 1,
                        },
                      ]}
                      onPress={() => setGender(opt.id)}
                    >
                      <Text
                        style={[
                          styles.choiceTitle,
                          { color: sel ? colors.primary : colors.textPrimary },
                        ]}
                      >
                        {opt.label}
                      </Text>
                      {sel && <Feather name="check" size={16} color={colors.primary} />}
                    </Pressable>
                  );
                })}
              </View>

              <View style={styles.threeInputs}>
                {[
                  { label: 'Yaş', unit: 'yıl', val: age, set: setAge, ph: '25' },
                  { label: 'Boy', unit: 'cm', val: height, set: setHeight, ph: '175' },
                  { label: 'Kilo', unit: 'kg', val: currentWeight, set: setCurrentWeight, ph: '75' },
                ].map((inp) => (
                  <View key={inp.label} style={{ flex: 1, minWidth: 0 }}>
                    <Text style={[styles.fieldLbl, { color: colors.textSecondary }]}>
                      {inp.label}
                    </Text>
                    <View
                      style={[
                        styles.numInputBox,
                        { backgroundColor: colors.bg, borderColor: colors.border },
                      ]}
                    >
                      <TextInput
                        style={[styles.numInput, { color: colors.textPrimary }]}
                        keyboardType="numeric"
                        placeholder={inp.ph}
                        placeholderTextColor={colors.textSubtle}
                        value={inp.val}
                        onChangeText={inp.set}
                      />
                      <Text style={[styles.numUnit, { color: colors.textSubtle }]}>{inp.unit}</Text>
                    </View>
                  </View>
                ))}
              </View>
            </View>
          )}

          {/* STEP 2: Hedef ve Hız */}
          {step === 2 && (
            <View
              style={[
                styles.formSurface,
                { backgroundColor: colors.surface, borderColor: colors.border },
              ]}
            >
              <Text style={[styles.cardHeading, { color: colors.textPrimary }]}>
                Hedef ve İlerleme Hızı
              </Text>
              <Text style={[styles.cardSub, { color: colors.textSecondary }]}>
                Beslenme amacına göre günlük enerji dengen optimize edilir.
              </Text>

              <View style={{ gap: 8 }}>
                {[
                  { id: 'LOSE_WEIGHT', title: 'Kilo Ver & Yağ Yak', sub: 'Kontrollü kalori açığı ve yüksek protein' },
                  { id: 'BUILD_MUSCLE_LOSE_FAT', title: 'Kas Yap & Yağ Yak', sub: 'Vücut kompozisyonu ve yüksek protein' },
                  { id: 'MAINTAIN_HEALTHY', title: 'Formunu Koru', sub: 'Mevcut kilo ve enerji dengesi' },
                  { id: 'GAIN_WEIGHT', title: 'Kilo / Hacim Al', sub: 'Kontrollü kalori fazlası ile kas artışı' },
                ].map((item) => {
                  const sel = goal === item.id;
                  return (
                    <Pressable
                      key={item.id}
                      style={[
                        styles.optionRowCard,
                        {
                          backgroundColor: colors.surface,
                          borderColor: sel ? colors.primary : colors.border,
                          borderWidth: sel ? 1.5 : 1,
                        },
                      ]}
                      onPress={() => handleSelectGoal(item.id)}
                    >
                      <View style={{ flex: 1 }}>
                        <Text
                          style={[
                            styles.optTitle,
                            { color: sel ? colors.primary : colors.textPrimary },
                          ]}
                        >
                          {item.title}
                        </Text>
                        <Text style={[styles.optSub, { color: colors.textSecondary }]}>
                          {item.sub}
                        </Text>
                      </View>
                      {sel && <Feather name="check" size={17} color={colors.primary} />}
                    </Pressable>
                  );
                })}
              </View>

              {goal && goal !== 'MAINTAIN_HEALTHY' && (
                <>
                  <Text style={[styles.fieldLbl, { color: colors.textSecondary, marginTop: 16 }]}>
                    Hedef Kilo
                  </Text>
                  <View
                    style={[
                      styles.numInputBox,
                      { backgroundColor: colors.bg, borderColor: colors.border },
                    ]}
                  >
                    <TextInput
                      style={[styles.numInput, { color: colors.textPrimary }]}
                      keyboardType="numeric"
                      placeholder="Örn: 70"
                      placeholderTextColor={colors.textSubtle}
                      value={targetWeight}
                      onChangeText={setTargetWeight}
                    />
                    <Text style={[styles.numUnit, { color: colors.textSubtle }]}>kg</Text>
                  </View>

                  <Text style={[styles.fieldLbl, { color: colors.textSecondary, marginTop: 16 }]}>
                    Hedefe Ulaşma Hızı
                  </Text>
                  <View style={styles.threeInputs}>
                    {paceOptions.map((p) => {
                      const sel = pace === p.id;
                      return (
                        <Pressable
                          key={p.id}
                          style={[
                            styles.paceCard,
                            {
                              backgroundColor: colors.surface,
                              borderColor: sel ? colors.primary : colors.border,
                              borderWidth: sel ? 1.5 : 1,
                            },
                          ]}
                          onPress={() => setPace(p.id)}
                        >
                          <Text
                            style={[
                              styles.paceLbl,
                              { color: sel ? colors.primary : colors.textPrimary },
                            ]}
                          >
                            {p.label}
                          </Text>
                          <Text style={[styles.paceSub, { color: colors.textSubtle }]}>{p.sub}</Text>
                        </Pressable>
                      );
                    })}
                  </View>
                </>
              )}
            </View>
          )}

          {/* STEP 3: Alerjiler & Kronik Durumlar */}
          {step === 3 && (
            <View
              style={[
                styles.formSurface,
                { backgroundColor: colors.surface, borderColor: colors.border },
              ]}
            >
              <Text style={[styles.cardHeading, { color: colors.textPrimary }]}>
                Alerji ve Sağlık Durumu
              </Text>
              <Text style={[styles.cardSub, { color: colors.textSecondary }]}>
                Seçtiğin alerjenler öneri motorundan dışlanır ve incelemede uyarıyla gösterilir.
              </Text>

              <Text style={[styles.fieldLbl, { color: colors.textSecondary }]}>
                Besin Alerjileri (İsteğe Bağlı)
              </Text>
              <View style={styles.wrapChips}>
                {ALLERGEN_OPTIONS.map((item) => {
                  const sel = allergies.includes(item.id);
                  return (
                    <Pressable
                      key={item.id}
                      style={[
                        styles.chipBtn,
                        {
                          backgroundColor: sel ? colors.dangerLight : colors.surface,
                          borderColor: sel ? colors.danger : colors.border,
                          borderWidth: sel ? 1.5 : 1,
                        },
                      ]}
                      onPress={() => toggleAllergy(item.id)}
                    >
                      <Text
                        style={[
                          styles.chipText,
                          { color: sel ? colors.danger : colors.textPrimary },
                        ]}
                      >
                        {item.label}
                      </Text>
                    </Pressable>
                  );
                })}
              </View>

              <Text style={[styles.fieldLbl, { color: colors.textSecondary, marginTop: 18 }]}>
                Kronik Durumlar (İsteğe Bağlı)
              </Text>
              <View style={[styles.hairlineList, { borderColor: colors.border }]}>
                {CHRONIC_OPTIONS.map((item, idx) => {
                  const sel = chronicConditions.includes(item.id);
                  return (
                    <Pressable
                      key={item.id}
                      style={[
                        styles.chronicRow,
                        idx > 0 && { borderTopWidth: 1, borderTopColor: colors.borderSubtle },
                      ]}
                      onPress={() => toggleChronic(item.id)}
                    >
                      <Text
                        style={[
                          styles.chronicLbl,
                          { color: sel ? colors.primary : colors.textPrimary },
                        ]}
                      >
                        {item.label}
                      </Text>
                      <View
                        style={[
                          styles.checkBox,
                          {
                            backgroundColor: sel ? colors.primary : 'transparent',
                            borderColor: sel ? colors.primary : colors.borderDark,
                          },
                        ]}
                      >
                        {sel && <Feather name="check" size={12} color={colors.primaryOn} />}
                      </View>
                    </Pressable>
                  );
                })}
              </View>
            </View>
          )}

          {/* STEP 4: Aktivite ve Kondisyon */}
          {step === 4 && (
            <View
              style={[
                styles.formSurface,
                { backgroundColor: colors.surface, borderColor: colors.border },
              ]}
            >
              <Text style={[styles.cardHeading, { color: colors.textPrimary }]}>
                Aktivite ve Kondisyon
              </Text>
              <Text style={[styles.cardSub, { color: colors.textSecondary }]}>
                Günlük toplam enerji harcaman (TDEE) bu seçimlere göre belirlenir.
              </Text>

              <Text style={[styles.fieldLbl, { color: colors.textSecondary }]}>
                Haftalık Egzersiz Sıklığı
              </Text>
              <View style={styles.gridTwo}>
                {[
                  { id: 'NEVER', label: 'Hiç', sub: 'Masa başı' },
                  { id: 'DAYS_1_2', label: '1 - 2 Gün', sub: 'Hafif' },
                  { id: 'DAYS_3_5', label: '3 - 5 Gün', sub: 'Düzenli' },
                  { id: 'DAYS_6_7', label: '6 - 7 Gün', sub: 'Yoğun' },
                ].map((item) => {
                  const sel = activityFrequency === item.id;
                  return (
                    <Pressable
                      key={item.id}
                      style={[
                        styles.gridCard,
                        {
                          backgroundColor: colors.surface,
                          borderColor: sel ? colors.primary : colors.border,
                          borderWidth: sel ? 1.5 : 1,
                        },
                      ]}
                      onPress={() => setActivityFrequency(item.id)}
                    >
                      <Text
                        style={[
                          styles.optTitle,
                          { color: sel ? colors.primary : colors.textPrimary },
                        ]}
                      >
                        {item.label}
                      </Text>
                      <Text style={[styles.optSub, { color: colors.textSubtle }]}>{item.sub}</Text>
                    </Pressable>
                  );
                })}
              </View>

              <Text style={[styles.fieldLbl, { color: colors.textSecondary, marginTop: 16 }]}>
                Egzersiz Yoğunluğu
              </Text>
              <View style={{ gap: 8 }}>
                {[
                  { id: 'LIGHT_WALK', label: 'Yürüyüş / Hafif Tempo', desc: 'Düşük nabız, günlük yürüyüş' },
                  { id: 'MODERATE_RUN', label: 'Koşu / Kardiyo', desc: 'Orta tempo kardiyovasküler antrenman' },
                  { id: 'ADVANCED_WEIGHT', label: 'Ağırlık / Direnç', desc: 'Kas gelişimi odaklı fitness' },
                  { id: 'EXPERT_HYBRID', label: 'Ağırlık + Kardiyo', desc: 'Yüksek yoğunluklu hibrit antrenman' },
                ].map((item) => {
                  const sel = activityIntensity === item.id;
                  return (
                    <Pressable
                      key={item.id}
                      style={[
                        styles.optionRowCard,
                        {
                          backgroundColor: colors.surface,
                          borderColor: sel ? colors.primary : colors.border,
                          borderWidth: sel ? 1.5 : 1,
                        },
                      ]}
                      onPress={() => setActivityIntensity(item.id)}
                    >
                      <View style={{ flex: 1 }}>
                        <Text
                          style={[
                            styles.optTitle,
                            { color: sel ? colors.primary : colors.textPrimary },
                          ]}
                        >
                          {item.label}
                        </Text>
                        <Text style={[styles.optSub, { color: colors.textSecondary }]}>
                          {item.desc}
                        </Text>
                      </View>
                      {sel && <Feather name="check" size={16} color={colors.primary} />}
                    </Pressable>
                  );
                })}
              </View>

              <Text style={[styles.fieldLbl, { color: colors.textSecondary, marginTop: 16 }]}>
                Kondisyon Seviyesi
              </Text>
              <View style={styles.threeInputs}>
                {[
                  { id: 'BEGINNER', label: 'Başlangıç' },
                  { id: 'INTERMEDIATE', label: 'Orta' },
                  { id: 'ADVANCED', label: 'İleri' },
                  { id: 'EXPERT', label: 'Uzman' },
                ].map((c) => {
                  const sel = conditionLevel === c.id;
                  return (
                    <Pressable
                      key={c.id}
                      style={[
                        styles.paceCard,
                        {
                          backgroundColor: colors.surface,
                          borderColor: sel ? colors.primary : colors.border,
                          borderWidth: sel ? 1.5 : 1,
                        },
                      ]}
                      onPress={() => setConditionLevel(c.id)}
                    >
                      <Text
                        style={[
                          styles.paceLbl,
                          { color: sel ? colors.primary : colors.textPrimary, fontSize: 11 },
                        ]}
                        numberOfLines={1}
                      >
                        {c.label}
                      </Text>
                    </Pressable>
                  );
                })}
              </View>
            </View>
          )}

          {/* STEP 5: Telafi Tercihi ve Özet Onay */}
          {step === 5 && (
            <View
              style={[
                styles.formSurface,
                { backgroundColor: colors.surface, borderColor: colors.border },
              ]}
            >
              <Text style={[styles.cardHeading, { color: colors.textPrimary }]}>
                Telafi Tercihi ve Özet
              </Text>
              <Text style={[styles.cardSub, { color: colors.textSecondary }]}>
                {isEditMode
                  ? 'Bilgilerini kontrol edip değişiklikleri kaydedebilirsin.'
                  : 'Son kez kontrol et; onayladığında kişisel planın hazırlanacak.'}
              </Text>

              <View
                style={[
                  styles.bankingRow,
                  { borderTopColor: colors.borderSubtle, borderBottomColor: colors.borderSubtle },
                ]}
              >
                <View style={{ flex: 1, marginRight: 12 }}>
                  <Text style={[styles.optTitle, { color: colors.textPrimary }]}>
                    Haftalık Kalori Telafisi (Calorie Banking)
                  </Text>
                  <Text style={[styles.optSub, { color: colors.textSecondary }]}>
                    Haftalık sapmaları güvenli taban korunarak kalan günlere dengeler.
                  </Text>
                </View>
                <Switch
                  value={calorieBankingEnabled}
                  onValueChange={setCalorieBankingEnabled}
                  trackColor={{ false: colors.borderDark, true: colors.primary }}
                  thumbColor="#FFFFFF"
                />
              </View>

              <View style={{ marginTop: 6 }}>
                {[
                  {
                    label: 'Cinsiyet / Yaş',
                    val: `${gender === 'MALE' ? 'Erkek' : gender === 'FEMALE' ? 'Kadın' : '—'} • ${age || '—'} yaş`,
                  },
                  { label: 'Boy / Kilo', val: `${height || '—'} cm • ${currentWeight || '—'} kg` },
                  {
                    label: 'Hedef & Hız',
                    val: `${goalLabelMap[goal] || '—'}${
                      goal && goal !== 'MAINTAIN_HEALTHY'
                        ? ` (${paceLabelMap[pace] || '—'} • ${targetWeight || '—'} kg)`
                        : ''
                    }`,
                  },
                  { label: 'Aktivite', val: freqLabelMap[activityFrequency] || '—' },
                  {
                    label: 'Alerji / Sağlık',
                    val:
                      allergies.length + chronicConditions.length > 0
                        ? `${allergies.length} alerji • ${chronicConditions.length} sağlık kaydı`
                        : 'Belirtilmedi',
                  },
                ].map((row, idx) => (
                  <View
                    key={row.label}
                    style={[
                      styles.summaryRow,
                      idx > 0 && { borderTopWidth: 1, borderTopColor: colors.borderSubtle },
                    ]}
                  >
                    <Text style={[styles.summaryLbl, { color: colors.textSecondary }]}>
                      {row.label}
                    </Text>
                    <Text style={[styles.summaryVal, { color: colors.textPrimary }]}>
                      {row.val}
                    </Text>
                  </View>
                ))}
              </View>
            </View>
          )}

          {/* Alt Navigasyon Butonları */}
          <View style={styles.footerRow}>
            {step > 1 ? (
              <Pressable
                style={({ pressed }) => [
                  styles.backBtn,
                  {
                    backgroundColor: colors.surface,
                    borderColor: colors.border,
                    opacity: pressed ? 0.75 : 1,
                  },
                ]}
                onPress={handlePrev}
              >
                <Feather name="chevron-left" size={16} color={colors.textPrimary} />
                <Text style={[styles.backBtnText, { color: colors.textPrimary }]}>Geri</Text>
              </Pressable>
            ) : (
              <View />
            )}

            <Pressable
              style={({ pressed }) => [
                styles.nextBtn,
                {
                  backgroundColor: stepValid ? colors.primary : colors.surfaceMuted,
                  opacity: stepValid ? (pressed || saving ? 0.85 : 1) : 0.6,
                },
              ]}
              onPress={handleNext}
              disabled={!stepValid || saving}
            >
              {saving ? (
                <ActivityIndicator color={colors.primaryOn} />
              ) : (
                <>
                  <Text
                    style={[
                      styles.nextBtnText,
                      { color: stepValid ? colors.primaryOn : colors.textSubtle },
                    ]}
                  >
                    {step === 5
                      ? isEditMode
                        ? 'Değişiklikleri Kaydet'
                        : 'Planımı Hesapla'
                      : 'Devam Et'}
                  </Text>
                  <Feather
                    name={step === 5 ? 'check' : 'chevron-right'}
                    size={16}
                    color={stepValid ? colors.primaryOn : colors.textSubtle}
                  />
                </>
              )}
            </Pressable>
          </View>

          {isEditMode && step < 5 && (
            <Pressable
              style={({ pressed }) => [
                styles.directSaveBtn,
                {
                  backgroundColor: colors.surface,
                  borderColor: colors.primary,
                  opacity: pressed || saving ? 0.78 : 1,
                },
              ]}
              onPress={handleSaveEdit}
              disabled={saving}
            >
              <Text style={[styles.directSaveText, { color: colors.primary }]}>
                Değişiklikleri Kaydet
              </Text>
            </Pressable>
          )}
        </ScrollView>
      )}
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  safeArea: { flex: 1 },
  // Header & Stepper
  topHeader: {
    paddingHorizontal: 16,
    paddingTop: 10,
    paddingBottom: 12,
    borderBottomWidth: 1,
  },
  topRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginBottom: 10,
    gap: 8,
  },
  topBackLink: { flexDirection: 'row', alignItems: 'center', gap: 5 },
  topBackText: { fontSize: 13, fontWeight: '600' },
  stepCounter: { fontSize: 12, fontWeight: '700', fontVariant: ['tabular-nums'] },
  stepMetaTitle: { fontSize: 13, fontWeight: '600' },
  topSaveBtn: { paddingHorizontal: 12, paddingVertical: 6, borderRadius: 9 },
  topSaveText: { fontSize: 12, fontWeight: '700' },
  thinTrack: { height: 3, borderRadius: 2, overflow: 'hidden' },
  thinFill: { height: '100%', borderRadius: 2 },
  editStepperTrack: {
    flexDirection: 'row',
    padding: 3,
    borderRadius: 11,
    gap: 3,
  },
  editStepPill: {
    flex: 1,
    paddingVertical: 7,
    paddingHorizontal: 2,
    borderRadius: 8,
    alignItems: 'center',
  },
  editStepText: { fontSize: 10, fontWeight: '600', fontVariant: ['tabular-nums'] },
  loadingWrap: { flex: 1, justifyContent: 'center', alignItems: 'center', gap: 10 },
  loadingLbl: { fontSize: 13, fontWeight: '500' },
  scrollBody: { padding: 16, paddingBottom: 40 },
  formSurface: {
    borderRadius: 20,
    padding: 18,
    borderWidth: 1,
  },
  cardHeading: { fontSize: 19, fontWeight: '700', letterSpacing: -0.3 },
  cardSub: { fontSize: 13, marginTop: 4, marginBottom: 18, lineHeight: 19 },
  fieldLbl: { fontSize: 12, fontWeight: '600', marginBottom: 8 },
  twoCol: { flexDirection: 'row', gap: 10, marginBottom: 18 },
  choiceCard: {
    flex: 1,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 14,
    height: 48,
    borderRadius: 12,
  },
  choiceTitle: { fontSize: 14, fontWeight: '600' },
  threeInputs: { flexDirection: 'row', gap: 8 },
  numInputBox: {
    flexDirection: 'row',
    alignItems: 'center',
    borderRadius: 12,
    borderWidth: 1,
    paddingHorizontal: 11,
    height: 46,
  },
  numInput: {
    flex: 1,
    minWidth: 0,
    fontSize: 16,
    fontWeight: '700',
    fontVariant: ['tabular-nums'],
  },
  numUnit: { fontSize: 12, fontWeight: '600' },
  optionRowCard: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingHorizontal: 14,
    paddingVertical: 13,
    borderRadius: 14,
    gap: 10,
  },
  optTitle: { fontSize: 14, fontWeight: '600' },
  optSub: { fontSize: 12, marginTop: 2 },
  paceCard: {
    flex: 1,
    alignItems: 'center',
    paddingVertical: 11,
    paddingHorizontal: 6,
    borderRadius: 12,
  },
  paceLbl: { fontSize: 13, fontWeight: '700' },
  paceSub: { fontSize: 10, marginTop: 2, fontVariant: ['tabular-nums'] },
  wrapChips: { flexDirection: 'row', flexWrap: 'wrap', gap: 7 },
  chipBtn: { paddingHorizontal: 12, paddingVertical: 8, borderRadius: 10 },
  chipText: { fontSize: 12, fontWeight: '600' },
  hairlineList: { borderRadius: 14, borderWidth: 1, overflow: 'hidden' },
  chronicRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 14,
    paddingVertical: 12,
    gap: 10,
  },
  chronicLbl: { flex: 1, fontSize: 13, fontWeight: '600' },
  checkBox: {
    width: 20,
    height: 20,
    borderRadius: 6,
    borderWidth: 1.5,
    justifyContent: 'center',
    alignItems: 'center',
  },
  gridTwo: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
  gridCard: {
    width: '48%',
    flexGrow: 1,
    borderRadius: 12,
    padding: 12,
  },
  bankingRow: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingVertical: 14,
    borderTopWidth: 1,
    borderBottomWidth: 1,
    marginBottom: 8,
  },
  summaryRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    paddingVertical: 10,
    gap: 10,
  },
  summaryLbl: { fontSize: 12, fontWeight: '500' },
  summaryVal: { fontSize: 13, fontWeight: '600', textAlign: 'right', flexShrink: 1, fontVariant: ['tabular-nums'] },
  footerRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginTop: 16,
  },
  backBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 4,
    paddingHorizontal: 15,
    height: 46,
    borderRadius: 12,
    borderWidth: 1,
  },
  backBtnText: { fontSize: 13, fontWeight: '600' },
  nextBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    paddingHorizontal: 22,
    height: 46,
    borderRadius: 12,
  },
  nextBtnText: { fontSize: 14, fontWeight: '700' },
  directSaveBtn: {
    height: 44,
    borderRadius: 12,
    borderWidth: 1.5,
    justifyContent: 'center',
    alignItems: 'center',
    marginTop: 10,
  },
  directSaveText: { fontSize: 13, fontWeight: '700' },
  // Calculating & Ready Phases (Theme-matched)
  calcCenter: {
    flex: 1,
    justifyContent: 'center',
    alignItems: 'center',
    padding: 18,
  },
  calcCard: {
    width: '100%',
    borderRadius: 22,
    borderWidth: 1,
    padding: 22,
    alignItems: 'center',
  },
  calcInner: {
    width: '100%',
    alignItems: 'center',
  },
  ringPctNum: {
    fontSize: 28,
    fontWeight: '700',
    fontVariant: ['tabular-nums'],
  },
  ringPctLbl: { fontSize: 11, fontWeight: '500' },
  calcTitle: { fontSize: 20, fontWeight: '700', textAlign: 'center', letterSpacing: -0.3 },
  calcSub: { fontSize: 13, textAlign: 'center', marginTop: 6, lineHeight: 19 },
  calcList: {
    width: '100%',
    marginTop: 22,
    borderTopWidth: 1,
  },
  calcStepLine: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
    paddingVertical: 13,
  },
  calcStepText: { flex: 1, fontSize: 13, lineHeight: 18, fontWeight: '500' },
  calcErrBtns: { flexDirection: 'row', gap: 10, width: '100%', marginTop: 22 },
  calcSecBtn: {
    flex: 1,
    height: 46,
    borderRadius: 12,
    borderWidth: 1,
    justifyContent: 'center',
    alignItems: 'center',
  },
  calcSecText: { fontSize: 13, fontWeight: '600' },
  calcCtaBtn: {
    height: 46,
    borderRadius: 12,
    justifyContent: 'center',
    alignItems: 'center',
  },
  calcCtaText: { fontSize: 14, fontWeight: '700' },
  readyScroll: { padding: 20, paddingBottom: 40 },
  readyEyebrow: {
    fontSize: 11,
    fontWeight: '700',
    letterSpacing: 1.1,
    marginBottom: 6,
  },
  readyHeadline: { fontSize: 22, fontWeight: '700', letterSpacing: -0.4, marginBottom: 16 },
  readyCard: {
    borderRadius: 22,
    borderWidth: 1,
    padding: 20,
    marginBottom: 20,
  },
  readyHeroNumWrap: {
    flexDirection: 'row',
    alignItems: 'baseline',
    gap: 8,
    marginBottom: 18,
  },
  readyBigKcal: {
    fontSize: 44,
    fontWeight: '700',
    letterSpacing: -1.4,
    fontVariant: ['tabular-nums'],
  },
  readyBigUnit: { fontSize: 15, fontWeight: '500' },
  readyMacroRow: {
    flexDirection: 'row',
    alignItems: 'center',
    borderTopWidth: 1,
    borderBottomWidth: 1,
    paddingVertical: 15,
    marginBottom: 6,
  },
  readyMacroCol: { flex: 1, alignItems: 'center' },
  readyMacroDiv: { width: 1, height: 32 },
  readyMacroTop: { flexDirection: 'row', alignItems: 'center', gap: 6, marginBottom: 4 },
  dot6: { width: 6, height: 6, borderRadius: 3 },
  readyMacroLbl: { fontSize: 12, fontWeight: '500' },
  readyMacroVal: { fontSize: 18, fontWeight: '700', fontVariant: ['tabular-nums'] },
  readyMetaList: {},
  readyMetaRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    paddingVertical: 12,
    gap: 10,
  },
  readyMetaLbl: { fontSize: 13, fontWeight: '500' },
  readyMetaVal: { fontSize: 13, fontWeight: '700', fontVariant: ['tabular-nums'], textAlign: 'right', flexShrink: 1 },
  readyStartBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 8,
    height: 50,
    borderRadius: 14,
  },
});

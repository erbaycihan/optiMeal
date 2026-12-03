/**
 * OptiMeal Kişiselleştirilmiş Beslenme ve Metabolizma Hesaplama Yardımcıları
 */

export const RDA_TARGETS = {
  vitaminA: 900, // µg
  vitaminC: 90, // mg
  vitaminD: 15, // µg
  vitaminE: 15, // mg
  vitaminB12: 2.4, // µg
  folate: 400, // µg
  fiber: 28, // g
  calcium: 1000, // mg
  iron: 8, // mg
  magnesium: 400, // mg
  potassium: 3400, // mg
  zinc: 11, // mg
  sodium: 2300, // mg (üst sınır)
};

export const MICRONUTRIENT_DEFS = [
  { code: 'vitaminA', name: 'A Vitamini', unit: 'µg', group: 'VITAMIN', upperLimit: false, decimals: 0 },
  { code: 'vitaminC', name: 'C Vitamini', unit: 'mg', group: 'VITAMIN', upperLimit: false, decimals: 1 },
  { code: 'vitaminD', name: 'D Vitamini', unit: 'µg', group: 'VITAMIN', upperLimit: false, decimals: 1 },
  { code: 'vitaminE', name: 'E Vitamini', unit: 'mg', group: 'VITAMIN', upperLimit: false, decimals: 1 },
  { code: 'vitaminB12', name: 'B12 Vitamini', unit: 'µg', group: 'VITAMIN', upperLimit: false, decimals: 1 },
  { code: 'folate', name: 'Folat (B9)', unit: 'µg', group: 'VITAMIN', upperLimit: false, decimals: 0 },
  { code: 'fiber', name: 'Diyet Lifi', unit: 'g', group: 'FIBER', upperLimit: false, decimals: 1 },
  { code: 'calcium', name: 'Kalsiyum', unit: 'mg', group: 'MINERAL', upperLimit: false, decimals: 0 },
  { code: 'iron', name: 'Demir', unit: 'mg', group: 'MINERAL', upperLimit: false, decimals: 1 },
  { code: 'magnesium', name: 'Magnezyum', unit: 'mg', group: 'MINERAL', upperLimit: false, decimals: 0 },
  { code: 'potassium', name: 'Potasyum', unit: 'mg', group: 'MINERAL', upperLimit: false, decimals: 0 },
  { code: 'zinc', name: 'Çinko', unit: 'mg', group: 'MINERAL', upperLimit: false, decimals: 1 },
  { code: 'sodium', name: 'Sodyum', unit: 'mg', group: 'MINERAL', upperLimit: true, decimals: 0 },
];

export function getRdaTargetsForGender(gender) {
  const isFemale = String(gender || '').toUpperCase() === 'FEMALE';
  return {
    vitaminA: isFemale ? 700 : 900,
    vitaminC: isFemale ? 75 : 90,
    vitaminD: 15,
    vitaminE: 15,
    vitaminB12: 2.4,
    folate: 400,
    fiber: isFemale ? 25 : 30,
    calcium: 1000,
    iron: isFemale ? 18 : 8,
    magnesium: isFemale ? 310 : 400,
    potassium: isFemale ? 2600 : 3400,
    zinc: isFemale ? 8 : 11,
    sodium: 2300,
  };
}

export function formatMicroAmount(val, code) {
  const n = Number(val) || 0;
  const def = MICRONUTRIENT_DEFS.find((d) => d.code === code);
  if (def && def.decimals === 0) {
    if (n > 0 && n < 1) return (Math.round(n * 10) / 10).toString();
    return String(Math.round(n));
  }
  const rounded = Math.round(n * 10) / 10;
  return Number.isInteger(rounded) ? String(rounded) : rounded.toFixed(1);
}

/**
 * Dinamik Hedef Modu Metnini Döndürür
 */
export function getDynamicGoalMode(currentWeight, targetWeight, profileGoal) {
  if (profileGoal === 'MAINTAIN_HEALTHY') return 'Form Koruma Modu';
  if (profileGoal === 'BUILD_MUSCLE_LOSE_FAT') return 'Kas Yapımı & Yağ Yakımı';
  if (profileGoal === 'GAIN_WEIGHT') return 'Kilo & Hacim Kazanma';
  if (profileGoal === 'LOSE_WEIGHT') return 'Kilo Verme & Yağ Yakımı';

  const cur = parseFloat(currentWeight);
  const tgt = parseFloat(targetWeight);

  if (isNaN(cur) || isNaN(tgt)) {
    return 'Kişiselleştirilmiş Hedef';
  }

  const diff = cur - tgt;
  if (Math.abs(diff) < 0.1) {
    return 'Form Koruma Modu';
  } else if (diff > 0) {
    return 'Kilo Verme / Yağ Yakımı';
  } else {
    return 'Kilo Alma / Hacim Kazanma';
  }
}

/**
 * Hedef ve Hız Matrisine Göre Günlük Kalori Farkını Döndürür
 */
export function getDailyCalorieDiff(goal, pace, tdee, targetKcal) {
  const safePace = pace || 'BALANCED';

  if (goal === 'LOSE_WEIGHT') {
    if (safePace === 'SLOW') return 250;
    if (safePace === 'AGGRESSIVE') return 750;
    return 500;
  }

  if (goal === 'BUILD_MUSCLE_LOSE_FAT') {
    if (safePace === 'SLOW') return 150;
    if (safePace === 'AGGRESSIVE') return 300;
    return 250;
  }

  if (goal === 'GAIN_WEIGHT') {
    if (safePace === 'SLOW') return 200;
    if (safePace === 'AGGRESSIVE') return 500;
    return 350;
  }

  if (tdee && targetKcal) {
    const diff = Math.abs(tdee - targetKcal);
    if (diff >= 100) return diff;
  }

  return 500;
}

/**
 * Hedef Tarih ve Kalan Gün / Hafta Hesabı (7700 kcal / kg enerji dengesi)
 */
export function calculateTargetTimeline(profile) {
  if (!profile) {
    return {
      daysRemaining: 0,
      weeksRemaining: 0,
      formattedDate: '',
      timelineText: 'Hedef Belirlenmedi',
      isCompleted: false,
    };
  }

  const currentWeight = parseFloat(profile.currentWeight || 0);
  const targetWeight = parseFloat(profile.targetWeight || 0);

  if (!currentWeight || !targetWeight) {
    return {
      daysRemaining: 0,
      weeksRemaining: 0,
      formattedDate: '',
      timelineText: 'Profil Bekleniyor',
      isCompleted: false,
    };
  }

  const weightDiff = Math.abs(currentWeight - targetWeight);

  if (profile.goal === 'MAINTAIN_HEALTHY' || weightDiff < 0.1) {
    return {
      daysRemaining: 0,
      weeksRemaining: 0,
      formattedDate: 'Hedef Kilodasınız',
      timelineText: 'Hedef Kilodasınız • Form Koruma',
      isCompleted: true,
      weightDiff: '0.0',
    };
  }

  const dailyCalorieDiff = getDailyCalorieDiff(
    profile.goal,
    profile.pace,
    profile.tdee,
    profile.targetKcal
  );

  // Kalan Gün = Math.round((Math.abs(mevcutKilo - hedefKilo) * 7700) / gunlukKaloriFarki)
  const daysRemaining = Math.max(1, Math.round((weightDiff * 7700) / dailyCalorieDiff));
  const weeksRemaining = Math.max(1, Math.round(daysRemaining / 7));

  const targetDateObj = new Date(Date.now() + daysRemaining * 24 * 60 * 60 * 1000);
  const formattedDate = targetDateObj.toLocaleDateString('tr-TR', {
    day: 'numeric',
    month: 'long',
    year: 'numeric',
  });

  const timelineText = `${daysRemaining} Gün (${weeksRemaining} Hafta) • ${formattedDate}`;

  return {
    daysRemaining,
    weeksRemaining,
    targetDate: targetDateObj,
    formattedDate,
    timelineText,
    isCompleted: false,
    weightDiff: weightDiff.toFixed(1),
  };
}

/**
 * 12 Vitamin & Mineral + Lif RDA Karşılama ve Genel Skor Hesabı
 * - Sodyum (upperLimit: true) genel faydalı ortalamaya dahil edilmez.
 */
export function calculateMicroScore(totals, targets, backendMicronutrients = null, gender = null) {
  const fallbackTargets = getRdaTargetsForGender(gender);
  const byCode = new Map();

  if (Array.isArray(backendMicronutrients) && backendMicronutrients.length > 0) {
    backendMicronutrients.forEach((m) => {
      if (m?.code) byCode.set(m.code, m);
    });
  }

  const items = MICRONUTRIENT_DEFS.map((def) => {
    const serverItem = byCode.get(def.code);
    const current =
      serverItem?.amount !== undefined && serverItem?.amount !== null
        ? Number(serverItem.amount)
        : Number(totals?.[def.code] ?? 0);
    const target =
      serverItem?.rdaTarget && Number(serverItem.rdaTarget) > 0
        ? Number(serverItem.rdaTarget)
        : Number(targets?.[def.code] || fallbackTargets[def.code] || 1);
    const rawPct =
      serverItem?.rdaPercent !== undefined && serverItem?.rdaPercent !== null
        ? Number(serverItem.rdaPercent)
        : target > 0
        ? (current / target) * 100
        : 0;
    const pct = Math.round(rawPct);

    return {
      id: def.code,
      code: def.code,
      name: serverItem?.label || def.name,
      unit: serverItem?.unit || def.unit,
      group: serverItem?.group || def.group,
      upperLimit: serverItem?.upperLimit !== undefined ? Boolean(serverItem.upperLimit) : def.upperLimit,
      current,
      target,
      pct,
    };
  });

  const beneficial = items.filter((it) => !it.upperLimit);
  const overallScore =
    beneficial.length > 0
      ? Math.round(beneficial.reduce((acc, it) => acc + Math.min(100, Math.max(0, it.pct)), 0) / beneficial.length)
      : 0;

  const vitamins = items.filter((it) => it.group === 'VITAMIN');
  const mineralsAndFiber = [
    ...items.filter((it) => it.id === 'fiber'),
    ...items.filter((it) => it.group === 'MINERAL'),
  ];
  const optimalCount = beneficial.filter((it) => it.pct >= 80).length;
  const lowCount = beneficial.filter((it) => it.pct < 50).length;
  const sodiumItem = items.find((it) => it.id === 'sodium') || null;

  return {
    overallScore,
    items,
    vitamins,
    mineralsAndFiber,
    optimalCount,
    lowCount,
    sodiumItem,
  };
}

/**
 * Tekil besinin seçili gramajına göre 12 vitamin ve minerali (lif hariç 6 Vitamin + 6 Mineral) ölçekler.
 */
export function buildFoodMicronutrients(food, activeGrams = 100, rdaTargetsMap = null, gender = null) {
  if (!food) {
    return { vitamins: [], minerals: [], hasMeaningfulMicros: false };
  }

  const ratio = Math.max(0, Number(activeGrams) || 0) / 100.0;
  const fallbackTargets = getRdaTargetsForGender(gender);

  const per100Map = {
    vitaminA: food.vitaminA ?? food.vitaminAMcgPer100 ?? 0,
    vitaminC: food.vitaminC ?? food.vitaminCMgPer100 ?? 0,
    vitaminD: food.vitaminD ?? food.vitaminDMcgPer100 ?? 0,
    vitaminE: food.vitaminE ?? food.vitaminEMgPer100 ?? 0,
    vitaminB12: food.vitaminB12 ?? food.vitaminB12McgPer100 ?? 0,
    folate: food.folate ?? food.folateMcgPer100 ?? 0,
    calcium: food.calcium ?? food.calciumMgPer100 ?? 0,
    iron: food.iron ?? food.ironMgPer100 ?? 0,
    magnesium: food.magnesium ?? food.magnesiumMgPer100 ?? 0,
    potassium: food.potassium ?? food.potassiumMgPer100 ?? 0,
    zinc: food.zinc ?? food.zincMgPer100 ?? 0,
    sodium: food.sodium ?? food.sodiumMgPer100 ?? 0,
  };

  const twelveDefs = MICRONUTRIENT_DEFS.filter((d) => d.code !== 'fiber');
  const scaled = twelveDefs.map((def) => {
    const rawPer100 = Number(per100Map[def.code]) || 0;
    const amount = rawPer100 * ratio;
    const target = Number(rdaTargetsMap?.[def.code] || fallbackTargets[def.code] || 1);
    const pct = target > 0 ? Math.round((amount / target) * 100) : 0;
    return {
      code: def.code,
      name: def.name,
      unit: def.unit,
      group: def.group,
      upperLimit: def.upperLimit,
      amount,
      formattedAmount: formatMicroAmount(amount, def.code),
      target,
      pct,
    };
  });

  const hasMeaningfulMicros = scaled.some((m) => m.amount >= 0.05);

  return {
    vitamins: scaled.filter((m) => m.group === 'VITAMIN'),
    minerals: scaled.filter((m) => m.group === 'MINERAL'),
    hasMeaningfulMicros,
  };
}

package com.optimeal.service;

import com.optimeal.dto.*;
import com.optimeal.entity.*;
import com.optimeal.enums.FoodStatus;
import com.optimeal.enums.Gender;
import com.optimeal.enums.QualityRating;
import com.optimeal.repository.FoodRepository;
import com.optimeal.repository.MealLogRepository;
import com.optimeal.repository.UserHealthProfileRepository;
import com.optimeal.repository.UserProfileRepository;
import com.optimeal.repository.WaterLogRepository;
import com.optimeal.repository.WeightLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.stream.Collectors;

// Deterministik Günlük Beslenme Kalite Skoru, Pazartesi-Pazar Takvim Haftası Analizi, Kilo Eğrisi ve Calorie Banking özetlerini üreten analitik servistir.
@Service
public class AnalyticsService {

    private final MealLogRepository mealLogRepository;
    private final WaterLogRepository waterLogRepository;
    private final UserProfileRepository userProfileRepository;
    private final WeightLogRepository weightLogRepository;
    private final CalorieBankingService calorieBankingService;
    private final UserHealthProfileRepository userHealthProfileRepository;
    private final FoodRepository foodRepository;
    private final HealthGuardService healthGuardService;
    private final MicronutrientReferenceHelper micronutrientReferenceHelper;

    public AnalyticsService(MealLogRepository mealLogRepository,
                            WaterLogRepository waterLogRepository,
                            UserProfileRepository userProfileRepository,
                            WeightLogRepository weightLogRepository,
                            CalorieBankingService calorieBankingService,
                            UserHealthProfileRepository userHealthProfileRepository,
                            FoodRepository foodRepository,
                            HealthGuardService healthGuardService,
                            MicronutrientReferenceHelper micronutrientReferenceHelper) {
        this.mealLogRepository = mealLogRepository;
        this.waterLogRepository = waterLogRepository;
        this.userProfileRepository = userProfileRepository;
        this.weightLogRepository = weightLogRepository;
        this.calorieBankingService = calorieBankingService;
        this.userHealthProfileRepository = userHealthProfileRepository;
        this.foodRepository = foodRepository;
        this.healthGuardService = healthGuardService;
        this.micronutrientReferenceHelper = micronutrientReferenceHelper;
    }

    @Transactional(readOnly = true)
    public DailyNutritionScoreResponse getDailyNutritionScore(User user, LocalDate date) {
        LocalDate effectiveDate = date != null ? date : LocalDate.now();
        ProfileTargets targets = loadTargetsForDate(user, effectiveDate);

        List<MealLog> logs = mealLogRepository.findByUserIdAndDate(user.getId(), effectiveDate);
        int waterMl = waterLogRepository.findByUserIdAndDate(user.getId(), effectiveDate)
                .map(WaterLog::getCurrentMl)
                .orElse(0);

        return computeScoreFromLogs(user, effectiveDate, logs, waterMl, targets, true);
    }

    // Seçilen referans tarihinin (varsayılan bugün) içinde bulunduğu Pazartesi-Pazar 7 günlük takvim haftasını, hafta içi tutarlı telafi hedefleriyle analiz eder.
    @Transactional(readOnly = true)
    public WeeklyAnalyticsResponse getWeeklyAnalytics(User user, LocalDate referenceDate) {
        LocalDate effectiveRef = referenceDate != null ? referenceDate : LocalDate.now();
        LocalDate weekStartDate = effectiveRef.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekEndDate = weekStartDate.plusDays(6);
        LocalDate currentWeekMonday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        boolean isCurrentWeek = weekStartDate.equals(currentWeekMonday);

        ProfileTargets baseTargets = loadBaseTargets(user);
        boolean bankingEnabled = baseTargets.calorieBankingEnabled;
        LocalDate bankingRefDate = calorieBankingService.resolveWeekReferenceDate(user, weekStartDate);
        CalorieBankingResponse refBanking = bankingEnabled
                ? calorieBankingService.calculateCumulativeAtDay(user, bankingRefDate)
                : null;

        List<MealLog> rangeMeals = mealLogRepository.findByUserIdAndDateBetween(user.getId(), weekStartDate, weekEndDate);
        Map<LocalDate, List<MealLog>> mealsByDate = new HashMap<>();
        for (MealLog log : rangeMeals) {
            mealsByDate.computeIfAbsent(log.getDate(), k -> new ArrayList<>()).add(log);
        }

        List<WaterLog> rangeWater = waterLogRepository.findByUserIdAndDateBetween(user.getId(), weekStartDate, weekEndDate);
        Map<LocalDate, Integer> waterByDate = new HashMap<>();
        for (WaterLog w : rangeWater) {
            waterByDate.put(w.getDate(), w.getCurrentMl());
        }

        List<WeeklyAnalyticsResponse.WeeklyDayMetricsDto> dayDtos = new ArrayList<>();
        double sumKcal = 0, sumProt = 0, sumCarb = 0, sumFat = 0, sumWater = 0, sumScore = 0;
        int activeDays = 0;
        int mealDays = 0;
        int targetMetDays = 0;

        for (int i = 0; i < 7; i++) {
            LocalDate d = weekStartDate.plusDays(i);
            ProfileTargets dayTargets = copyTargets(baseTargets);
            if (bankingEnabled) {
                if (d.isBefore(bankingRefDate)) {
                    dayTargets.effectiveTargetKcal = calorieBankingService
                            .calculateCumulativeAtDay(user, d)
                            .getEffectiveTargetKcal();
                } else if (refBanking != null) {
                    // Bugün ve haftanın kalan tüm günleri üst telafi kartıyla birebir aynı hedefi paylaşır.
                    dayTargets.effectiveTargetKcal = refBanking.getEffectiveTargetKcal();
                }
            }

            List<MealLog> dayLogs = mealsByDate.getOrDefault(d, List.of());
            int dayWater = waterByDate.getOrDefault(d, 0);

            DailyNutritionScoreResponse scoreRes = computeScoreFromLogs(user, d, dayLogs, dayWater, dayTargets, false);

            WeeklyAnalyticsResponse.WeeklyDayMetricsDto dayDto = new WeeklyAnalyticsResponse.WeeklyDayMetricsDto();
            dayDto.setDate(d);
            dayDto.setConsumedKcal(scoreRes.getConsumedKcal());
            dayDto.setTargetKcal(scoreRes.getEffectiveTargetKcal());
            dayDto.setProtein(scoreRes.getConsumedProtein());
            dayDto.setCarbs(scoreRes.getConsumedCarbs());
            dayDto.setFat(scoreRes.getConsumedFat());
            dayDto.setFiber(scoreRes.getConsumedFiber());
            dayDto.setWaterMl(dayWater);
            dayDto.setDailyScore(scoreRes.getTotalScore());

            boolean hasMeals = scoreRes.getConsumedKcal() != null && scoreRes.getConsumedKcal() > 0;
            int effTarget = scoreRes.getEffectiveTargetKcal() != null ? scoreRes.getEffectiveTargetKcal() : 0;
            boolean targetMet = hasMeals
                    && effTarget > 0
                    && Math.abs(scoreRes.getConsumedKcal() - effTarget) <= effTarget * 0.15;
            dayDto.setTargetMet(targetMet);
            dayDtos.add(dayDto);

            if (hasMeals) {
                mealDays++;
                sumKcal += scoreRes.getConsumedKcal();
                sumProt += scoreRes.getConsumedProtein();
                sumCarb += scoreRes.getConsumedCarbs();
                sumFat += scoreRes.getConsumedFat();
            }
            if (scoreRes.isHasData()) {
                activeDays++;
                sumWater += dayWater;
                sumScore += scoreRes.getTotalScore();
            }
            if (targetMet) {
                targetMetDays++;
            }
        }

        WeeklyAnalyticsResponse.WeeklySummaryDto summary = new WeeklyAnalyticsResponse.WeeklySummaryDto();
        summary.setActiveDaysCount(activeDays);
        summary.setTargetMetDaysCount(targetMetDays);
        if (mealDays > 0) {
            summary.setAvgKcal(round1(sumKcal / mealDays));
            summary.setAvgProtein(round1(sumProt / mealDays));
            summary.setAvgCarbs(round1(sumCarb / mealDays));
            summary.setAvgFat(round1(sumFat / mealDays));
        }
        if (activeDays > 0) {
            summary.setAvgWaterMl(round1(sumWater / activeDays));
            summary.setAvgScore(round1(sumScore / activeDays));
            summary.setAdherenceRatePercent(round1((targetMetDays * 100.0) / activeDays));
        }

        List<WeightLogDto> weightLogs = weightLogRepository.findByUserIdOrderByRecordedDateAsc(user.getId())
                .stream()
                .map(w -> new WeightLogDto(w.getId(), w.getWeightKg(), w.getRecordedDate(), w.getNote()))
                .collect(Collectors.toList());

        WeeklyAnalyticsResponse.WeightTrendDto trend = new WeeklyAnalyticsResponse.WeightTrendDto();
        trend.setLogs(weightLogs);
        if (!weightLogs.isEmpty()) {
            Double startW = weightLogs.get(0).getWeightKg();
            Double latestW = weightLogs.get(weightLogs.size() - 1).getWeightKg();
            if (startW != null && latestW != null) {
                trend.setStartWeightKg(startW);
                trend.setLatestWeightKg(latestW);
                trend.setTotalChangeKg(round1(latestW - startW));
            }
        }

        WeeklyAnalyticsResponse response = new WeeklyAnalyticsResponse();
        response.setStartDate(weekStartDate);
        response.setEndDate(weekEndDate);
        response.setWeekStartDate(weekStartDate);
        response.setWeekEndDate(weekEndDate);
        response.setCurrentWeek(isCurrentWeek);
        response.setDays(dayDtos);
        response.setSummary(summary);
        response.setWeightTrend(trend);
        return response;
    }

    @Transactional(readOnly = true)
    public CalorieBankingResponse getCalorieBanking(User user, LocalDate date) {
        LocalDate refDate = calorieBankingService.resolveWeekReferenceDate(user, date);
        return calorieBankingService.calculateCumulativeAtDay(user, refDate);
    }

    @Transactional
    public CalorieBankingResponse toggleCalorieBanking(User user, boolean enabled, LocalDate date) {
        return calorieBankingService.toggleCalorieBanking(user, enabled, date);
    }

    private DailyNutritionScoreResponse computeScoreFromLogs(User user,
                                                             LocalDate date,
                                                             List<MealLog> logs,
                                                             int waterMl,
                                                             ProfileTargets targets,
                                                             boolean includeCoachDetails) {
        double consumedKcal = 0.0, consumedP = 0.0, consumedC = 0.0, consumedF = 0.0, consumedFib = 0.0;
        double vitA = 0.0, vitC = 0.0, vitD = 0.0, vitE = 0.0, vitB12 = 0.0, folate = 0.0;
        double calcium = 0.0, iron = 0.0, magnesium = 0.0, potassium = 0.0, zinc = 0.0, sodium = 0.0;
        double weightedQualityNum = 0.0;
        double weightedQualityDen = 0.0;
        int itemCount = 0;
        Set<Long> loggedFoodIds = new HashSet<>();

        for (MealLog log : logs) {
            if (log.getItems() == null) continue;
            for (MealItem item : log.getItems()) {
                itemCount++;
                if (item.getFood() != null && item.getFood().getId() != null) {
                    loggedFoodIds.add(item.getFood().getId());
                }
                double k = safe(item.getCalculatedKcal());
                consumedKcal += k;
                consumedP += safe(item.getCalculatedProtein());
                consumedC += safe(item.getCalculatedCarbs());
                consumedF += safe(item.getCalculatedFat());
                consumedFib += safe(item.getCalculatedFiber());

                vitA += safe(item.getCalculatedVitaminA());
                vitC += safe(item.getCalculatedVitaminC());
                vitD += safe(item.getCalculatedVitaminD());
                vitE += safe(item.getCalculatedVitaminE());
                vitB12 += safe(item.getCalculatedVitaminB12());
                folate += safe(item.getCalculatedFolate());
                calcium += safe(item.getCalculatedCalcium());
                iron += safe(item.getCalculatedIron());
                magnesium += safe(item.getCalculatedMagnesium());
                potassium += safe(item.getCalculatedPotassium());
                zinc += safe(item.getCalculatedZinc());
                sodium += safe(item.getCalculatedSodium());

                double qPoints = qualityPoints15(item.getFood() != null ? item.getFood().getQualityRating() : QualityRating.IYI);
                double weight = k > 0 ? k : 1.0;
                weightedQualityNum += qPoints * weight;
                weightedQualityDen += weight;
            }
        }

        DailyNutritionScoreResponse res = new DailyNutritionScoreResponse();
        res.setDate(date);
        res.setEffectiveTargetKcal(targets.effectiveTargetKcal);
        res.setConsumedKcal(round1(consumedKcal));
        res.setConsumedProtein(round1(consumedP));
        res.setTargetProtein(round1(targets.targetProtein));
        res.setConsumedCarbs(round1(consumedC));
        res.setTargetCarbs(round1(targets.targetCarbs));
        res.setConsumedFat(round1(consumedF));
        res.setTargetFat(round1(targets.targetFat));
        res.setConsumedFiber(round1(consumedFib));
        res.setTargetFiber(round1(targets.targetFiber));
        res.setConsumedWaterMl(waterMl);
        res.setTargetWaterMl(targets.targetWaterMl);

        if (itemCount == 0 && waterMl <= 0) {
            res.setHasData(false);
            res.setTotalScore(0);
            res.setGrade("Veri Yok");
            res.setCalorieScore(0.0);
            res.setMacroScore(0.0);
            res.setQualityAndFiberScore(0.0);
            res.setHydrationScore(0.0);
            res.setDiagnoses(List.of("Bu tarih için henüz öğün veya su kaydı bulunmuyor."));
            res.setActionTips(List.of("İlk öğününüzü ve su tüketiminizi kaydederek günlük beslenme skorunuzu başlatın."));
            res.setWarnings(List.of());
            res.setCoachInsights(List.of("Bu tarih için henüz öğün veya su kaydı bulunmuyor; ilk kaydınızı ekleyerek kişisel koç analizini başlatın."));
            res.setQuickFoodSuggestions(List.of());
            return res;
        }

        res.setHasData(true);

        double calorieScore = 0.0;
        if (itemCount > 0 && targets.effectiveTargetKcal > 0) {
            double dev = Math.abs(consumedKcal - targets.effectiveTargetKcal) / targets.effectiveTargetKcal;
            if (dev <= 0.10) {
                calorieScore = 30.0;
            } else if (dev < 0.50) {
                calorieScore = 30.0 * (1.0 - ((dev - 0.10) / 0.40));
            }
        }

        double macroScore = 0.0;
        if (itemCount > 0) {
            double protScore = scoreProtein15(consumedP, targets.targetProtein);
            double carbScore = scoreSymmetricMacro(consumedC, targets.targetCarbs, 8.0);
            double fatScore = scoreSymmetricMacro(consumedF, targets.targetFat, 7.0);
            macroScore = protScore + carbScore + fatScore;
        }

        double qualityAndFiberScore = 0.0;
        double qualitySubScore = 0.0;
        if (itemCount > 0) {
            qualitySubScore = weightedQualityDen > 0 ? (weightedQualityNum / weightedQualityDen) : 0.0;
            double fiberSubScore = targets.targetFiber > 0
                    ? Math.min(1.0, consumedFib / targets.targetFiber) * 10.0
                    : 10.0;
            qualityAndFiberScore = qualitySubScore + fiberSubScore;
        }

        double hydrationScore = targets.targetWaterMl > 0
                ? Math.min(1.0, (double) waterMl / targets.targetWaterMl) * 15.0
                : 15.0;

        int totalScore = (int) Math.max(0, Math.min(100, Math.round(calorieScore + macroScore + qualityAndFiberScore + hydrationScore)));

        res.setCalorieScore(round1(calorieScore));
        res.setMacroScore(round1(macroScore));
        res.setQualityAndFiberScore(round1(qualityAndFiberScore));
        res.setHydrationScore(round1(hydrationScore));
        res.setTotalScore(totalScore);
        res.setGrade(resolveGrade(totalScore));

        if (!includeCoachDetails) {
            return res;
        }

        List<String> diagnoses = new ArrayList<>();
        List<String> tips = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        List<String> coachInsights = new ArrayList<>();

        double kcalPct = targets.effectiveTargetKcal > 0 ? (consumedKcal / targets.effectiveTargetKcal) * 100.0 : 100.0;
        double protPct = targets.targetProtein > 0 ? (consumedP / targets.targetProtein) * 100.0 : 100.0;
        double carbPct = targets.targetCarbs > 0 ? (consumedC / targets.targetCarbs) * 100.0 : 100.0;
        double fatPct = targets.targetFat > 0 ? (consumedF / targets.targetFat) * 100.0 : 100.0;
        double fiberPct = targets.targetFiber > 0 ? (consumedFib / targets.targetFiber) * 100.0 : 100.0;

        if (itemCount == 0) {
            diagnoses.add("Henüz yemek kaydı girilmemiş; puanınız yalnızca su takibinden hesaplandı.");
            tips.add("Günlük öğünlerinizi ekleyerek kalori ve makro dengenizi takip edin.");
            coachInsights.add("Henüz yemek kaydı girilmemiş; makro ve mikro besin analizi için ilk öğününüzü ekleyin.");
        } else {
            // 1) Geriye dönük uyumlu teşhisler ve ipuçları (dilbilgisi hatasız yüzde formatıyla)
            if (kcalPct > 112.0) {
                diagnoses.add("Kalori alımınız günlük hedefin %" + Math.round(kcalPct) + " seviyesine ulaştı (+"
                        + Math.round(consumedKcal - targets.effectiveTargetKcal) + " kcal fazla).");
                tips.add("Kalan saatlerde düşük kalorili seçeneklere yönelin veya Haftalık Telafi Modunu değerlendirin.");
            } else if (kcalPct < 75.0) {
                diagnoses.add("Kalori alımınız günlük hedefin %" + Math.round(kcalPct) + " seviyesinde kaldı ("
                        + Math.round(targets.effectiveTargetKcal - consumedKcal) + " kcal açık).");
                tips.add("Akıllı Öğün Tamamlayıcı (Smart Combo) ile kalan kalori açığınızı dengeli şekilde kapatabilirsiniz.");
            }

            if (protPct < 80.0) {
                diagnoses.add("Protein alımınız günlük hedefin %" + Math.round(protPct) + " seviyesinde kaldı ("
                        + Math.round(Math.max(0, targets.targetProtein - consumedP)) + "g eksik).");
                tips.add("Sıradaki öğünde yağsız protein kaynağına (tavuk göğsü, balık, yumurta akı, hindi göğsü) ağırlık verin.");
            }

            if (fatPct > 120.0) {
                diagnoses.add("Yağ tüketiminiz günlük hedefin %" + Math.round(fatPct) + " seviyesine yükseldi (+"
                        + Math.max(1, Math.round(consumedF - targets.targetFat)) + "g fazla).");
                tips.add("Kızartma ve yüksek yağlı soslar yerine ızgara/fırın alternatifleri tercih edin.");
            }

            if (fiberPct < 65.0) {
                diagnoses.add("Lif alımınız hedefin %" + Math.round(fiberPct) + " seviyesinde kaldı ("
                        + round1(consumedFib) + "g / " + round1(targets.targetFiber) + "g).");
                tips.add("Öğünlerinize mevsim yeşillikleri, baklagil veya tam tahıllı bir eşlikçi ekleyin.");
            }

            if (qualitySubScore < 8.5) {
                diagnoses.add("Tüketilen besinlerin ortalama kalite yoğunluğu düşük seyrediyor.");
                tips.add("Besin inceleme ekranındaki 'Bunun Yerine Ne Yesem?' alternatiflerinden daha kaliteli seçenekler seçin.");
            }

            // 2) Belirgin limit aşımı uyarıları
            if (targets.targetFat > 0 && consumedF > targets.targetFat * 1.15) {
                long fatOver = Math.max(1, Math.round(consumedF - targets.targetFat));
                warnings.add("Yağ limiti aşıldı: " + Math.round(consumedF) + "g / " + Math.round(targets.targetFat)
                        + "g (+" + fatOver + "g fazla, %" + Math.round(fatPct)
                        + "). Günün kalanında kızartma, sos ve yağlı besinleri sınırlayın.");
            }
            if (targets.effectiveTargetKcal > 0 && consumedKcal > targets.effectiveTargetKcal * 1.10) {
                long kcalOver = Math.max(1, Math.round(consumedKcal - targets.effectiveTargetKcal));
                warnings.add("Kalori hedefi aşıldı: " + Math.round(consumedKcal) + " / " + targets.effectiveTargetKcal
                        + " kcal (+" + kcalOver + " kcal fazla, %" + Math.round(kcalPct)
                        + "). Hafif yürüyüş ekleyebilir veya Haftalık Telafi Modu ile dengeleyebilirsiniz.");
            }
            if (targets.targetCarbs > 0 && consumedC > targets.targetCarbs * 1.20) {
                long carbOver = Math.max(1, Math.round(consumedC - targets.targetCarbs));
                warnings.add("Karbonhidrat limiti aşıldı: " + Math.round(consumedC) + "g / " + Math.round(targets.targetCarbs)
                        + "g (+" + carbOver + "g fazla, %" + Math.round(carbPct)
                        + "). Glisemik denge için şekerli ve rafine unlu gıdalara ara verin.");
            }
            if (sodium > 2300.0) {
                long sodOver = Math.max(1, Math.round(sodium - 2300.0));
                warnings.add("Sodyum üst sınırı aşıldı: " + Math.round(sodium) + " / 2300 mg (+"
                        + sodOver + " mg fazla). Tuzlu/salamura besinleri azaltıp su tüketimini artırın.");
            }

            // 3) Zengin koç değerlendirmeleri (3-5 madde)
            double remProtein = targets.targetProtein - consumedP;
            if (remProtein >= 15.0) {
                if (targets.targetFat > 0 && consumedF >= targets.targetFat * 0.95) {
                    coachInsights.add("Protein açığınız " + Math.round(remProtein) + "g (hedefin %" + Math.round(protPct)
                            + " seviyesi). Yağ limiti dolduğu için tavuk/hindi göğsü, ton balığı veya yumurta akı gibi yağsız kaynaklar seçin.");
                } else {
                    coachInsights.add("Protein hedefiniz için " + Math.round(remProtein) + "g eksik var (%" + Math.round(protPct)
                            + "). Kas koruma ve tokluk için sıradaki öğüne yüksek proteinli bir besin ekleyin.");
                }
            }

            double remCarbs = targets.targetCarbs - consumedC;
            if (remCarbs >= 30.0 && consumedKcal < targets.effectiveTargetKcal * 0.95) {
                coachInsights.add("Karbonhidrat açığınız " + Math.round(remCarbs)
                        + "g. Enerji dengesi için yulaf, bulgur veya basmati pirinç gibi kompleks karbonhidratlar tercih edin.");
            }

            if (targets.targetFiber > 0 && consumedFib < targets.targetFiber * 0.70) {
                long remFiber = Math.max(1, Math.round(targets.targetFiber - consumedFib));
                coachInsights.add("Lif alımı " + round1(consumedFib) + " / " + round1(targets.targetFiber) + "g ("
                        + remFiber + "g açık). Sindirim ve tokluk için mevsim salatası, baklagil veya taze meyve ekleyin.");
            }
        }

        int waterMissing = targets.targetWaterMl - waterMl;
        if (waterMissing >= 300) {
            diagnoses.add("Su hedefiniz için " + waterMissing + " ml eksik var (" + waterMl + " / " + targets.targetWaterMl + " ml).");
            tips.add("Günü tamamlamadan " + Math.max(1, (int) Math.ceil(waterMissing / 250.0)) + " bardak daha su için.");
        }
        if (waterMissing >= 250) {
            int approxGlasses = Math.max(1, (int) Math.round(waterMissing / 250.0));
            coachInsights.add("Su hedefiniz için " + waterMissing + " ml (~" + approxGlasses
                    + " bardak) eksik var (" + waterMl + " / " + targets.targetWaterMl + " ml).");
        }

        if (itemCount > 0) {
            String microInsight = buildMicronutrientCoachInsight(
                    targets, vitA, vitC, vitD, vitE, vitB12, folate, calcium, iron, magnesium, potassium, zinc, consumedFib
            );
            if (microInsight != null) {
                coachInsights.add(microInsight);
            }

            String positive = buildPositiveCoachInsight(
                    consumedKcal, consumedP, waterMl, qualitySubScore, targets, kcalPct, protPct
            );
            if (positive != null) {
                coachInsights.add(positive);
            }

            if (coachInsights.size() < 3) {
                double remKcal = targets.effectiveTargetKcal - consumedKcal;
                if (remKcal > 150.0) {
                    coachInsights.add("Kalan kalori bütçeniz " + Math.round(remKcal)
                            + " kcal; kalan makroları dengeli kapatmak için Smart Combo önerilerine göz atabilirsiniz.");
                } else {
                    coachInsights.add("Makro dağılımınız genel hedefe yakın ilerliyor; mikro besin çeşitliliği için farklı renklerde sebzelere yer verin.");
                }
            }
            if (coachInsights.size() < 3) {
                coachInsights.add("Besinlerin 100g değerlerini incelemek veya daha sağlıklı alternatif bulmak için öneri çiplerine dokunabilirsiniz.");
            }
        } else if (coachInsights.size() < 2) {
            coachInsights.add("Günlük hedeflerinizi takip etmek için Kahvaltı, Öğle veya Akşam öğünlerinize besin ekleyin.");
        }

        if (diagnoses.isEmpty()) {
            diagnoses.add("Kalori, makro, besin kalitesi ve su hedeflerinizle mükemmel uyum içindesiniz.");
            tips.add("Bu dengeli rutini hafta boyunca koruyarak hedefinize istikrarlı biçimde ilerleyebilirsiniz.");
        }

        res.setDiagnoses(diagnoses.subList(0, Math.min(4, diagnoses.size())));
        res.setActionTips(tips.subList(0, Math.min(4, tips.size())));
        res.setWarnings(warnings);
        res.setCoachInsights(coachInsights.subList(0, Math.min(5, coachInsights.size())));
        res.setQuickFoodSuggestions(buildQuickFoodSuggestions(
                user, targets, consumedKcal, consumedP, consumedC, consumedF, consumedFib, itemCount, loggedFoodIds
        ));
        return res;
    }

    private String buildMicronutrientCoachInsight(ProfileTargets targets,
                                                  double vitA, double vitC, double vitD, double vitE,
                                                  double vitB12, double folate, double calcium, double iron,
                                                  double magnesium, double potassium, double zinc, double fiber) {
        DailyTotalsDto amounts = new DailyTotalsDto();
        amounts.setVitaminA(vitA);
        amounts.setVitaminC(vitC);
        amounts.setVitaminD(vitD);
        amounts.setVitaminE(vitE);
        amounts.setVitaminB12(vitB12);
        amounts.setFolate(folate);
        amounts.setCalcium(calcium);
        amounts.setIron(iron);
        amounts.setMagnesium(magnesium);
        amounts.setPotassium(potassium);
        amounts.setZinc(zinc);
        amounts.setFiber(fiber);

        DailyTotalsDto rdaTargets = new DailyTotalsDto();
        micronutrientReferenceHelper.populateRdaTargets(rdaTargets, targets.gender, targets.targetFiber);

        List<MicronutrientItemSummaryDto> lowMicros = micronutrientReferenceHelper.buildSummaryList(amounts, rdaTargets)
                .stream()
                .filter(m -> !m.isUpperLimit() && !"FIBER".equals(m.getGroup())
                        && m.getRdaTarget() != null && m.getRdaTarget() > 0
                        && m.getRdaPercent() != null && m.getRdaPercent() < 50.0)
                .sorted(Comparator.comparingDouble(MicronutrientItemSummaryDto::getRdaPercent))
                .limit(2)
                .toList();

        if (lowMicros.isEmpty()) {
            return null;
        }
        String joined = lowMicros.stream()
                .map(m -> m.getLabel() + " (%" + Math.round(m.getRdaPercent()) + ")")
                .collect(Collectors.joining(" ve "));
        return "Mikro besin desteği: " + joined + " günlük referansa göre düşük kaldı; taze sebze-meyve, kuruyemiş veya balık ile destekleyebilirsiniz.";
    }

    private String buildPositiveCoachInsight(double consumedKcal, double consumedP, int waterMl, double qualitySubScore,
                                             ProfileTargets targets, double kcalPct, double protPct) {
        if (targets.targetProtein > 0 && protPct >= 90.0 && protPct <= 135.0) {
            return "Güçlü yön: Protein alımınız %" + Math.round(protPct) + " ile günlük hedefe tam uyum sağladı.";
        }
        if (targets.effectiveTargetKcal > 0 && Math.abs(consumedKcal - targets.effectiveTargetKcal) <= targets.effectiveTargetKcal * 0.10) {
            return "Güçlü yön: Günlük kalori dengeniz %" + Math.round(kcalPct) + " ile ideal hedefte seyrediyor.";
        }
        if (targets.targetWaterMl > 0 && waterMl >= targets.targetWaterMl * 0.90) {
            return "Güçlü yön: Su tüketiminiz " + waterMl + " ml ile günlük hedefin çok yakınına ulaştı.";
        }
        if (qualitySubScore >= 11.5) {
            return "Güçlü yön: Tercih edilen besinlerin kalite puanı yüksek (" + round1(qualitySubScore) + " / 15).";
        }
        return null;
    }

    // Günün baskın eksiğine/aşımına ve kullanıcının alerjen/kronik kısıtlarına göre 2-3 güvenli PUBLISHED besin önerir.
    private List<QuickFoodSuggestionDto> buildQuickFoodSuggestions(User user,
                                                                   ProfileTargets targets,
                                                                   double consumedKcal,
                                                                   double consumedP,
                                                                   double consumedC,
                                                                   double consumedF,
                                                                   double consumedFib,
                                                                   int itemCount,
                                                                   Set<Long> loggedFoodIds) {
        Optional<UserHealthProfile> healthOpt = user != null
                ? userHealthProfileRepository.findByUserId(user.getId())
                : Optional.empty();
        Set<String> allergies = healthOpt.map(UserHealthProfile::getAllergies).orElse(Set.of());
        Set<String> chronics = healthOpt.map(UserHealthProfile::getChronicConditions).orElse(Set.of());

        List<Food> published = foodRepository.findByStatusOrderByIdAsc(FoodStatus.PUBLISHED);
        if (published.isEmpty()) {
            return List.of();
        }

        double remKcal = targets.effectiveTargetKcal - consumedKcal;
        double remProtein = targets.targetProtein - consumedP;
        double remCarbs = targets.targetCarbs - consumedC;
        double remFiber = targets.targetFiber - consumedFib;

        boolean caloriesFullOrOver = itemCount > 0 && targets.effectiveTargetKcal > 0 && remKcal <= 120.0;
        boolean fatFullOrOver = itemCount > 0 && targets.targetFat > 0 && consumedF >= targets.targetFat * 0.95;
        boolean needsProtein = remProtein >= 15.0 || itemCount == 0;
        boolean needsCarbOrFiber = remFiber >= 6.0 || remCarbs >= 35.0;

        record ScoredSuggestion(Food food, double score, String highlight) {}
        List<ScoredSuggestion> ranked = new ArrayList<>();

        for (Food f : published) {
            if (f == null || f.getId() == null) continue;
            if (healthGuardService.isFoodHardExcluded(f, allergies, chronics)) continue;
            if (healthGuardService.evaluateChronicWarnings(f, chronics).getPenaltyScore() >= 12.0) continue;

            QualityRating qr = f.getQualityRating() != null ? f.getQualityRating() : QualityRating.IYI;
            if (qr == QualityRating.KOTU || qr == QualityRating.COK_KOTU) continue;

            String normCat = healthGuardService.foldTurkish(f.getCategory());
            String normName = healthGuardService.foldTurkish(f.getName());
            if (normCat.contains("icecek") || normName.equals("icme suyu")) continue;
            if (normCat.contains("et, tavuk") && normName.contains("cig")) continue;

            double kcal = safe(f.getKcal());
            double p = safe(f.getProtein());
            double c = safe(f.getCarbs());
            double fat = safe(f.getFat());
            double fib = safe(f.getFiber());

            boolean isPureOilOrCondiment = (kcal >= 550.0 && p < 3.0 && c < 5.0)
                    || normName.contains("sirke") || normName.contains("hardal");
            if (isPureOilOrCondiment) continue;

            double qBonus = qr == QualityRating.COK_IYI ? 8.0 : (qr == QualityRating.IYI ? 4.0 : 0.0);
            double freshBonus = loggedFoodIds.contains(f.getId()) ? -12.0 : 4.0;
            double score = -1.0;
            String highlight = null;

            if (caloriesFullOrOver) {
                if (kcal > 10.0 && kcal <= 75.0 && fat <= 3.5 && (p >= 6.0 || fib >= 1.5)) {
                    score = 60.0 + p * 1.6 + fib * 4.0 - fat * 2.5 - kcal * 0.25 + qBonus + freshBonus;
                    highlight = (fatFullOrOver && needsProtein && p >= 8.0)
                            ? "Yağsız & hafif • " + Math.round(kcal) + " kcal/100g"
                            : "Hafif & lifli • " + Math.round(kcal) + " kcal/100g";
                }
            } else if (fatFullOrOver && needsProtein) {
                if (p >= 12.0 && fat <= 5.5 && kcal <= 210.0) {
                    score = 70.0 + p * 2.0 - fat * 4.0 + fib * 1.5 + qBonus + freshBonus;
                    highlight = "Yağsız protein • " + round1(p) + "g P / " + round1(fat) + "g Y";
                }
            } else if (fatFullOrOver) {
                if (fat <= 3.5 && fib >= 2.0 && kcal <= 200.0) {
                    score = 60.0 + fib * 4.5 + p * 0.8 - fat * 3.0 + qBonus + freshBonus;
                    highlight = "Düşük yağ & lif • " + round1(fib) + "g lif";
                }
            } else if (needsProtein) {
                if (p >= 14.0 && fat <= 13.0 && kcal <= 260.0) {
                    score = 60.0 + p * 1.8 - fat * 1.2 + qBonus + freshBonus;
                    highlight = "Yüksek protein • " + round1(p) + "g P/100g";
                }
            } else if (needsCarbOrFiber) {
                if (fib >= 3.0 && kcal >= 45.0 && kcal <= 390.0 && fat <= 10.0) {
                    score = 55.0 + fib * 4.0 + p * 0.8 - fat * 1.5 + qBonus + freshBonus;
                    highlight = "Lif & enerji • " + round1(fib) + "g lif/100g";
                }
            } else {
                if (kcal >= 50.0 && kcal <= 260.0 && fat <= 12.0 && (qr == QualityRating.COK_IYI || qr == QualityRating.IYI)) {
                    score = 50.0 + p * 1.1 + fib * 2.5 + qBonus + freshBonus;
                    highlight = "Dengeli seçim • " + Math.round(kcal) + " kcal/100g";
                }
            }

            if (score > 0.0 && highlight != null) {
                ranked.add(new ScoredSuggestion(f, score, highlight));
            }
        }

        // Geri çekilme güvenliği: çok dar filtrede boş kalırsa genel güvenli hafif besinleri sırala
        if (ranked.isEmpty()) {
            for (Food f : published) {
                if (f == null || f.getId() == null) continue;
                if (healthGuardService.isFoodHardExcluded(f, allergies, chronics)) continue;
                String normCat = healthGuardService.foldTurkish(f.getCategory());
                String normName = healthGuardService.foldTurkish(f.getName());
                if (normCat.contains("icecek") || normName.equals("icme suyu")) continue;
                double kcal = safe(f.getKcal());
                double p = safe(f.getProtein());
                double fib = safe(f.getFiber());
                if (kcal >= 15.0 && kcal <= 220.0 && safe(f.getFat()) <= 8.0) {
                    double s = p * 1.2 + fib * 3.0 - safe(f.getFat());
                    ranked.add(new ScoredSuggestion(f, s, Math.round(kcal) + " kcal • " + round1(p) + "g protein"));
                }
            }
        }

        ranked.sort(Comparator.comparingDouble((ScoredSuggestion s) -> s.score()).reversed());

        List<QuickFoodSuggestionDto> selected = new ArrayList<>();
        Set<String> usedCategories = new HashSet<>();
        for (ScoredSuggestion cand : ranked) {
            String cat = cand.food().getCategory() != null ? cand.food().getCategory() : "";
            if (usedCategories.add(cat)) {
                selected.add(new QuickFoodSuggestionDto(cand.food().getId(), cand.food().getName(), cand.highlight()));
                if (selected.size() >= 3) break;
            }
        }
        if (selected.size() < 3) {
            Set<Long> pickedIds = selected.stream().map(QuickFoodSuggestionDto::getFoodId).collect(Collectors.toSet());
            for (ScoredSuggestion cand : ranked) {
                if (pickedIds.add(cand.food().getId())) {
                    selected.add(new QuickFoodSuggestionDto(cand.food().getId(), cand.food().getName(), cand.highlight()));
                    if (selected.size() >= 3) break;
                }
            }
        }
        return selected;
    }

    private ProfileTargets loadBaseTargets(User user) {
        ProfileTargets t = new ProfileTargets();
        if (user == null) {
            return t;
        }
        userProfileRepository.findByUserId(user.getId()).ifPresent(p -> {
            t.effectiveTargetKcal = p.getTargetKcal() != null ? p.getTargetKcal() : 2000;
            t.targetProtein = p.getTargetProteinGrams() != null ? p.getTargetProteinGrams() : 120.0;
            t.targetCarbs = p.getTargetCarbsGrams() != null ? p.getTargetCarbsGrams() : 220.0;
            t.targetFat = p.getTargetFatGrams() != null ? p.getTargetFatGrams() : 60.0;
            t.targetFiber = p.getTargetFiberGrams() != null ? p.getTargetFiberGrams() : 28.0;
            t.targetWaterMl = p.getDailyWaterTargetMl() != null ? p.getDailyWaterTargetMl() : 2500;
            t.gender = p.getGender() != null ? p.getGender() : Gender.MALE;
            t.calorieBankingEnabled = Boolean.TRUE.equals(p.getCalorieBankingEnabled());
        });
        return t;
    }

    private ProfileTargets loadTargetsForDate(User user, LocalDate date) {
        ProfileTargets t = loadBaseTargets(user);
        if (t.calorieBankingEnabled) {
            CalorieBankingResponse banking = calorieBankingService.calculateCalorieBanking(user, date);
            t.effectiveTargetKcal = banking.getEffectiveTargetKcal();
        }
        return t;
    }

    private ProfileTargets copyTargets(ProfileTargets src) {
        ProfileTargets copy = new ProfileTargets();
        copy.effectiveTargetKcal = src.effectiveTargetKcal;
        copy.targetProtein = src.targetProtein;
        copy.targetCarbs = src.targetCarbs;
        copy.targetFat = src.targetFat;
        copy.targetFiber = src.targetFiber;
        copy.targetWaterMl = src.targetWaterMl;
        copy.gender = src.gender;
        copy.calorieBankingEnabled = src.calorieBankingEnabled;
        return copy;
    }

    private double scoreProtein15(double consumed, double target) {
        if (target <= 0) return 15.0;
        double ratio = consumed / target;
        if (ratio >= 0.90 && ratio <= 1.30) {
            return 15.0;
        }
        if (ratio < 0.90) {
            return Math.max(0.0, (ratio / 0.90) * 15.0);
        }
        double excess = ratio - 1.30;
        return Math.max(5.0, 15.0 - excess * 20.0);
    }

    private double scoreSymmetricMacro(double consumed, double target, double maxPoints) {
        if (target <= 0) return maxPoints;
        double dev = Math.abs(consumed - target) / target;
        if (dev <= 0.15) {
            return maxPoints;
        }
        if (dev >= 0.60) {
            return 0.0;
        }
        return maxPoints * (1.0 - ((dev - 0.15) / 0.45));
    }

    private double qualityPoints15(QualityRating rating) {
        if (rating == null) return 10.0;
        return switch (rating) {
            case COK_IYI -> 15.0;
            case IYI -> 12.0;
            case ORTA -> 8.0;
            case KOTU -> 4.0;
            case COK_KOTU -> 1.0;
        };
    }

    private String resolveGrade(int totalScore) {
        if (totalScore >= 85) return "Mükemmel";
        if (totalScore >= 70) return "İyi";
        if (totalScore >= 50) return "Geliştirilebilir";
        if (totalScore >= 1) return "Düşük";
        return "Veri Yok";
    }

    private double safe(Double v) {
        return v != null ? v : 0.0;
    }

    private double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private static class ProfileTargets {
        int effectiveTargetKcal = 2000;
        double targetProtein = 120.0;
        double targetCarbs = 220.0;
        double targetFat = 60.0;
        double targetFiber = 28.0;
        int targetWaterMl = 2500;
        Gender gender = Gender.MALE;
        boolean calorieBankingEnabled = false;
    }
}

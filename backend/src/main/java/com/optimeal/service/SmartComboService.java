package com.optimeal.service;

import com.optimeal.dto.CalorieBankingResponse;
import com.optimeal.dto.SmartComboItemDto;
import com.optimeal.dto.SmartComboOptionDto;
import com.optimeal.dto.SmartComboResponse;
import com.optimeal.entity.*;
import com.optimeal.enums.FoodStatus;
import com.optimeal.enums.PortionType;
import com.optimeal.enums.QualityRating;
import com.optimeal.repository.FoodRepository;
import com.optimeal.repository.MealLogRepository;
import com.optimeal.repository.UserHealthProfileRepository;
import com.optimeal.repository.UserProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

// Kullanıcının kalan kalori ve makro açığını kapatacak, mutfak tutarlılığına sahip 2-3 besinlik optimize öğün kombinasyonları üreten kısıtlı kombinasyon motorudur.
@Service
public class SmartComboService {

    private static final double MIN_FEASIBLE_KCAL = 120.0;

    private final FoodRepository foodRepository;
    private final MealLogRepository mealLogRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserHealthProfileRepository userHealthProfileRepository;
    private final CalorieBankingService calorieBankingService;
    private final HealthGuardService healthGuardService;

    public SmartComboService(FoodRepository foodRepository,
                             MealLogRepository mealLogRepository,
                             UserProfileRepository userProfileRepository,
                             UserHealthProfileRepository userHealthProfileRepository,
                             CalorieBankingService calorieBankingService,
                             HealthGuardService healthGuardService) {
        this.foodRepository = foodRepository;
        this.mealLogRepository = mealLogRepository;
        this.userProfileRepository = userProfileRepository;
        this.userHealthProfileRepository = userHealthProfileRepository;
        this.calorieBankingService = calorieBankingService;
        this.healthGuardService = healthGuardService;
    }

    // Seçilen tarih için kalan kalori ve makrolara en uyumlu 2-3 besinlik hazır öğün kombinasyonlarını deterministik olarak üretir.
    @Transactional(readOnly = true)
    public SmartComboResponse generateSmartCombos(User user, LocalDate date, int comboCount, Double targetKcalOverride) {
        LocalDate effectiveDate = date != null ? date : LocalDate.now();
        int safeCount = Math.min(5, Math.max(1, comboCount));

        double targetKcal = 2000.0;
        double targetProtein = 120.0;
        double targetCarbs = 220.0;
        double targetFat = 60.0;

        Optional<UserProfile> profileOpt = userProfileRepository.findByUserId(user.getId());
        if (profileOpt.isPresent()) {
            UserProfile p = profileOpt.get();
            targetKcal = p.getTargetKcal() != null ? p.getTargetKcal().doubleValue() : 2000.0;
            targetProtein = p.getTargetProteinGrams() != null ? p.getTargetProteinGrams() : 120.0;
            targetCarbs = p.getTargetCarbsGrams() != null ? p.getTargetCarbsGrams() : 220.0;
            targetFat = p.getTargetFatGrams() != null ? p.getTargetFatGrams() : 60.0;

            if (Boolean.TRUE.equals(p.getCalorieBankingEnabled())) {
                CalorieBankingResponse banking = calorieBankingService.calculateCalorieBanking(user, effectiveDate);
                targetKcal = banking.getEffectiveTargetKcal();
            }
        }

        double consumedKcal = 0.0, consumedProtein = 0.0, consumedCarbs = 0.0, consumedFat = 0.0;
        List<MealLog> logs = mealLogRepository.findByUserIdAndDate(user.getId(), effectiveDate);
        for (MealLog log : logs) {
            if (log.getItems() == null) continue;
            for (MealItem item : log.getItems()) {
                consumedKcal += safe(item.getCalculatedKcal());
                consumedProtein += safe(item.getCalculatedProtein());
                consumedCarbs += safe(item.getCalculatedCarbs());
                consumedFat += safe(item.getCalculatedFat());
            }
        }

        double remK = targetKcal - consumedKcal;
        double remP = Math.max(0.0, targetProtein - consumedProtein);
        double remC = Math.max(0.0, targetCarbs - consumedCarbs);
        double remF = Math.max(0.0, targetFat - consumedFat);

        // Kullanıcı belirli bir öğün kalorisi override verdiyse makroları o hedefe orantıla
        double goalK = remK;
        double goalP = remP;
        double goalC = remC;
        double goalF = remF;

        if (targetKcalOverride != null && targetKcalOverride > 0) {
            goalK = targetKcalOverride;
            if (remK > 50.0) {
                double ratio = targetKcalOverride / remK;
                goalP = round1(remP * ratio);
                goalC = round1(remC * ratio);
                goalF = round1(remF * ratio);
            } else {
                double ratio = targetKcalOverride / Math.max(targetKcal, 1.0);
                goalP = round1(targetProtein * ratio);
                goalC = round1(targetCarbs * ratio);
                goalF = round1(targetFat * ratio);
            }
        }

        SmartComboResponse response = new SmartComboResponse();
        response.setDate(effectiveDate);
        response.setRemainingTargets(new SmartComboResponse.RemainingMacrosDto(
                round1(goalK), round1(goalP), round1(goalC), round1(goalF)
        ));

        if (goalK < MIN_FEASIBLE_KCAL) {
            response.setFeasible(false);
            response.setCombos(List.of());
            response.setMessage("Kalan kalori açığınız çoklu öğün kombinasyonu oluşturmak için yeterli değil. Tekil düşük kalorili önerilere göz atabilirsiniz.");
            return response;
        }

        // Sağlık ve alerjen profili yükle
        Set<String> userAllergens = Collections.emptySet();
        Set<String> chronicConditions = Collections.emptySet();
        Optional<UserHealthProfile> healthOpt = userHealthProfileRepository.findByUserId(user.getId());
        if (healthOpt.isPresent()) {
            userAllergens = healthOpt.get().getAllergies() != null ? healthOpt.get().getAllergies() : Collections.emptySet();
            chronicConditions = healthOpt.get().getChronicConditions() != null ? healthOpt.get().getChronicConditions() : Collections.emptySet();
        }

        // Yalnızca PUBLISHED + güvenli besin havuzu
        List<Food> safeFoods = new ArrayList<>();
        for (Food f : foodRepository.findByStatusOrderByIdAsc(FoodStatus.PUBLISHED)) {
            if (!healthGuardService.isFoodHardExcluded(f, userAllergens, chronicConditions)) {
                safeFoods.add(f);
            }
        }

        // Mutfak tutarlılığına göre fonksiyonel gruplar oluştur
        List<Food> mainProteins = new ArrayList<>();
        List<Food> complexCarbs = new ArrayList<>();
        List<Food> vegYogurtSides = new ArrayList<>();
        List<Food> homeCookedDishes = new ArrayList<>();
        List<Food> homeCompanions = new ArrayList<>();
        List<Food> savoryBreakfastBases = new ArrayList<>();
        List<Food> savoryBreakfastSides = new ArrayList<>();
        List<Food> fitBowlBases = new ArrayList<>();
        List<Food> fitBowlFruits = new ArrayList<>();
        List<Food> fitBowlNuts = new ArrayList<>();

        for (Food food : safeFoods) {
            if (isExcludedCookingIngredient(food)) {
                continue;
            }
            String cat = healthGuardService.foldTurkish(food.getCategory());
            String name = healthGuardService.foldTurkish(food.getName());
            double kcal = safe(food.getKcal());
            double prot = safe(food.getProtein());
            double carb = safe(food.getCarbs());
            double fat = safe(food.getFat());
            boolean goodQuality = food.getQualityRating() == QualityRating.COK_IYI || food.getQualityRating() == QualityRating.IYI || food.getQualityRating() == QualityRating.ORTA;
            boolean isSweetOrPowder = isSweetOrDessertOrPowder(food, cat, name);

            if (!goodQuality) {
                continue;
            }

            // 1. Ana Proteinler (Et, tavuk, balık, tofu - tatlı/toz hariç, pişmiş yenilebilir ürünler)
            if (!isSweetOrPowder && !name.contains("cig") && !name.contains("çiğ")
                    && (cat.contains("et, tavuk") || (prot >= 16.0 && kcal >= 90.0 && kcal <= 320.0 && !cat.contains("kahvaltilik") && !cat.contains("meyve")))) {
                mainProteins.add(food);
            }

            // 2. Kompleks Karbonhidratlar (pişmiş tahıl, pilav, makarna, ekmek, bakliyat, patates)
            if (!isSweetOrPowder && !name.contains("cig") && !name.contains("kuru ") && !name.contains("unu")
                    && ((cat.contains("ekmek, tahil") && (name.contains("haslanmis") || name.contains("ekme") || name.contains("lavas")))
                        || name.contains("pilav") || name.contains("makarna") || name.contains("patates"))) {
                if (carb >= 14.0 && kcal <= 310.0) {
                    complexCarbs.add(food);
                }
            }

            // 3. Sebze / Salata / Yoğurt / Ayran eşlikçileri
            if (!isSweetOrPowder && kcal >= 14.0 && kcal <= 165.0
                    && (cat.contains("sebze, salata")
                        || name.contains("yogurt") || name.contains("cacik") || name.contains("ayran"))) {
                vegYogurtSides.add(food);
            }

            // 4. Türk Ev Yemekleri & Çorbalar (menemen/omlet hariç ana tencere/çorba yemekleri)
            if (cat.contains("turk ev yemekleri") && !name.contains("menemen") && !name.contains("omlet") && !name.contains("cilbir")) {
                homeCookedDishes.add(food);
            }

            // 5. Ev yemeği tamamlayıcıları (yoğurt, ayran, cacık, salata, tam tahıllı ekmek, bulgur/pilav)
            if (!isSweetOrPowder && (name.contains("yogurt") || name.contains("ayran") || name.contains("cacik")
                    || name.contains("salata") || (cat.contains("ekmek") && (name.contains("tam bugday") || name.contains("cavdar") || name.contains("eksi maya"))))) {
                homeCompanions.add(food);
            }

            // 6. Tuzlu Pratik Kahvaltılık / Hafif Öğün (yumurta, peynir, hindi füme, ton balığı, menemen, omlet, tost/wrap)
            if (!isSweetOrPowder && (name.contains("yumurta") || name.contains("omlet") || name.contains("menemen")
                    || name.contains("peynir") || name.contains("hindi fume") || name.contains("ton baligi") || name.contains("wrap") || name.contains("tost"))) {
                if (prot >= 9.0) {
                    savoryBreakfastBases.add(food);
                }
            }
            if (!isSweetOrPowder && (name.contains("tam bugday ekmegi") || name.contains("cavdar ekmegi") || name.contains("eksi mayali")
                    || name.contains("domates") || name.contains("salatalik") || name.contains("avokado") || name.contains("zeytin"))) {
                savoryBreakfastSides.add(food);
            }

            // 7. Tatlı/Sporcu Fit Kase (Yulaf, fit yoğurt, skyr, kefir, granola, müsli, cottage + Meyve + Kuruyemiş) — Tuzlu yemeklerle ASLA karışmaz!
            if (name.contains("yulaf ezmesi") || name.contains("skyr") || name.contains("sade yogurt") || (name.contains("ev yapimi") && name.contains("yogurt"))
                    || name.contains("yarim yagli yogurt") || name.contains("suzme yogurt") || name.contains("kefir")
                    || name.contains("granola") || name.contains("musli") || name.contains("cottage")) {
                fitBowlBases.add(food);
            }
            if (cat.contains("meyve") && kcal >= 28.0 && kcal <= 100.0) {
                fitBowlFruits.add(food);
            }
            if (cat.contains("meyve, kuruyemis") && (name.contains("badem") || name.contains("ceviz") || name.contains("findik")
                    || name.contains("kaju") || name.contains("chia") || name.contains("kabak cekirdegi") || name.contains("fistik ezmesi"))) {
                fitBowlNuts.add(food);
            }
        }

        // Her rolden hedef makro profiline ve besin kalitesine göre en güçlü adayları deterministik seç
        List<Food> topProteins = selectTopRoleCandidates(mainProteins, goalP, goalC, goalF, 7, true);
        List<Food> topCarbs = selectTopRoleCandidates(complexCarbs, goalP, goalC, goalF, 7, false);
        List<Food> topVegSides = selectTopRoleCandidates(vegYogurtSides, goalP, goalC, goalF, 6, false);
        List<Food> topHomeDishes = selectTopRoleCandidates(homeCookedDishes, goalP, goalC, goalF, 8, false);
        List<Food> topHomeComp = selectTopRoleCandidates(homeCompanions, goalP, goalC, goalF, 6, false);
        List<Food> topSavoryBf = selectTopRoleCandidates(savoryBreakfastBases, goalP, goalC, goalF, 6, true);
        List<Food> topSavorySide = selectTopRoleCandidates(savoryBreakfastSides, goalP, goalC, goalF, 6, false);
        List<Food> topFitBase = selectTopRoleCandidates(fitBowlBases, goalP, goalC, goalF, 6, true);
        List<Food> topFitFruit = selectTopRoleCandidates(fitBowlFruits, goalP, goalC, goalF, 5, false);
        List<Food> topFitNuts = selectTopRoleCandidates(fitBowlNuts, goalP, goalC, goalF, 5, false);

        List<EvaluatedCombo> allCandidates = new ArrayList<>();

        // Arketip 1: Yüksek Proteinli Dengeli Tabak (Protein + Kompleks Karb + Sebze/Yoğurt)
        generateThreeItemArchetype(
                allCandidates,
                "Yüksek Proteinli Dengeli Tabak",
                "HIGH_PROTEIN_PLATE",
                topProteins, new double[]{80, 240, 20},
                topCarbs, new double[]{60, 220, 20},
                topVegSides, new double[]{80, 200, 20},
                goalK, goalP, goalC, goalF, chronicConditions
        );
        // Eğer 2'li tabak (Protein + Karb veya Protein + Sebze) daha isabetliyse onu da değerlendir
        generateTwoItemArchetype(
                allCandidates,
                "Yüksek Proteinli Dengeli Tabak",
                "HIGH_PROTEIN_PLATE",
                topProteins, new double[]{80, 260, 20},
                topCarbs, new double[]{60, 240, 20},
                goalK, goalP, goalC, goalF, chronicConditions
        );

        // Arketip 2: Geleneksel Ev Yemeği Kombini (Türk Ev Yemeği + Yoğurt/Salata/Ekmek [+ opsiyonel 3. parça])
        generateTwoItemArchetype(
                allCandidates,
                "Ev Yemeği Kombini",
                "TRADITIONAL_HOME",
                topHomeDishes, new double[]{160, 340, 30},
                topHomeComp, new double[]{60, 220, 20},
                goalK, goalP, goalC, goalF, chronicConditions
        );
        generateThreeItemArchetype(
                allCandidates,
                "Ev Yemeği Kombini",
                "TRADITIONAL_HOME",
                topHomeDishes, new double[]{160, 310, 30},
                topProteins.subList(0, Math.min(4, topProteins.size())), new double[]{60, 160, 20},
                topHomeComp, new double[]{60, 180, 20},
                goalK, goalP, goalC, goalF, chronicConditions
        );

        // Arketip 3A: Pratik Tuzlu Kahvaltılık / Hafif Öğün
        generateTwoItemArchetype(
                allCandidates,
                "Pratik ve Hafif Öğün",
                "PRACTICAL_LIGHT",
                topSavoryBf, new double[]{60, 200, 20},
                topSavorySide, new double[]{40, 160, 20},
                goalK, goalP, goalC, goalF, chronicConditions
        );

        // Arketip 3B: Sporcu / Fit Kase Kombini (Yalnızca tatlı/fit öğeler kendi arasında!)
        generateThreeItemArchetype(
                allCandidates,
                "Sporcu Fit Kase Kombini",
                "PRACTICAL_FIT_BOWL",
                topFitBase, new double[]{40, 220, 20},
                topFitFruit, new double[]{80, 200, 20},
                topFitNuts, new double[]{10, 40, 10},
                goalK, goalP, goalC, goalF, chronicConditions
        );
        generateTwoItemArchetype(
                allCandidates,
                "Sporcu Fit Kase Kombini",
                "PRACTICAL_FIT_BOWL",
                topFitBase, new double[]{40, 240, 20},
                topFitFruit, new double[]{80, 220, 20},
                goalK, goalP, goalC, goalF, chronicConditions
        );

        if (allCandidates.isEmpty()) {
            response.setFeasible(false);
            response.setCombos(List.of());
            response.setMessage("Mevcut sağlık/alerjen kısıtlarınız ve kalan hedeflerinizle uyumlu çoklu kombinasyon oluşturulamadı.");
            return response;
        }

        // Deterministik sıralama: en düşük hata / en yüksek uyum yüzdesi önde
        allCandidates.sort(Comparator
                .comparingDouble((EvaluatedCombo c) -> c.objectiveCost)
                .thenComparing(Comparator.comparingInt((EvaluatedCombo c) -> c.option.getMatchPercentage()).reversed())
                .thenComparingLong(c -> c.primaryFoodId));

        // Önce kalori hedefinin ±%20 bandında kalan, farklı arketiplerden en iyi kombinasyonları seç
        List<SmartComboOptionDto> selected = new ArrayList<>();
        Set<String> usedArchetypes = new HashSet<>();
        Set<Long> usedPrimaryFoodIds = new HashSet<>();

        List<EvaluatedCombo> inBandCandidates = new ArrayList<>();
        List<EvaluatedCombo> fallbackCandidates = new ArrayList<>();
        for (EvaluatedCombo cand : allCandidates) {
            double dev = Math.abs(cand.option.getTotalKcal() - goalK) / Math.max(goalK, 1.0);
            if (goalK > 1200.0 || dev <= 0.20) {
                inBandCandidates.add(cand);
            } else {
                fallbackCandidates.add(cand);
            }
        }
        List<EvaluatedCombo> primaryPool = !inBandCandidates.isEmpty() ? inBandCandidates : allCandidates;

        for (EvaluatedCombo cand : primaryPool) {
            if (selected.size() >= safeCount) break;
            if (!usedArchetypes.contains(cand.option.getArchetype()) && !usedPrimaryFoodIds.contains(cand.primaryFoodId)) {
                selected.add(cand.option);
                usedArchetypes.add(cand.option.getArchetype());
                usedPrimaryFoodIds.add(cand.primaryFoodId);
            }
        }

        // Eksik slot kaldıysa önce in-band havuzdan farklı ana besinle tamamla
        for (EvaluatedCombo cand : primaryPool) {
            if (selected.size() >= safeCount) break;
            if (!usedPrimaryFoodIds.contains(cand.primaryFoodId)) {
                selected.add(cand.option);
                usedPrimaryFoodIds.add(cand.primaryFoodId);
            }
        }

        // Hala boş slot kaldıysa fallback havuzundan tamamla
        if (selected.size() < safeCount && !fallbackCandidates.isEmpty()) {
            for (EvaluatedCombo cand : fallbackCandidates) {
                if (selected.size() >= safeCount) break;
                if (!usedPrimaryFoodIds.contains(cand.primaryFoodId)) {
                    selected.add(cand.option);
                    usedPrimaryFoodIds.add(cand.primaryFoodId);
                }
            }
        }

        response.setFeasible(!selected.isEmpty());
        response.setCombos(selected);
        response.setMessage("Kalan " + Math.round(goalK) + " kcal ve " + Math.round(goalP)
                + "g protein ihtiyacınıza göre " + selected.size() + " farklı öğün kombinasyonu optimize edildi.");
        return response;
    }

    // 2 besinli kombinasyonlar için her besinin gerçekçi porsiyon sınırlarına sadık kalarak tam ayrık ızgara araması (Discrete Grid Search) uygular.
    private void generateTwoItemArchetype(List<EvaluatedCombo> out,
                                          String title, String archetype,
                                          List<Food> group1, double[] range1,
                                          List<Food> group2, double[] range2,
                                          double goalK, double goalP, double goalC, double goalF,
                                          Set<String> chronicConditions) {
        for (Food f1 : group1) {
            double[] effR1 = clampRangeWithPolicy(f1, range1);
            for (Food f2 : group2) {
                if (f1.getId().equals(f2.getId())) continue;
                if (hasCulinaryConflict(f1, f2)) continue;
                double[] effR2 = clampRangeWithPolicy(f2, range2);

                double bestError = Double.MAX_VALUE;
                double bestG1 = effR1[0], bestG2 = effR2[0];

                for (double g1 = effR1[0]; g1 <= effR1[1] + 0.01; g1 += effR1[2]) {
                    for (double g2 = effR2[0]; g2 <= effR2[1] + 0.01; g2 += effR2[2]) {
                        double k = (safe(f1.getKcal()) * g1 + safe(f2.getKcal()) * g2) / 100.0;
                        double p = (safe(f1.getProtein()) * g1 + safe(f2.getProtein()) * g2) / 100.0;
                        double c = (safe(f1.getCarbs()) * g1 + safe(f2.getCarbs()) * g2) / 100.0;
                        double f = (safe(f1.getFat()) * g1 + safe(f2.getFat()) * g2) / 100.0;
                        double err = computeWeightedError(k, p, c, f, goalK, goalP, goalC, goalF);
                        if (err < bestError) {
                            bestError = err;
                            bestG1 = g1;
                            bestG2 = g2;
                        }
                    }
                }

                double chronicPenalty = (healthGuardService.evaluateChronicWarnings(f1, chronicConditions).getPenaltyScore()
                        + healthGuardService.evaluateChronicWarnings(f2, chronicConditions).getPenaltyScore()) * 0.005;
                double qualityTieBreak = (10.0 - qualityRank(f1.getQualityRating()) - qualityRank(f2.getQualityRating())) * 0.008;

                SmartComboOptionDto opt = buildComboOption(
                        title, archetype, bestError,
                        List.of(f1, f2), new double[]{bestG1, bestG2},
                        goalK, goalP
                );
                out.add(new EvaluatedCombo(opt, bestError + chronicPenalty + qualityTieBreak, f1.getId()));
            }
        }
    }

    // 3 besinli kombinasyonlar için her besinin gerçekçi porsiyon sınırlarına sadık kalarak koordinat inişi (Coordinate Descent) uygular.
    private void generateThreeItemArchetype(List<EvaluatedCombo> out,
                                            String title, String archetype,
                                            List<Food> group1, double[] range1,
                                            List<Food> group2, double[] range2,
                                            List<Food> group3, double[] range3,
                                            double goalK, double goalP, double goalC, double goalF,
                                            Set<String> chronicConditions) {
        int lim1 = Math.min(5, group1.size());
        int lim2 = Math.min(5, group2.size());
        int lim3 = Math.min(4, group3.size());

        for (int i = 0; i < lim1; i++) {
            Food f1 = group1.get(i);
            double[] effR1 = clampRangeWithPolicy(f1, range1);
            for (int j = 0; j < lim2; j++) {
                Food f2 = group2.get(j);
                if (f1.getId().equals(f2.getId()) || hasCulinaryConflict(f1, f2)) continue;
                double[] effR2 = clampRangeWithPolicy(f2, range2);
                for (int m = 0; m < lim3; m++) {
                    Food f3 = group3.get(m);
                    if (f3.getId().equals(f1.getId()) || f3.getId().equals(f2.getId())) continue;
                    if (hasCulinaryConflict(f1, f3) || hasCulinaryConflict(f2, f3)) continue;
                    double[] effR3 = clampRangeWithPolicy(f3, range3);

                    // Başlangıç noktası: gerçekçi aralık ortaları
                    double g1 = snapToStep((effR1[0] + effR1[1]) / 2.0, effR1);
                    double g2 = snapToStep((effR2[0] + effR2[1]) / 2.0, effR2);
                    double g3 = snapToStep((effR3[0] + effR3[1]) / 2.0, effR3);

                    double bestError = evalTripleError(f1, g1, f2, g2, f3, g3, goalK, goalP, goalC, goalF);

                    // 3 tur deterministik Coordinate Descent
                    for (int iter = 0; iter < 3; iter++) {
                        boolean improved = false;
                        for (double cand = effR1[0]; cand <= effR1[1] + 0.01; cand += effR1[2]) {
                            double err = evalTripleError(f1, cand, f2, g2, f3, g3, goalK, goalP, goalC, goalF);
                            if (err < bestError - 1e-6) {
                                bestError = err;
                                g1 = cand;
                                improved = true;
                            }
                        }
                        for (double cand = effR2[0]; cand <= effR2[1] + 0.01; cand += effR2[2]) {
                            double err = evalTripleError(f1, g1, f2, cand, f3, g3, goalK, goalP, goalC, goalF);
                            if (err < bestError - 1e-6) {
                                bestError = err;
                                g2 = cand;
                                improved = true;
                            }
                        }
                        for (double cand = effR3[0]; cand <= effR3[1] + 0.01; cand += effR3[2]) {
                            double err = evalTripleError(f1, g1, f2, g2, f3, cand, goalK, goalP, goalC, goalF);
                            if (err < bestError - 1e-6) {
                                bestError = err;
                                g3 = cand;
                                improved = true;
                            }
                        }
                        if (!improved) break;
                    }

                    double chronicPenalty = (healthGuardService.evaluateChronicWarnings(f1, chronicConditions).getPenaltyScore()
                            + healthGuardService.evaluateChronicWarnings(f2, chronicConditions).getPenaltyScore()
                            + healthGuardService.evaluateChronicWarnings(f3, chronicConditions).getPenaltyScore()) * 0.004;
                    double qualityTieBreak = (15.0 - qualityRank(f1.getQualityRating()) - qualityRank(f2.getQualityRating()) - qualityRank(f3.getQualityRating())) * 0.006;

                    SmartComboOptionDto opt = buildComboOption(
                            title, archetype, bestError,
                            List.of(f1, f2, f3), new double[]{g1, g2, g3},
                            goalK, goalP
                    );
                    out.add(new EvaluatedCombo(opt, bestError + chronicPenalty + qualityTieBreak, f1.getId()));
                }
            }
        }
    }

    // Besinin arama aralığını FoodPortionPolicy tavanlarına sıkıca kırpar (ör. granola max 80g, fıstık ezmesi/whey max 40g).
    private double[] clampRangeWithPolicy(Food food, double[] range) {
        FoodPortionPolicy.PortionBounds bounds = FoodPortionPolicy.resolveBounds(food, healthGuardService);
        double step = bounds.maxGrams <= 40.0 ? 5.0 : Math.min(range[2], 20.0);
        double minG = Math.min(bounds.maxGrams, Math.max(bounds.minGrams, range[0]));
        double maxG = Math.max(minG, Math.min(bounds.maxGrams, range[1]));
        return new double[]{minG, maxG, step};
    }

    private double evalTripleError(Food f1, double g1, Food f2, double g2, Food f3, double g3,
                                   double goalK, double goalP, double goalC, double goalF) {
        double k = (safe(f1.getKcal()) * g1 + safe(f2.getKcal()) * g2 + safe(f3.getKcal()) * g3) / 100.0;
        double p = (safe(f1.getProtein()) * g1 + safe(f2.getProtein()) * g2 + safe(f3.getProtein()) * g3) / 100.0;
        double c = (safe(f1.getCarbs()) * g1 + safe(f2.getCarbs()) * g2 + safe(f3.getCarbs()) * g3) / 100.0;
        double f = (safe(f1.getFat()) * g1 + safe(f2.getFat()) * g2 + safe(f3.getFat()) * g3) / 100.0;
        return computeWeightedError(k, p, c, f, goalK, goalP, goalC, goalF);
    }

    // Ağırlıklı hata fonksiyonu: hedef kaloriden ±%20 dışına çıkan kombinasyonlara ek sapma cezası uygular.
    public double computeWeightedError(double k, double p, double c, double f,
                                       double goalK, double goalP, double goalC, double goalF) {
        double kcalDev = Math.abs(k - goalK) / Math.max(goalK, 1.0);
        double kcalBandPenalty = (goalK <= 1200.0 && kcalDev > 0.18) ? (kcalDev - 0.18) * 0.85 : 0.0;
        return 0.35 * kcalDev
                + kcalBandPenalty
                + 0.35 * Math.abs(p - goalP) / Math.max(goalP, 10.0)
                + 0.15 * Math.abs(c - goalC) / Math.max(goalC, 10.0)
                + 0.15 * Math.abs(f - goalF) / Math.max(goalF, 10.0);
    }

    private SmartComboOptionDto buildComboOption(String title, String archetype, double error,
                                                 List<Food> foods, double[] gramsArr,
                                                 double goalK, double goalP) {
        SmartComboOptionDto dto = new SmartComboOptionDto();
        dto.setTitle(title);
        dto.setArchetype(archetype);
        int matchPct = (int) Math.max(0, Math.min(98, Math.round((1.0 - error) * 100.0)));
        dto.setMatchPercentage(matchPct);

        double tK = 0, tP = 0, tC = 0, tF = 0, tFib = 0;
        List<SmartComboItemDto> itemDtos = new ArrayList<>();

        for (int i = 0; i < foods.size(); i++) {
            Food food = foods.get(i);
            double g = gramsArr[i];
            double mult = g / 100.0;

            double k = round1(safe(food.getKcal()) * mult);
            double p = round1(safe(food.getProtein()) * mult);
            double c = round1(safe(food.getCarbs()) * mult);
            double f = round1(safe(food.getFat()) * mult);
            double fib = round1(safe(food.getFiber()) * mult);

            tK += k; tP += p; tC += c; tF += f; tFib += fib;

            SmartComboItemDto item = new SmartComboItemDto();
            item.setFoodId(food.getId());
            item.setFoodName(food.getName());
            item.setCategory(food.getCategory());
            item.setGrams(g);
            item.setPortionType(PortionType.GRAMS);
            item.setPortionLabel(resolvePortionLabel(food, g));
            item.setKcal(k);
            item.setProtein(p);
            item.setCarbs(c);
            item.setFat(f);
            item.setFiber(fib);
            item.setQualityRating(food.getQualityRating());
            itemDtos.add(item);
        }

        dto.setTotalKcal(round1(tK));
        dto.setTotalProtein(round1(tP));
        dto.setTotalCarbs(round1(tC));
        dto.setTotalFat(round1(tF));
        dto.setTotalFiber(round1(tFib));
        dto.setItems(itemDtos);
        dto.setExplanation("Toplam " + Math.round(tK) + " kcal ve " + round1(tP) + "g protein ile kalan "
                + Math.round(goalK) + " kcal / " + Math.round(goalP) + "g protein açığını %" + matchPct + " uyumla dengeler.");
        return dto;
    }

    // Aynı kombinasyon içinde anlamsız veya çakışan eşleşmeleri (ör. iki balık veya tuzlu yemek + tatlı/whey) kesin engeller.
    private boolean hasCulinaryConflict(Food a, Food b) {
        String catA = healthGuardService.foldTurkish(a.getCategory());
        String catB = healthGuardService.foldTurkish(b.getCategory());
        String nameA = healthGuardService.foldTurkish(a.getName());
        String nameB = healthGuardService.foldTurkish(b.getName());

        boolean sweetA = isSweetOrDessertOrPowder(a, catA, nameA);
        boolean sweetB = isSweetOrDessertOrPowder(b, catB, nameB);
        boolean savoryMainA = catA.contains("et, tavuk") || catA.contains("turk ev yemekleri") || catA.contains("fast food");
        boolean savoryMainB = catB.contains("et, tavuk") || catB.contains("turk ev yemekleri") || catB.contains("fast food");

        if ((sweetA && savoryMainB) || (sweetB && savoryMainA)) {
            return true;
        }
        // Balık ile yoğurt/ayran/cacık kombinasyonundan kaçın (Türk mutfak tutarlılığı)
        boolean fishA = nameA.contains("somon") || nameA.contains("ton baligi") || nameA.contains("hamsi") || nameA.contains("levrek") || nameA.contains("cipura") || nameA.contains("palamut");
        boolean fishB = nameB.contains("somon") || nameB.contains("ton baligi") || nameB.contains("hamsi") || nameB.contains("levrek") || nameB.contains("cipura") || nameB.contains("palamut");
        boolean dairyDrinkA = nameA.contains("yogurt") || nameA.contains("ayran") || nameA.contains("cacik");
        boolean dairyDrinkB = nameB.contains("yogurt") || nameB.contains("ayran") || nameB.contains("cacik");
        if ((fishA && dairyDrinkB) || (fishB && dairyDrinkA)) {
            return true;
        }
        return false;
    }

    private boolean isSweetOrDessertOrPowder(Food food, String normCat, String normName) {
        return normCat.contains("tatli")
                || normName.contains("cikolata") || normName.contains("whey") || normName.contains("kazein")
                || normName.contains("protein tozu") || normName.contains("puding") || normName.contains("recel")
                || normName.contains("bal") || normName.contains("pekmez") || normName.contains("helva")
                || normName.contains("baklava") || normName.contains("kek") || normName.contains("kurabiye")
                || normName.contains("dondurma") || normName.contains("protein bar") || normName.contains("gofret")
                || normName.contains("biskuvi");
    }

    private boolean isExcludedCookingIngredient(Food food) {
        String name = healthGuardService.foldTurkish(food.getName());
        return safe(food.getKcal()) < 12.0
                || safe(food.getKcal()) >= 700.0
                || name.contains("salca") || name.contains("sirke") || name.contains("hardal")
                || name.contains("ketcap") || name.contains("mayonez") || name.contains("soya sosu")
                || name.contains("yagi") || name.contains("tereyag") || name.contains("margarin")
                || name.contains("nisasta") || name.contains("unu") || name.contains("kepegi");
    }

    private List<Food> selectTopRoleCandidates(List<Food> pool, double goalP, double goalC, double goalF, int maxSize, boolean prioritizeProtein) {
        List<Food> copy = new ArrayList<>(pool);
        copy.sort((a, b) -> {
            double scoreA = roleHeuristicScore(a, goalP, goalC, goalF, prioritizeProtein);
            double scoreB = roleHeuristicScore(b, goalP, goalC, goalF, prioritizeProtein);
            int cmp = Double.compare(scoreB, scoreA);
            return cmp != 0 ? cmp : Long.compare(a.getId(), b.getId());
        });
        return copy.subList(0, Math.min(maxSize, copy.size()));
    }

    private double roleHeuristicScore(Food food, double goalP, double goalC, double goalF, boolean prioritizeProtein) {
        double score = qualityRank(food.getQualityRating()) * 15.0;
        double kcal = Math.max(1.0, safe(food.getKcal()));
        double prot = safe(food.getProtein());
        double fat = safe(food.getFat());
        if (prioritizeProtein) {
            score += (prot / kcal) * 200.0;
            if (goalF <= 12.0 && fat > 12.0) {
                score -= fat * 1.5;
            }
        } else {
            score += Math.min(10.0, safe(food.getFiber()) * 1.5);
            if (goalP > 30.0) {
                score += prot * 0.6;
            }
        }
        return score;
    }

    private String resolvePortionLabel(Food food, double grams) {
        return FoodPortionPolicy.formatCleanPortionLabel(food, grams);
    }

    private double snapToStep(double value, double[] range) {
        double steps = Math.round((value - range[0]) / range[2]);
        return Math.max(range[0], Math.min(range[1], range[0] + steps * range[2]));
    }

    private int qualityRank(QualityRating rating) {
        if (rating == null) return 3;
        return switch (rating) {
            case COK_IYI -> 5;
            case IYI -> 4;
            case ORTA -> 3;
            case KOTU -> 2;
            case COK_KOTU -> 1;
        };
    }

    private double safe(Double v) {
        return v != null ? v : 0.0;
    }

    private double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private static class EvaluatedCombo {
        final SmartComboOptionDto option;
        final double objectiveCost;
        final long primaryFoodId;

        EvaluatedCombo(SmartComboOptionDto option, double objectiveCost, long primaryFoodId) {
            this.option = option;
            this.objectiveCost = objectiveCost;
            this.primaryFoodId = primaryFoodId;
        }
    }
}

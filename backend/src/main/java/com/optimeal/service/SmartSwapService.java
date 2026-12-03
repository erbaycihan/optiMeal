package com.optimeal.service;

import com.optimeal.dto.CalorieBankingResponse;
import com.optimeal.dto.DailyTotalsDto;
import com.optimeal.dto.FoodAlternativeDto;
import com.optimeal.dto.FoodInspectResponse;
import com.optimeal.entity.*;
import com.optimeal.enums.FoodStatus;
import com.optimeal.enums.Gender;
import com.optimeal.enums.Goal;
import com.optimeal.enums.QualityRating;
import com.optimeal.repository.FoodRepository;
import com.optimeal.repository.MealLogRepository;
import com.optimeal.repository.UserHealthProfileRepository;
import com.optimeal.repository.UserProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

// "Bunun Yerine Ne Yesem?" (Smart Swap) alternatif öneri algoritması ve 12 mikro besinli Ana Sayfa salt-okunur besin inceleme (inspect) servisini sunar.
@Service
public class SmartSwapService {

    private final FoodRepository foodRepository;
    private final FoodService foodService;
    private final MealLogRepository mealLogRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserHealthProfileRepository userHealthProfileRepository;
    private final CalorieBankingService calorieBankingService;
    private final HealthGuardService healthGuardService;
    private final MicronutrientReferenceHelper micronutrientReferenceHelper;

    public SmartSwapService(FoodRepository foodRepository,
                            FoodService foodService,
                            MealLogRepository mealLogRepository,
                            UserProfileRepository userProfileRepository,
                            UserHealthProfileRepository userHealthProfileRepository,
                            CalorieBankingService calorieBankingService,
                            HealthGuardService healthGuardService,
                            MicronutrientReferenceHelper micronutrientReferenceHelper) {
        this.foodRepository = foodRepository;
        this.foodService = foodService;
        this.mealLogRepository = mealLogRepository;
        this.userProfileRepository = userProfileRepository;
        this.userHealthProfileRepository = userHealthProfileRepository;
        this.calorieBankingService = calorieBankingService;
        this.healthGuardService = healthGuardService;
        this.micronutrientReferenceHelper = micronutrientReferenceHelper;
    }

    @Transactional(readOnly = true)
    public List<FoodAlternativeDto> getAlternatives(Long foodId, User optionalUser, int limit) {
        Food original = foodService.getFoodById(foodId);
        int safeLimit = Math.min(10, Math.max(1, limit));

        Goal userGoal = Goal.LOSE_WEIGHT;
        Set<String> userAllergens = Collections.emptySet();
        Set<String> chronicConditions = Collections.emptySet();

        if (optionalUser != null) {
            userGoal = userProfileRepository.findByUserId(optionalUser.getId())
                    .map(UserProfile::getGoal)
                    .orElse(Goal.LOSE_WEIGHT);
            Optional<UserHealthProfile> healthOpt = userHealthProfileRepository.findByUserId(optionalUser.getId());
            if (healthOpt.isPresent()) {
                userAllergens = healthOpt.get().getAllergies() != null ? healthOpt.get().getAllergies() : Collections.emptySet();
                chronicConditions = healthOpt.get().getChronicConditions() != null ? healthOpt.get().getChronicConditions() : Collections.emptySet();
            }
        }

        List<Food> published = foodRepository.findByStatusOrderByIdAsc(FoodStatus.PUBLISHED);
        CulinaryRole origRole = classifyCulinaryRole(original);
        String origCatNorm = healthGuardService.foldTurkish(original.getCategory());

        List<ScoredSwap> sameCategoryCandidates = new ArrayList<>();
        List<ScoredSwap> crossCategoryCandidates = new ArrayList<>();

        for (Food cand : published) {
            if (cand.getId().equals(original.getId())) {
                continue;
            }
            if (healthGuardService.isFoodHardExcluded(cand, userAllergens, chronicConditions)) {
                continue;
            }
            CulinaryRole candRole = classifyCulinaryRole(cand);
            if (!isRoleSwapCompatible(origRole, candRole)) {
                continue;
            }
            if (origRole != CulinaryRole.BEVERAGE && safe(original.getKcal()) >= 40.0 && safe(cand.getKcal()) < 12.0) {
                continue;
            }

            boolean sameCat = origCatNorm.equals(healthGuardService.foldTurkish(cand.getCategory()));
            ScoredSwap evaluated = evaluateSwapCandidate(original, cand, userGoal, chronicConditions, sameCat);
            if (evaluated == null) {
                continue;
            }

            if (sameCat) {
                sameCategoryCandidates.add(evaluated);
            } else {
                crossCategoryCandidates.add(evaluated);
            }
        }

        Comparator<ScoredSwap> comparator = Comparator
                .comparingInt((ScoredSwap s) -> s.score).reversed()
                .thenComparing(Comparator.comparingDouble((ScoredSwap s) -> s.rawAdvantage).reversed())
                .thenComparingLong(s -> s.foodId);

        sameCategoryCandidates.sort(comparator);
        crossCategoryCandidates.sort(comparator);

        List<FoodAlternativeDto> result = new ArrayList<>();
        for (ScoredSwap s : sameCategoryCandidates) {
            if (result.size() >= safeLimit) break;
            result.add(s.dto);
        }
        if (result.size() < safeLimit) {
            for (ScoredSwap s : crossCategoryCandidates) {
                if (result.size() >= safeLimit) break;
                result.add(s.dto);
            }
        }

        return result;
    }

    // Ana sayfadan öğün eklemeden salt-okunur besin inceleme: gramaj ölçekleme, 12 mikro besin RDA analizi, alerjen/kronik uyarı, günlük hedef etkisi ve en iyi 3 Smart Swap alternatifi.
    @Transactional(readOnly = true)
    public FoodInspectResponse inspectFood(Long foodId, Double grams, LocalDate date, User optionalUser) {
        Food food = foodService.getFoodById(foodId);
        double safeGrams = (grams != null && grams >= 1.0) ? Math.min(grams, 5000.0) : 100.0;
        LocalDate effectiveDate = date != null ? date : LocalDate.now();
        double mult = safeGrams / 100.0;

        double scaledKcal = round1(safe(food.getKcal()) * mult);
        double scaledProtein = round1(safe(food.getProtein()) * mult);
        double scaledCarbs = round1(safe(food.getCarbs()) * mult);
        double scaledFat = round1(safe(food.getFat()) * mult);
        double scaledFiber = round1(safe(food.getFiber()) * mult);

        double scaledVitA = round1(safe(food.getVitaminA()) * mult);
        double scaledVitC = round1(safe(food.getVitaminC()) * mult);
        double scaledVitD = round1(safe(food.getVitaminD()) * mult);
        double scaledVitE = round1(safe(food.getVitaminE()) * mult);
        double scaledVitB12 = round1(safe(food.getVitaminB12()) * mult);
        double scaledFolate = round1(safe(food.getFolate()) * mult);
        double scaledCalcium = round1(safe(food.getCalcium()) * mult);
        double scaledIron = round1(safe(food.getIron()) * mult);
        double scaledMagnesium = round1(safe(food.getMagnesium()) * mult);
        double scaledPotassium = round1(safe(food.getPotassium()) * mult);
        double scaledZinc = round1(safe(food.getZinc()) * mult);
        double scaledSodium = round1(safe(food.getSodium()) * mult);

        FoodInspectResponse response = new FoodInspectResponse();
        response.setFood(food);
        response.setGrams(round1(safeGrams));
        response.setScaledKcal(scaledKcal);
        response.setScaledProtein(scaledProtein);
        response.setScaledCarbs(scaledCarbs);
        response.setScaledFat(scaledFat);
        response.setScaledFiber(scaledFiber);

        response.setScaledVitaminA(scaledVitA);
        response.setScaledVitaminC(scaledVitC);
        response.setScaledVitaminD(scaledVitD);
        response.setScaledVitaminE(scaledVitE);
        response.setScaledVitaminB12(scaledVitB12);
        response.setScaledFolate(scaledFolate);
        response.setScaledCalcium(scaledCalcium);
        response.setScaledIron(scaledIron);
        response.setScaledMagnesium(scaledMagnesium);
        response.setScaledPotassium(scaledPotassium);
        response.setScaledZinc(scaledZinc);
        response.setScaledSodium(scaledSodium);

        Gender gender = Gender.MALE;
        double targetFiber = 28.0;
        Optional<UserProfile> profileOpt = optionalUser != null
                ? userProfileRepository.findByUserId(optionalUser.getId())
                : Optional.empty();
        if (profileOpt.isPresent()) {
            UserProfile p = profileOpt.get();
            if (p.getGender() != null) {
                gender = p.getGender();
            }
            if (p.getTargetFiberGrams() != null && p.getTargetFiberGrams() > 0) {
                targetFiber = p.getTargetFiberGrams();
            }
        }

        DailyTotalsDto scaledAmounts = new DailyTotalsDto();
        scaledAmounts.setFiber(scaledFiber);
        scaledAmounts.setVitaminA(scaledVitA);
        scaledAmounts.setVitaminC(scaledVitC);
        scaledAmounts.setVitaminD(scaledVitD);
        scaledAmounts.setVitaminE(scaledVitE);
        scaledAmounts.setVitaminB12(scaledVitB12);
        scaledAmounts.setFolate(scaledFolate);
        scaledAmounts.setCalcium(scaledCalcium);
        scaledAmounts.setIron(scaledIron);
        scaledAmounts.setMagnesium(scaledMagnesium);
        scaledAmounts.setPotassium(scaledPotassium);
        scaledAmounts.setZinc(scaledZinc);
        scaledAmounts.setSodium(scaledSodium);

        DailyTotalsDto rdaTargets = new DailyTotalsDto();
        micronutrientReferenceHelper.populateRdaTargets(rdaTargets, gender, targetFiber);
        response.setMicronutrientRdaTargets(rdaTargets);
        response.setMicronutrientRdaPercentages(micronutrientReferenceHelper.computeRdaPercentages(scaledAmounts, rdaTargets));
        response.setMicronutrients(micronutrientReferenceHelper.buildSummaryList(scaledAmounts, rdaTargets));

        response.setAlternatives(getAlternatives(foodId, optionalUser, 3));

        if (optionalUser != null) {
            response.setAuthenticated(true);

            Set<String> allergies = Collections.emptySet();
            Set<String> chronicConditions = Collections.emptySet();
            Optional<UserHealthProfile> healthOpt = userHealthProfileRepository.findByUserId(optionalUser.getId());
            if (healthOpt.isPresent()) {
                allergies = healthOpt.get().getAllergies() != null ? healthOpt.get().getAllergies() : Collections.emptySet();
                chronicConditions = healthOpt.get().getChronicConditions() != null ? healthOpt.get().getChronicConditions() : Collections.emptySet();
            }

            List<String> matchedAllergens = healthGuardService.findMatchingAllergens(food, allergies);
            HealthGuardService.ChronicEvaluationResult chronicEval = healthGuardService.evaluateChronicWarnings(food, chronicConditions);

            response.setAllergenMatches(matchedAllergens);
            response.setChronicWarnings(chronicEval.getWarnings());
            response.setIsSafeForUser(matchedAllergens.isEmpty() && !chronicEval.isHardExcluded());

            double targetKcal = 2000.0;
            double targetProtein = 120.0;
            double targetCarbs = 220.0;
            double targetFat = 60.0;

            if (profileOpt.isPresent()) {
                UserProfile p = profileOpt.get();
                targetKcal = p.getTargetKcal() != null ? p.getTargetKcal().doubleValue() : 2000.0;
                targetProtein = p.getTargetProteinGrams() != null ? p.getTargetProteinGrams() : 120.0;
                targetCarbs = p.getTargetCarbsGrams() != null ? p.getTargetCarbsGrams() : 220.0;
                targetFat = p.getTargetFatGrams() != null ? p.getTargetFatGrams() : 60.0;

                if (Boolean.TRUE.equals(p.getCalorieBankingEnabled())) {
                    CalorieBankingResponse banking = calorieBankingService.calculateCalorieBanking(optionalUser, effectiveDate);
                    targetKcal = banking.getEffectiveTargetKcal();
                }
            }

            double consumedKcal = 0.0;
            for (MealLog log : mealLogRepository.findByUserIdAndDate(optionalUser.getId(), effectiveDate)) {
                if (log.getItems() == null) continue;
                for (MealItem item : log.getItems()) {
                    consumedKcal += safe(item.getCalculatedKcal());
                }
            }
            double remainingKcal = targetKcal - consumedKcal;

            response.setPercentOfDailyKcal(targetKcal > 0 ? round1((scaledKcal / targetKcal) * 100.0) : 0.0);
            if (remainingKcal > 0) {
                response.setPercentOfRemainingKcal(round1((scaledKcal / remainingKcal) * 100.0));
            } else {
                response.setPercentOfRemainingKcal(scaledKcal > 0 ? 100.0 : 0.0);
            }
            response.setPercentOfDailyProtein(targetProtein > 0 ? round1((scaledProtein / targetProtein) * 100.0) : 0.0);
            response.setPercentOfDailyCarbs(targetCarbs > 0 ? round1((scaledCarbs / targetCarbs) * 100.0) : 0.0);
            response.setPercentOfDailyFat(targetFat > 0 ? round1((scaledFat / targetFat) * 100.0) : 0.0);
        } else {
            response.setAuthenticated(false);
        }

        return response;
    }

    private ScoredSwap evaluateSwapCandidate(Food orig, Food cand, Goal goal, Set<String> chronicConditions, boolean sameCat) {
        double oKcal = safe(orig.getKcal()), cKcal = safe(cand.getKcal());
        double oProt = safe(orig.getProtein()), cProt = safe(cand.getProtein());
        double oCarb = safe(orig.getCarbs()), cCarb = safe(cand.getCarbs());
        double oFat = safe(orig.getFat()), cFat = safe(cand.getFat());
        double oFib = safe(orig.getFiber()), cFib = safe(cand.getFiber());

        double kcalDiff = round1(cKcal - oKcal);
        double protDiff = round1(cProt - oProt);
        double carbDiff = round1(cCarb - oCarb);
        double fatDiff = round1(cFat - oFat);
        double fibDiff = round1(cFib - oFib);

        int origQual = qualityRank(orig.getQualityRating());
        int candQual = qualityRank(cand.getQualityRating());
        int qualDiff = candQual - origQual;

        if (candQual < origQual - 1 || candQual <= 1) {
            return null;
        }

        double oProtDensity = oKcal > 10.0 ? (oProt / oKcal) * 100.0 : 0.0;
        double cProtDensity = cKcal > 10.0 ? (cProt / cKcal) * 100.0 : 0.0;
        double protDensityDiff = cProtDensity - oProtDensity;

        HealthGuardService.ChronicEvaluationResult chronic = healthGuardService.evaluateChronicWarnings(cand, chronicConditions);

        double advantage;
        if (goal == Goal.GAIN_WEIGHT) {
            boolean hasConcreteAdvantage = protDiff >= 2.0 || qualDiff > 0 || (fibDiff >= 1.5 && cProt >= oProt - 1.0);
            if (!hasConcreteAdvantage) {
                return null;
            }
            advantage = (protDiff * 2.4)
                    + (qualDiff * 14.0)
                    + (Math.max(0.0, fibDiff) * 3.0)
                    + (protDensityDiff * 1.4)
                    + (sameCat ? 8.0 : 0.0)
                    - chronic.getPenaltyScore();
        } else {
            boolean hasConcreteAdvantage = kcalDiff <= -15.0 || protDensityDiff >= 2.5 || (qualDiff > 0 && kcalDiff <= 10.0) || (fibDiff >= 2.0 && kcalDiff <= 15.0);
            if (!hasConcreteAdvantage) {
                return null;
            }
            if (kcalDiff > 35.0 && protDiff < 6.0) {
                return null;
            }
            double kcalReductionBonus = kcalDiff < 0 ? Math.min(35.0, (-kcalDiff) * 0.22) : Math.max(-20.0, -kcalDiff * 0.25);
            double fatReductionBonus = fatDiff < 0 ? Math.min(12.0, (-fatDiff) * 0.7) : 0.0;
            advantage = kcalReductionBonus
                    + Math.max(-8.0, Math.min(24.0, protDensityDiff * 2.2))
                    + Math.max(-4.0, Math.min(14.0, fibDiff * 2.8))
                    + (qualDiff * 12.0)
                    + fatReductionBonus
                    + (sameCat ? 8.0 : 0.0)
                    - chronic.getPenaltyScore();
        }

        if (advantage <= 4.0) {
            return null;
        }

        int swapScore = (int) Math.max(50, Math.min(99, Math.round(52.0 + advantage * 0.65)));

        FoodAlternativeDto dto = FoodAlternativeDto.fromFood(cand);
        dto.setSwapScore(swapScore);
        dto.setKcalDiffPer100(kcalDiff);
        dto.setProteinDiffPer100(protDiff);
        dto.setCarbsDiffPer100(carbDiff);
        dto.setFatDiffPer100(fatDiff);
        dto.setFiberDiffPer100(fibDiff);
        dto.setSwapReason(buildSwapReason(kcalDiff, protDiff, fatDiff, fibDiff, qualDiff));

        return new ScoredSwap(dto, swapScore, advantage, cand.getId());
    }

    private String buildSwapReason(double kcalDiff, double protDiff, double fatDiff, double fibDiff, int qualDiff) {
        List<String> highlights = new ArrayList<>();
        if (kcalDiff <= -10.0) {
            highlights.add(Math.round(Math.abs(kcalDiff)) + " kcal daha hafif");
        }
        if (protDiff >= 2.0) {
            highlights.add("+" + round1(protDiff) + "g daha fazla protein");
        }
        if (fibDiff >= 1.2) {
            highlights.add("+" + round1(fibDiff) + "g daha fazla lif");
        }
        if (fatDiff <= -3.0 && highlights.size() < 3) {
            highlights.add(round1(Math.abs(fatDiff)) + "g daha az yağ");
        }
        if (qualDiff > 0 && highlights.size() < 3) {
            highlights.add("daha yüksek besin kalitesi");
        }

        if (highlights.isEmpty()) {
            return "100g başına daha dengeli makro profili sunar.";
        }
        return "100g başına " + String.join(", ", highlights) + " sunar.";
    }

    private enum CulinaryRole {
        BEVERAGE,
        OIL_CONDIMENT,
        POWDER_SUPPLEMENT,
        SWEET_SNACK,
        FRUIT_NUT,
        SAVORY_MEAL
    }

    private CulinaryRole classifyCulinaryRole(Food food) {
        String cat = healthGuardService.foldTurkish(food.getCategory());
        String name = healthGuardService.foldTurkish(food.getName());
        if (isBeverage(food)) {
            return CulinaryRole.BEVERAGE;
        }
        if (isCookingOil(food) || name.contains("salca") || name.contains("sirke") || name.contains("hardal")
                || name.contains("ketcap") || name.contains("mayonez") || name.contains("sos")
                || name.contains("tatlandirici") || name.contains("stevia") || name.contains("tuz")) {
            return CulinaryRole.OIL_CONDIMENT;
        }
        if (name.contains("whey") || name.contains("kazein") || name.contains("protein tozu")
                || name.contains("kolajen") || name.contains("kreatin") || name.contains("bcaa")
                || name.contains("tozu")) {
            return CulinaryRole.POWDER_SUPPLEMENT;
        }
        if (cat.contains("atistirmalik") || cat.contains("tatli")
                || name.contains("cikolata") || name.contains("gofret") || name.contains("biskuvi")
                || name.contains("baklava") || name.contains("kek") || name.contains("pasta")
                || name.contains("dondurma") || name.contains("kurabiye") || name.contains("protein bar")
                || name.contains("cips")) {
            return CulinaryRole.SWEET_SNACK;
        }
        if (cat.contains("meyve, kuruyemis")) {
            return CulinaryRole.FRUIT_NUT;
        }
        return CulinaryRole.SAVORY_MEAL;
    }

    private boolean isRoleSwapCompatible(CulinaryRole orig, CulinaryRole cand) {
        if (orig == cand) {
            return true;
        }
        if (orig == CulinaryRole.SWEET_SNACK && cand == CulinaryRole.FRUIT_NUT) {
            return true;
        }
        return false;
    }

    private boolean isBeverage(Food food) {
        String cat = healthGuardService.foldTurkish(food.getCategory());
        String name = healthGuardService.foldTurkish(food.getName());
        return cat.contains("icecek") || name.contains("sutu") || name.contains("sut ") || name.endsWith("sut")
                || name.contains("ayran") || name.contains("kefir") || name.contains("suyu")
                || name.contains("kahve") || name.contains("cay") || name.contains("soda")
                || name.contains("limonata") || name.equals("su") || name.startsWith("su ");
    }

    private boolean isCookingOil(Food food) {
        String name = healthGuardService.foldTurkish(food.getName());
        return safe(food.getKcal()) >= 550.0 && safe(food.getProtein()) < 3.0 && safe(food.getCarbs()) < 5.0
                && (safe(food.getKcal()) >= 720.0
                || name.contains("yagi") || name.contains("tereyag") || name.contains("margarin")
                || name.contains("sade yag") || name.contains("ghee"));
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

    private static class ScoredSwap {
        final FoodAlternativeDto dto;
        final int score;
        final double rawAdvantage;
        final long foodId;

        ScoredSwap(FoodAlternativeDto dto, int score, double rawAdvantage, long foodId) {
            this.dto = dto;
            this.score = score;
            this.rawAdvantage = rawAdvantage;
            this.foodId = foodId;
        }
    }
}

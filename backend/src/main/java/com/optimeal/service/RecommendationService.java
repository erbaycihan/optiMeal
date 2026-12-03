package com.optimeal.service;

import com.optimeal.dto.CalorieBankingResponse;
import com.optimeal.dto.DailyRecommendationResponse;
import com.optimeal.dto.RecommendedFoodDto;
import com.optimeal.entity.*;
import com.optimeal.enums.FoodStatus;
import com.optimeal.enums.QualityRating;
import com.optimeal.repository.FoodRepository;
import com.optimeal.repository.MealLogRepository;
import com.optimeal.repository.UserHealthProfileRepository;
import com.optimeal.repository.UserProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

// Kullanıcının o günkü kalan kalori, makro ve lif açıklarına göre Kosinüs Benzerliği + Taşma Cezası + Sağlık Koruması ile deterministik öneriler üreten akıllı öneri motorudur.
@Service
public class RecommendationService {

    private static final double DEFAULT_TARGET_KCAL = 2000.0;
    private static final double DEFAULT_TARGET_PROTEIN = 120.0;
    private static final double DEFAULT_TARGET_CARBS = 220.0;
    private static final double DEFAULT_TARGET_FAT = 60.0;
    private static final double DEFAULT_TARGET_FIBER = 28.0;

    private final FoodRepository foodRepository;
    private final MealLogRepository mealLogRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserHealthProfileRepository userHealthProfileRepository;
    private final CalorieBankingService calorieBankingService;
    private final HealthGuardService healthGuardService;

    public RecommendationService(FoodRepository foodRepository,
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

    // Geriye dönük uyumlu GET /api/foods/recommended ucu için yalnızca öneri listesini döndürür (kategori kilidi olmadan makro açığına göre).
    @Transactional(readOnly = true)
    public List<RecommendedFoodDto> getRecommendedFoodList(User optionalUser, LocalDate date, int limit) {
        return getDailyRecommendations(optionalUser, date, limit).getItems();
    }

    // Seçilen tarih için kalan makro/kalori açıklarını, baskın ihtiyacı ve Kosinüs Benzerliği ile sıralanmış öneri listesini döndürür.
    @Transactional(readOnly = true)
    public DailyRecommendationResponse getDailyRecommendations(User optionalUser, LocalDate date, int limit) {
        LocalDate effectiveDate = date != null ? date : LocalDate.now();
        int safeLimit = Math.min(50, Math.max(1, limit));

        // 1. Hedef ve tüketim özetini hesapla
        double targetKcal = DEFAULT_TARGET_KCAL;
        double targetProtein = DEFAULT_TARGET_PROTEIN;
        double targetCarbs = DEFAULT_TARGET_CARBS;
        double targetFat = DEFAULT_TARGET_FAT;
        double targetFiber = DEFAULT_TARGET_FIBER;

        Set<String> userAllergens = Collections.emptySet();
        Set<String> chronicConditions = Collections.emptySet();

        double consumedKcal = 0.0;
        double consumedProtein = 0.0;
        double consumedCarbs = 0.0;
        double consumedFat = 0.0;
        double consumedFiber = 0.0;

        if (optionalUser != null) {
            Optional<UserProfile> profileOpt = userProfileRepository.findByUserId(optionalUser.getId());
            if (profileOpt.isPresent()) {
                UserProfile p = profileOpt.get();
                targetKcal = p.getTargetKcal() != null ? p.getTargetKcal().doubleValue() : DEFAULT_TARGET_KCAL;
                targetProtein = p.getTargetProteinGrams() != null ? p.getTargetProteinGrams() : DEFAULT_TARGET_PROTEIN;
                targetCarbs = p.getTargetCarbsGrams() != null ? p.getTargetCarbsGrams() : DEFAULT_TARGET_CARBS;
                targetFat = p.getTargetFatGrams() != null ? p.getTargetFatGrams() : DEFAULT_TARGET_FAT;
                targetFiber = p.getTargetFiberGrams() != null ? p.getTargetFiberGrams() : DEFAULT_TARGET_FIBER;

                if (Boolean.TRUE.equals(p.getCalorieBankingEnabled())) {
                    CalorieBankingResponse banking = calorieBankingService.calculateCalorieBanking(optionalUser, effectiveDate);
                    targetKcal = banking.getEffectiveTargetKcal();
                }
            }

            Optional<UserHealthProfile> healthOpt = userHealthProfileRepository.findByUserId(optionalUser.getId());
            if (healthOpt.isPresent()) {
                userAllergens = healthOpt.get().getAllergies() != null ? healthOpt.get().getAllergies() : Collections.emptySet();
                chronicConditions = healthOpt.get().getChronicConditions() != null ? healthOpt.get().getChronicConditions() : Collections.emptySet();
            }

            List<MealLog> logs = mealLogRepository.findByUserIdAndDate(optionalUser.getId(), effectiveDate);
            for (MealLog log : logs) {
                if (log.getItems() == null) continue;
                for (MealItem item : log.getItems()) {
                    consumedKcal += safe(item.getCalculatedKcal());
                    consumedProtein += safe(item.getCalculatedProtein());
                    consumedCarbs += safe(item.getCalculatedCarbs());
                    consumedFat += safe(item.getCalculatedFat());
                    consumedFiber += safe(item.getCalculatedFiber());
                }
            }
        }

        double deltaK = round1(targetKcal - consumedKcal);
        double deltaP = round1(targetProtein - consumedProtein);
        double deltaC = round1(targetCarbs - consumedCarbs);
        double deltaF = round1(targetFat - consumedFat);
        double deltaFib = round1(targetFiber - consumedFiber);

        String dominantNeed = determineDominantNeed(deltaK, deltaP, deltaC, deltaF, deltaFib, targetProtein, targetCarbs, targetFat);

        // 2. Yalnızca PUBLISHED besinleri getir ve HealthGuardService ile sert alerjen/çölyak/laktoz elemesi uygula
        List<Food> publishedFoods = foodRepository.findByStatusOrderByIdAsc(FoodStatus.PUBLISHED);
        List<ScoredCandidate> scored = new ArrayList<>();

        if (deltaK <= 50.0) {
            // Durum B — Hedef tamamlandı veya aşıldı: yalnızca çok düşük kalorili/kalorisiz (<= 45 kcal/100g) seçenekler
            for (Food food : publishedFoods) {
                if (healthGuardService.isFoodHardExcluded(food, userAllergens, chronicConditions)) {
                    continue;
                }
                double kcal100 = safe(food.getKcal());
                if (kcal100 > 45.0) {
                    continue;
                }

                HealthGuardService.ChronicEvaluationResult chronic = healthGuardService.evaluateChronicWarnings(food, chronicConditions);
                double suggestedGrams = chooseLightFoodGrams(food);
                double mult = suggestedGrams / 100.0;

                double score = 70.0 + ((45.0 - kcal100) * 0.30) + qualityBonusLight(food.getQualityRating()) - chronic.getPenaltyScore();
                if (deltaFib > 3.0 && safe(food.getFiber()) >= 1.5) {
                    score += Math.min(6.0, safe(food.getFiber()) * 1.5);
                }
                int finalScore = clampScore(score);

                RecommendedFoodDto dto = buildRecommendedDto(food, finalScore, suggestedGrams, chronic.getWarnings());
                dto.setRecommendationReason(buildGoalReachedReason(food, suggestedGrams, dto.getSuggestedKcal(), deltaK, deltaFib));
                scored.add(new ScoredCandidate(dto, finalScore, score, 1.0, qualityRank(food.getQualityRating()), food.getId()));
            }
        } else {
            // Durum A — Normal açık (deltaK > 50): Kosinüs Benzerliği + Gerçekçi Porsiyon Politikası + Taşma Cezası
            double tP = 4.0 * Math.max(deltaP, 0.0);
            double tC = 4.0 * Math.max(deltaC, 0.0);
            double tF = 9.0 * Math.max(deltaF, 0.0);
            double normT = Math.sqrt(tP * tP + tC * tC + tF * tF);
            if (normT < 1.0) {
                tP = 4.0 * targetProtein;
                tC = 4.0 * targetCarbs;
                tF = 9.0 * targetFat;
                normT = Math.sqrt(tP * tP + tC * tC + tF * tF);
            }
            double fatDominanceShare = normT > 0 ? tF / (tP + tC + tF) : 0.0;

            for (Food food : publishedFoods) {
                if (healthGuardService.isFoodHardExcluded(food, userAllergens, chronicConditions)) {
                    continue;
                }

                double kcal100 = safe(food.getKcal());
                double p100 = safe(food.getProtein());
                double c100 = safe(food.getCarbs());
                double f100 = safe(food.getFat());
                double fib100 = safe(food.getFiber());

                double vP = 4.0 * p100;
                double vC = 4.0 * c100;
                double vF = 9.0 * f100;
                double normF = Math.sqrt(vP * vP + vC * vC + vF * vF);

                // Kalorisiz su/çay gibi makro kapatmayan ürünleri normal açık modunda öne çıkarma
                if (kcal100 < 15.0 || normF < 1.0) {
                    continue;
                }

                double cosineSim = (tP * vP + tC * vC + tF * vF) / (normT * normF);
                FoodPortionPolicy.PortionBounds bounds = FoodPortionPolicy.resolveBounds(food, healthGuardService);
                double suggestedGrams = computeSmartGrams(food, deltaK, bounds);
                double mult = suggestedGrams / 100.0;

                double sKcal = kcal100 * mult;
                double sProt = p100 * mult;
                double sCarb = c100 * mult;
                double sFat = f100 * mult;

                // Taşma cezaları (Overflow Penalty)
                double overflowPenalty = 0.0;
                if (deltaF <= 2.0 && sFat > 8.0) {
                    overflowPenalty += 26.0 + (sFat - 8.0) * 2.0;
                } else if (deltaF <= 6.0 && sFat > 10.0) {
                    overflowPenalty += 14.0 + (sFat - 10.0) * 1.5;
                } else if (deltaF > 6.0 && sFat > deltaF * 1.2) {
                    overflowPenalty += 10.0 + (sFat - deltaF) * 1.2;
                }

                if (deltaC <= 5.0 && sCarb > 15.0) {
                    overflowPenalty += 22.0 + (sCarb - 15.0) * 0.9;
                } else if (deltaC > 5.0 && sCarb > deltaC * 1.2) {
                    overflowPenalty += 10.0 + (sCarb - deltaC) * 0.6;
                }

                if (sKcal > deltaK + 5.0) {
                    overflowPenalty += 16.0 + ((sKcal - deltaK) / Math.max(deltaK, 100.0)) * 28.0;
                }

                // Saf yemeklik yağlar yalnızca saf yağ açığı çok baskın değilse geri plana alınır
                double pureOilPenalty = (kcal100 >= 720.0 && p100 < 2.0 && c100 < 2.0 && fatDominanceShare < 0.75) ? 30.0 : 0.0;

                // Ölçek-duyarlı makro ve kalori açığı kapatma bonusu (0-18 puan)
                double coverageBonus = 0.0;
                double totalTargetMacroKcal = Math.max(1.0, tP + tC + tF);
                double kcalRef = Math.min(480.0, Math.max(deltaK * 0.35, 140.0));
                double kcalCoverage = Math.min(1.0, sKcal / kcalRef);
                if ("PROTEIN".equals(dominantNeed)) {
                    double protFill = Math.min(1.0, sProt / Math.min(52.0, Math.max(deltaP * 0.40, 22.0)));
                    double densityBonus = p100 >= 15.0 ? 4.0 : (p100 < 10.0 ? -6.0 : 0.0);
                    coverageBonus = (protFill * 15.0) + (kcalCoverage * 3.0) + densityBonus;
                } else if ("CARBS".equals(dominantNeed)) {
                    double carbFill = Math.min(1.0, sCarb / Math.min(55.0, Math.max(deltaC * 0.35, 22.0)));
                    coverageBonus = (carbFill * 13.0) + (kcalCoverage * 5.0);
                } else if ("FAT".equals(dominantNeed)) {
                    double fatFill = Math.min(1.0, sFat / Math.min(18.0, Math.max(deltaF * 0.40, 8.0)));
                    coverageBonus = (fatFill * 13.0) + (kcalCoverage * 5.0);
                } else {
                    double pShare = tP / totalTargetMacroKcal;
                    double cShare = tC / totalTargetMacroKcal;
                    double fShare = tF / totalTargetMacroKcal;
                    double macroFill = Math.min(1.0, sProt / Math.min(40.0, Math.max(deltaP * 0.30, 18.0))) * pShare
                            + Math.min(1.0, sCarb / Math.min(55.0, Math.max(deltaC * 0.30, 22.0))) * cShare
                            + Math.min(1.0, sFat / Math.min(18.0, Math.max(deltaF * 0.30, 10.0))) * fShare;
                    coverageBonus = (macroFill * 12.0) + (kcalCoverage * 5.0);
                }

                // Lif bonusu
                double maxFiberBonus = "PROTEIN".equals(dominantNeed) ? 2.5 : 4.5;
                double fiberBonus = (deltaFib > 5.0 && fib100 >= 2.5) ? Math.min(maxFiberBonus, fib100 * 0.65) : 0.0;

                // Tam gıda önceliği ve paketli atıştırmalık dengesi (kalan kalori yüksekken tam öğün gıdalar öne çıkar)
                double mealContextAdj = 0.0;
                if (deltaK > 600.0) {
                    if (bounds.isWholeFoodMeal) {
                        mealContextAdj += 4.5;
                    }
                    if (bounds.isPackagedSnackOrBar) {
                        mealContextAdj -= 11.5;
                    }
                }

                // Kalite puanı ve kronik durum cezası
                double qualityAdj = qualityBonusNormal(food.getQualityRating());
                HealthGuardService.ChronicEvaluationResult chronic = healthGuardService.evaluateChronicWarnings(food, chronicConditions);

                double sharpenedCosine = Math.pow(Math.max(0.0, cosineSim), 1.35);
                double rawScore = (sharpenedCosine * 54.0)
                        + coverageBonus
                        + qualityAdj
                        + fiberBonus
                        + mealContextAdj
                        - overflowPenalty
                        - pureOilPenalty
                        - chronic.getPenaltyScore();
                int finalScore = clampScore(rawScore);

                RecommendedFoodDto dto = buildRecommendedDto(food, finalScore, suggestedGrams, chronic.getWarnings());
                dto.setRecommendationReason(buildNormalReason(food, dto, deltaK, deltaP, deltaC, deltaF, deltaFib, dominantNeed));
                scored.add(new ScoredCandidate(dto, finalScore, rawScore, cosineSim, qualityRank(food.getQualityRating()), food.getId()));
            }
        }

        // Deterministik sıralama (rawScore DESC -> cosine DESC -> quality DESC -> id ASC)
        scored.sort(Comparator
                .comparingDouble((ScoredCandidate c) -> c.rawScore).reversed()
                .thenComparing(Comparator.comparingDouble((ScoredCandidate c) -> c.cosine).reversed())
                .thenComparing(Comparator.comparingInt((ScoredCandidate c) -> c.qualityRank).reversed())
                .thenComparingLong(c -> c.foodId));

        List<RecommendedFoodDto> topItems = new ArrayList<>();
        for (int i = 0; i < Math.min(safeLimit, scored.size()); i++) {
            topItems.add(scored.get(i).dto);
        }

        DailyRecommendationResponse response = new DailyRecommendationResponse();
        response.setDate(effectiveDate);
        response.setEffectiveTargetKcal((int) Math.round(targetKcal));
        response.setRemainingKcal(deltaK);
        response.setRemainingProtein(deltaP);
        response.setRemainingCarbs(deltaC);
        response.setRemainingFat(deltaF);
        response.setRemainingFiber(deltaFib);
        response.setDominantNeed(dominantNeed);
        response.setStatusMessage(buildStatusMessage(deltaK, deltaP, deltaC, deltaF, deltaFib, dominantNeed));
        response.setItems(topItems);
        return response;
    }

    // Besinin doğal porsiyonu, kategori üst sınırı ve tek besin kalori tavanına (min(remainingKcal*0.40, 520)) göre gerçekçi gramajını hesaplar.
    private double computeSmartGrams(Food food, double deltaK, FoodPortionPolicy.PortionBounds bounds) {
        double kcal100 = Math.max(1.0, safe(food.getKcal()));
        double minGrams = bounds.minGrams;
        double maxGrams = bounds.maxGrams;
        double naturalGrams = bounds.naturalGrams;

        // Tek besin kalori tavanı: min(remainingKcal * 0.40, 520)
        double singleFoodKcalCap = Math.min(deltaK * 0.40, 520.0);
        double naturalKcal = (naturalGrams / 100.0) * kcal100;

        double chosenGrams;
        if (naturalKcal > singleFoodKcalCap) {
            // 1 adet doğal porsiyon tavanın üstündeyse asla 2-4 katına çıkarma; kalan kalori izin veriyorsa 1 doğal porsiyonu koru
            if (naturalKcal <= deltaK) {
                chosenGrams = naturalGrams;
            } else {
                double fitRemaining = Math.floor(((deltaK * 100.0) / kcal100) / 10.0) * 10.0;
                chosenGrams = Math.max(minGrams, Math.min(naturalGrams, fitRemaining));
            }
            return chosenGrams;
        }

        // Kalori tavanı ve kategori sınırları içinde kalan en uygun doğal porsiyon seçeneğini veya yuvarlanmış ideal gramajı seç
        double idealGrams = Math.max(minGrams, Math.min(maxGrams, (singleFoodKcalCap / kcal100) * 100.0));
        double snappedOption = findBestPortionOptionInRange(food, minGrams, maxGrams, singleFoodKcalCap, idealGrams);
        if (snappedOption > 0) {
            chosenGrams = snappedOption;
        } else {
            double step = maxGrams <= 40.0 ? 5.0 : 10.0;
            chosenGrams = Math.round(idealGrams / step) * step;
            chosenGrams = Math.max(minGrams, Math.min(maxGrams, chosenGrams));
        }

        // Tek besin kalori tavanı ve kalan kalori üst sınır güvenliği
        double hardKcalLimit = Math.min(singleFoodKcalCap, deltaK);
        if ((chosenGrams / 100.0) * kcal100 > hardKcalLimit + 0.5) {
            double step = maxGrams <= 40.0 ? 5.0 : 10.0;
            double maxAllowedByKcal = Math.floor(((hardKcalLimit * 100.0) / kcal100) / step) * step;
            if (maxAllowedByKcal >= minGrams) {
                chosenGrams = Math.min(chosenGrams, maxAllowedByKcal);
            } else {
                chosenGrams = Math.min(chosenGrams, minGrams);
            }
        }

        return Math.max(minGrams, Math.min(maxGrams, chosenGrams));
    }

    private double findBestPortionOptionInRange(Food food, double minGrams, double maxGrams,
                                                double kcalCap, double idealGrams) {
        if (food.getPortionOptions() == null || food.getPortionOptions().isEmpty()) {
            return -1.0;
        }
        double kcal100 = Math.max(1.0, safe(food.getKcal()));
        double bestG = -1.0;
        double bestDiff = Double.MAX_VALUE;
        for (PortionOption opt : food.getPortionOptions()) {
            if (opt.getGramWeight() == null) continue;
            double g = opt.getGramWeight();
            if (g < minGrams || g > maxGrams) continue;
            if ((g / 100.0) * kcal100 > kcalCap + 0.5) continue;
            double diff = Math.abs(g - idealGrams);
            // Doğal porsiyon ideal miktara makul ölçüde yakınsa doğrudan bu gerçek porsiyonu kullan
            if (diff < bestDiff && (g >= idealGrams * 0.55 || g >= maxGrams * 0.70)) {
                bestDiff = diff;
                bestG = g;
            }
        }
        return bestG;
    }

    private double chooseLightFoodGrams(Food food) {
        if (food.getPortionOptions() != null && !food.getPortionOptions().isEmpty()) {
            double g = food.getPortionOptions().get(0).getGramWeight();
            if (g >= 30.0 && g <= 330.0) {
                return Math.round(g / 10.0) * 10.0;
            }
        }
        String normCat = healthGuardService.foldTurkish(food.getCategory());
        return normCat.contains("icecek") ? 200.0 : 100.0;
    }

    private RecommendedFoodDto buildRecommendedDto(Food food, int matchScore, double suggestedGrams, List<String> warnings) {
        double mult = suggestedGrams / 100.0;
        RecommendedFoodDto dto = RecommendedFoodDto.fromFood(food);
        dto.setMatchScore(matchScore);
        dto.setSuggestedGrams(suggestedGrams);
        dto.setSuggestedPortionLabel(FoodPortionPolicy.formatCleanPortionLabel(food, suggestedGrams));
        dto.setSuggestedKcal(round1(safe(food.getKcal()) * mult));
        dto.setSuggestedProtein(round1(safe(food.getProtein()) * mult));
        dto.setSuggestedCarbs(round1(safe(food.getCarbs()) * mult));
        dto.setSuggestedFat(round1(safe(food.getFat()) * mult));
        dto.setSuggestedFiber(round1(safe(food.getFiber()) * mult));
        dto.setHealthWarnings(warnings);
        return dto;
    }

    private String determineDominantNeed(double deltaK, double deltaP, double deltaC, double deltaF, double deltaFib,
                                         double targetP, double targetC, double targetF) {
        if (deltaK <= 50.0) {
            return "GOAL_REACHED";
        }
        double pGapRatio = targetP > 0 ? Math.max(0.0, deltaP) / targetP : 0.0;
        double cGapRatio = targetC > 0 ? Math.max(0.0, deltaC) / targetC : 0.0;
        double fGapRatio = targetF > 0 ? Math.max(0.0, deltaF) / targetF : 0.0;

        if (pGapRatio >= cGapRatio + 0.12 && pGapRatio >= fGapRatio + 0.12 && deltaP >= 15.0) {
            return "PROTEIN";
        }
        if (cGapRatio >= pGapRatio + 0.12 && cGapRatio >= fGapRatio + 0.12 && deltaC >= 20.0) {
            return "CARBS";
        }
        if (fGapRatio >= pGapRatio + 0.15 && fGapRatio >= cGapRatio + 0.15 && deltaF >= 10.0) {
            return "FAT";
        }
        if (deltaFib >= 10.0 && Math.max(pGapRatio, Math.max(cGapRatio, fGapRatio)) < 0.25) {
            return "FIBER";
        }
        return "BALANCED";
    }

    private String buildNormalReason(Food food, RecommendedFoodDto dto,
                                     double deltaK, double deltaP, double deltaC, double deltaF, double deltaFib,
                                     String dominantNeed) {
        List<String> parts = new ArrayList<>();
        if (deltaP >= 10.0 && dto.getSuggestedProtein() >= 8.0) {
            int pct = (int) Math.min(100, Math.round((dto.getSuggestedProtein() / deltaP) * 100.0));
            parts.add("Kalan " + Math.round(deltaP) + "g protein açığınızın %" + pct + "'ini karşılar");
        } else if (deltaC >= 15.0 && dto.getSuggestedCarbs() >= 15.0 && "CARBS".equals(dominantNeed)) {
            int pct = (int) Math.min(100, Math.round((dto.getSuggestedCarbs() / deltaC) * 100.0));
            parts.add("Kalan " + Math.round(deltaC) + "g karbonhidrat ihtiyacınızın %" + pct + "'ini destekler");
        } else {
            int kPct = (int) Math.min(100, Math.round((dto.getSuggestedKcal() / Math.max(deltaK, 1.0)) * 100.0));
            parts.add(Math.round(dto.getSuggestedGrams()) + "g porsiyonuyla kalan kalorinizin %" + kPct + "'ini dengeli tamamlar");
        }

        if (deltaF <= 8.0 && dto.getSuggestedFat() <= 5.0) {
            parts.add("düşük yağ içeriğiyle makro limitinizi korur");
        } else if (deltaFib > 5.0 && dto.getSuggestedFiber() >= 3.0) {
            parts.add("+" + dto.getSuggestedFiber() + "g lif katkısıyla tokluk sağlar");
        } else if (food.getQualityRating() == QualityRating.COK_IYI) {
            parts.add("yüksek besin kalitesiyle öne çıkar");
        }

        String joined = String.join(", ", parts);
        return joined.substring(0, 1).toUpperCase(Locale.forLanguageTag("tr-TR")) + joined.substring(1) + ".";
    }

    private String buildGoalReachedReason(Food food, double grams, double sKcal, double deltaK, double deltaFib) {
        String prefix = deltaK < 0
                ? "Günlük kalori hedefiniz aşıldığı için "
                : "Günlük kalori hedefinize ulaşıldığı için ";
        if (sKcal <= 5.0) {
            return prefix + "neredeyse kalorisiz ve ferahlatıcı yapısıyla günü güvenle tamamlamanıza yardımcı olur.";
        }
        if (deltaFib > 3.0 && safe(food.getFiber()) >= 1.5) {
            return prefix + Math.round(grams) + "g porsiyonunda yalnızca " + Math.round(sKcal) + " kcal ile hafif lif desteği sunar.";
        }
        return prefix + Math.round(grams) + "g porsiyonunda sadece " + Math.round(sKcal) + " kcal içeren hafif bir seçenektir.";
    }

    private String buildStatusMessage(double deltaK, double deltaP, double deltaC, double deltaF, double deltaFib, String dominantNeed) {
        if (deltaK <= 50.0) {
            if (deltaK < 0) {
                return "Günlük kalori hedefiniz " + Math.round(Math.abs(deltaK)) + " kcal aşıldı. Yalnızca kalorisiz veya çok hafif seçenekler öneriliyor.";
            }
            return "Günlük kalori hedefinize ulaştınız. Hafif ve düşük kalorili seçenekler listeleniyor.";
        }
        return switch (dominantNeed) {
            case "PROTEIN" -> "Öncelikli ihtiyacınız protein (" + Math.round(deltaP) + "g kaldı). Yüksek proteinli ve dengeli besinler öne çıkarıldı.";
            case "CARBS" -> "Öncelikli ihtiyacınız karbonhidrat (" + Math.round(deltaC) + "g kaldı). Kaliteli kompleks karbonhidrat kaynakları öne çıkarıldı.";
            case "FAT" -> "Sağlıklı yağ açığınız (" + Math.round(deltaF) + "g kaldı) bulunuyor. Dengeli yağ profiline sahip besinler listelendi.";
            case "FIBER" -> "Lif açığınız (" + Math.round(deltaFib) + "g kaldı) öne çıkıyor. Lif açısından zengin besinler önceliklendirildi.";
            default -> "Kalan " + Math.round(deltaK) + " kcal ihtiyacınız için makrolarınıza en uyumlu besinler sıralandı.";
        };
    }

    private double qualityBonusNormal(QualityRating rating) {
        if (rating == null) return 3.0;
        return switch (rating) {
            case COK_IYI -> 13.5;
            case IYI -> 8.5;
            case ORTA -> 2.0;
            case KOTU -> -10.0;
            case COK_KOTU -> -18.0;
        };
    }

    private double qualityBonusLight(QualityRating rating) {
        if (rating == null) return 3.0;
        return switch (rating) {
            case COK_IYI -> 11.0;
            case IYI -> 6.5;
            case ORTA -> 0.0;
            case KOTU -> -10.0;
            case COK_KOTU -> -18.0;
        };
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

    // Düz %100 yığılmasını engellemek için maksimum skor 98 ile sınırlandırılır.
    private int clampScore(double val) {
        return (int) Math.max(0, Math.min(98, Math.round(val)));
    }

    private double safe(Double v) {
        return v != null ? v : 0.0;
    }

    private double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private static class ScoredCandidate {
        final RecommendedFoodDto dto;
        final int score;
        final double rawScore;
        final double cosine;
        final int qualityRank;
        final long foodId;

        ScoredCandidate(RecommendedFoodDto dto, int score, double rawScore, double cosine, int qualityRank, long foodId) {
            this.dto = dto;
            this.score = score;
            this.rawScore = rawScore;
            this.cosine = cosine;
            this.qualityRank = qualityRank;
            this.foodId = foodId;
        }
    }
}

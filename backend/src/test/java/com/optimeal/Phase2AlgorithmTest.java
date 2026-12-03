package com.optimeal;

import com.optimeal.dto.*;
import com.optimeal.entity.Food;
import com.optimeal.entity.User;
import com.optimeal.enums.*;
import com.optimeal.repository.FoodRepository;
import com.optimeal.repository.UserRepository;
import com.optimeal.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

// Faz 2 algoritmalarını (Kosinüs Benzerliği makro öneri motoru, HealthGuard alerjen/kronik koruma, Smart Combo, Smart Swap, Beslenme Skoru ve Calorie Banking güvenlik sınırları) doğrulayan test sınıfıdır.
@SpringBootTest
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:optimeal_phase2_algo_test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.h2.console.enabled=false"
})
class Phase2AlgorithmTest {

    @Autowired private AuthService authService;
    @Autowired private UserRepository userRepository;
    @Autowired private UserProfileService userProfileService;
    @Autowired private FoodRepository foodRepository;
    @Autowired private MealService mealService;
    @Autowired private WaterService waterService;
    @Autowired private HealthGuardService healthGuardService;
    @Autowired private RecommendationService recommendationService;
    @Autowired private SmartComboService smartComboService;
    @Autowired private SmartSwapService smartSwapService;
    @Autowired private CalorieBankingService calorieBankingService;
    @Autowired private AnalyticsService analyticsService;

    private User registerUserWithProfile(String email, Gender gender, double weight, Goal goal,
                                         Set<String> allergies, Set<String> chronicConditions) {
        RegisterRequest reg = new RegisterRequest();
        reg.setName("Algoritma");
        reg.setSurname("Test");
        reg.setEmail(email);
        reg.setPassword("pass1234");
        authService.register(reg);

        User user = userRepository.findByEmail(email).orElseThrow();
        OnboardingRequest onboarding = new OnboardingRequest();
        onboarding.setGender(gender);
        onboarding.setAge(27);
        onboarding.setHeight(gender == Gender.FEMALE ? 164.0 : 178.0);
        onboarding.setCurrentWeight(weight);
        onboarding.setTargetWeight(goal == Goal.LOSE_WEIGHT ? weight - 6.0 : weight + 5.0);
        onboarding.setGoal(goal);
        onboarding.setPace(Pace.BALANCED);
        onboarding.setActivityFrequency(ActivityFrequency.DAYS_3_5);
        onboarding.setActivityIntensity(ActivityIntensity.ADVANCED_WEIGHT);
        onboarding.setConditionLevel(ConditionLevel.INTERMEDIATE);
        onboarding.setAllergies(allergies);
        onboarding.setChronicConditions(chronicConditions);
        userProfileService.saveOnboarding(user, onboarding);
        return user;
    }

    private Food findPublishedFoodContaining(String keyword) {
        String norm = healthGuardService.foldTurkish(keyword);
        return foodRepository.findByStatusOrderByIdAsc(FoodStatus.PUBLISHED).stream()
                .filter(f -> healthGuardService.foldTurkish(f.getName()).contains(norm))
                .findFirst()
                .orElseThrow(() -> new AssertionError("PUBLISHED besin bulunamadı: " + keyword));
    }

    @Test
    void shouldPrioritizeHighProteinLowFatWithoutCategoryLockWhenProteinDeficitIsHigh() {
        User user = registerUserWithProfile(
                "algo.protein@optimeal.com", Gender.MALE, 82.0, Goal.LOSE_WEIGHT, Set.of(), Set.of()
        );
        LocalDate testDate = LocalDate.now().minusDays(2);

        // Kullanıcı gün içinde karbonhidrat ve yağ hedeflerini neredeyse doldurmuş, protein açığı yüksek kalmış olsun:
        // Tereyağı (yağ doldurur) + Bal / Pirinç (karb doldurur)
        Food butter = findPublishedFoodContaining("Tereyağı");
        Food honey = findPublishedFoodContaining("Çiçek Balı");
        Food rice = findPublishedFoodContaining("Haşlanmış Beyaz Pirinç");

        AddMealItemRequest fatReq = new AddMealItemRequest();
        fatReq.setDate(testDate);
        fatReq.setMealType("KAHVALTI");
        fatReq.setFoodId(butter.getId());
        fatReq.setGrams(75.0); // ~60g yağ
        mealService.addItemToMeal(user, fatReq);

        AddMealItemRequest carbReq1 = new AddMealItemRequest();
        carbReq1.setDate(testDate);
        carbReq1.setMealType("OGLE");
        carbReq1.setFoodId(honey.getId());
        carbReq1.setGrams(100.0); // ~82g karb
        mealService.addItemToMeal(user, carbReq1);

        AddMealItemRequest carbReq2 = new AddMealItemRequest();
        carbReq2.setDate(testDate);
        carbReq2.setMealType("OGLE");
        carbReq2.setFoodId(rice.getId());
        carbReq2.setGrams(350.0); // ~98g karb
        mealService.addItemToMeal(user, carbReq2);

        DailyRecommendationResponse rec = recommendationService.getDailyRecommendations(user, testDate, 10);
        assertEquals("PROTEIN", rec.getDominantNeed(), "Baskın ihtiyaç PROTEIN olmalı");
        assertTrue(rec.getRemainingProtein() > 100.0, "Yüksek protein açığı kalmış olmalı");
        assertTrue(rec.getRemainingFat() <= 5.0, "Yağ açığı neredeyse dolmuş olmalı");
        assertFalse(rec.getItems().isEmpty());

        // İlk 5 öneri yüksek proteinli ve düşük yağlı olmalı (kategori kilidi olmadan et/tavuk/balık/sporcu/yumurta akı vb.)
        List<RecommendedFoodDto> top5 = rec.getItems().subList(0, Math.min(5, rec.getItems().size()));
        for (RecommendedFoodDto item : top5) {
            assertTrue(item.getProtein() >= 10.0, "İlk 5 öneri yüksek proteinli olmalı: " + item.getName() + " (P=" + item.getProtein() + ")");
            assertTrue(item.getFat() <= 8.0, "Yağ açığı bitmişken ilk 5 öneri düşük yağlı olmalı: " + item.getName() + " (F=" + item.getFat() + ")");
            assertTrue(item.getMatchScore() >= 70, "Uyum skoru yüksek olmalı: " + item.getName());
            assertNotNull(item.getRecommendationReason());
            assertFalse(item.getRecommendationReason().isBlank());
        }
    }

    @Test
    void shouldStrictlyExcludeLactoseAndGlutenAcrossRecommendationsSmartComboAndSmartSwap() {
        User user = registerUserWithProfile(
                "algo.allergy@optimeal.com", Gender.FEMALE, 64.0, Goal.LOSE_WEIGHT,
                Set.of("LAKTOZ", "gluten"), Set.of("Çölyak")
        );
        LocalDate testDate = LocalDate.now();

        // 1. Öneri motorunda tek bir laktoz veya gluten içeren besin dönmemeli
        DailyRecommendationResponse rec = recommendationService.getDailyRecommendations(user, testDate, 40);
        assertFalse(rec.getItems().isEmpty());
        for (RecommendedFoodDto item : rec.getItems()) {
            Food entity = foodRepository.findById(item.getId()).orElseThrow();
            assertFalse(
                    healthGuardService.isFoodHardExcluded(entity, Set.of("LAKTOZ", "GLUTEN"), Set.of("Çölyak")),
                    "Öneri motoru alerjen besin döndü: " + entity.getName()
            );
        }

        // 2. Smart Combo içinde tek bir laktoz veya gluten içeren besin dönmemeli
        SmartComboResponse combo = smartComboService.generateSmartCombos(user, testDate, 3, 700.0);
        assertTrue(combo.isFeasible(), "Alerji filtreli Smart Combo üretilebilmeli");
        assertFalse(combo.getCombos().isEmpty());
        for (SmartComboOptionDto opt : combo.getCombos()) {
            for (SmartComboItemDto ci : opt.getItems()) {
                Food entity = foodRepository.findById(ci.getFoodId()).orElseThrow();
                assertFalse(
                        healthGuardService.isFoodHardExcluded(entity, Set.of("LAKTOZ", "GLUTEN"), Set.of("Çölyak")),
                        "Smart Combo alerjen besin döndü: " + entity.getName()
                );
            }
        }

        // 3. Smart Swap alternatiflerinde tek bir laktoz veya gluten içeren besin dönmemeli
        Food targetFood = findPublishedFoodContaining("Karışık Pizza");
        List<FoodAlternativeDto> swaps = smartSwapService.getAlternatives(targetFood.getId(), user, 5);
        for (FoodAlternativeDto alt : swaps) {
            Food entity = foodRepository.findById(alt.getId()).orElseThrow();
            assertFalse(
                    healthGuardService.isFoodHardExcluded(entity, Set.of("LAKTOZ", "GLUTEN"), Set.of("Çölyak")),
                    "Smart Swap alerjen besin döndü: " + entity.getName()
            );
        }

        // 4. Yanlış pozitif koruması: "Laktozsuz Yarım Yağlı Süt" ve "Karabuğday Ekmeği (Glutensiz)" yanlışlıkla elenmemeli
        Food lactoseFreeMilk = findPublishedFoodContaining("Laktozsuz Yarım Yağlı Süt");
        Food glutenFreeBread = findPublishedFoodContaining("Karabuğday Ekmeği (Glutensiz)");
        assertTrue(healthGuardService.findMatchingAllergens(lactoseFreeMilk, Set.of("LAKTOZ")).isEmpty(),
                "Laktozsuz süt laktoz alerjisinde yanlış pozitif vermemeli");
        assertTrue(healthGuardService.findMatchingAllergens(glutenFreeBread, Set.of("GLUTEN")).isEmpty(),
                "Glutensiz karabuğday ekmeği gluten alerjisinde yanlış pozitif vermemeli");
    }

    @Test
    void shouldReturnOnlyLowCalorieOptionsAndNonFeasibleComboWhenCaloriesExceeded() {
        User user = registerUserWithProfile(
                "algo.exceeded@optimeal.com", Gender.FEMALE, 60.0, Goal.LOSE_WEIGHT, Set.of(), Set.of()
        );
        LocalDate testDate = LocalDate.now();

        // Kullanıcı günlük hedefini fazlasıyla aşsın (~3500 kcal)
        Food baklava = findPublishedFoodContaining("Baklava");
        AddMealItemRequest overReq = new AddMealItemRequest();
        overReq.setDate(testDate);
        overReq.setMealType("AKSAM");
        overReq.setFoodId(baklava.getId());
        overReq.setGrams(850.0);
        mealService.addItemToMeal(user, overReq);

        DailyRecommendationResponse rec = recommendationService.getDailyRecommendations(user, testDate, 15);
        assertEquals("GOAL_REACHED", rec.getDominantNeed());
        assertTrue(rec.getRemainingKcal() <= 0.0);
        assertFalse(rec.getItems().isEmpty(), "Hedef aşıldığında düşük kalorili seçenekler dönmeli");
        for (RecommendedFoodDto item : rec.getItems()) {
            assertTrue(item.getKcal() <= 45.0, "Hedef aşıldığında ağır yemek önerilmemeli: " + item.getName() + " (" + item.getKcal() + " kcal)");
        }

        SmartComboResponse combo = smartComboService.generateSmartCombos(user, testDate, 3, null);
        assertFalse(combo.isFeasible(), "Kalan kalori <= 0 iken Smart Combo feasible=false dönmeli");
        assertTrue(combo.getCombos().isEmpty());
    }

    @Test
    void shouldEnforceCalorieBankingSafetyFloorAndIgnoreUnloggedEmptyDays() {
        // Kadın kullanıcı (60kg, 164cm, 27 yaş -> BMR ~1329 kcal, safetyFloor = max(1329, 1200) = 1329 kcal)
        User user = registerUserWithProfile(
                "algo.banking@optimeal.com", Gender.FEMALE, 60.0, Goal.LOSE_WEIGHT, Set.of(), Set.of()
        );
        userProfileService.getProfile(user); // profil varlığını doğrula

        // Test haftası: geçmiş tamamlanmış hafta (Pazartesi test koşularında bile Çarşamba her zaman geçmiş tarih olsun)
        LocalDate monday = LocalDate.now().minusWeeks(1).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate wednesday = monday.plusDays(2);

        // 1. Hiç kayıt girilmemiş boş günler (Pazartesi & Salı boş) sahte bütçe şişirmesi YAPMAMALI!
        CalorieBankingResponse emptyWeek = calorieBankingService.calculateCalorieBanking(user, wednesday);
        assertEquals(0, emptyWeek.getLoggedDaysCount(), "Boş günler kayıtlı gün sayılmamalı");
        assertEquals(0.0, emptyWeek.getAccumulatedDeltaKcal(), 0.01, "Boş günler bütçe şişirmesi yapmamalı");
        assertEquals(emptyWeek.getBaseTargetKcal(), emptyWeek.getAdjustedDailyTargetKcal());

        // 2. Pazartesi günü +3500 kcal devasa aşım gir + telafi modunu aç
        Food nuts = findPublishedFoodContaining("Ceviz İçi");
        AddMealItemRequest hugeMeal = new AddMealItemRequest();
        hugeMeal.setDate(monday);
        hugeMeal.setMealType("AKSAM");
        hugeMeal.setFoodId(nuts.getId());
        hugeMeal.setGrams(850.0); // ~5559 kcal -> +3500 kcal üzerinde aşım!
        mealService.addItemToMeal(user, hugeMeal);

        CalorieBankingResponse banked = calorieBankingService.toggleCalorieBanking(user, true, wednesday);
        assertTrue(banked.isEnabled());
        assertEquals(1, banked.getLoggedDaysCount(), "Sadece Pazartesi kayıtlı; Salı boş olduğu için sayılmamalı");
        assertTrue(banked.getAccumulatedDeltaKcal() > 3000.0);
        assertTrue(banked.getSafetyFloorKcal() >= 1200, "Güvenlik tabanı en az 1200/BMR olmalı");
        assertTrue(banked.getAdjustedDailyTargetKcal() >= banked.getSafetyFloorKcal(),
                "Telafi modu ASLA safetyFloor altına düşmemeli!");
        assertTrue(banked.getEffectiveTargetKcal() >= banked.getSafetyFloorKcal());
        assertTrue(banked.isSafetyFloorApplied(), "Devasa aşımda safetyFloorApplied=true olmalı");

        // 3. Boş günde DailyNutritionScore hasData=false, totalScore=0 dönmeli
        LocalDate emptyDay = monday.plusDays(3);
        DailyNutritionScoreResponse emptyScore = analyticsService.getDailyNutritionScore(user, emptyDay);
        assertFalse(emptyScore.isHasData());
        assertEquals(0, emptyScore.getTotalScore());
        assertEquals("Veri Yok", emptyScore.getGrade());

        // 4. Su hedefi tamamen doldurulduğunda deterministik tam su puanı (15.0) üretmeli
        int waterTargetMl = userProfileService.getProfile(user).getDailyWaterTargetMl();
        waterService.addWater(user, emptyDay, waterTargetMl, waterTargetMl);
        DailyNutritionScoreResponse waterOnlyScore = analyticsService.getDailyNutritionScore(user, emptyDay);
        assertTrue(waterOnlyScore.isHasData());
        assertEquals(15.0, waterOnlyScore.getHydrationScore(), 0.1);
        assertEquals(15, waterOnlyScore.getTotalScore());
    }

    @Test
    void shouldEnforceRealisticPortionCapsCalibratedMatchScoresValidCategoriesAndRoleSafeSwaps() {
        // 1. Veritabanındaki TÜM besinlerin (1092 ürün) 10 geçerli kanonik kategoriden birine sahip olduğunu doğrula
        Set<String> validCategories = Set.of(
                "Kahvaltılık, Süt & Yumurta",
                "Et, Tavuk, Balık & Şarküteri",
                "Türk Ev Yemekleri & Çorbalar",
                "Ekmek, Tahıl & Bakliyat",
                "Sebze, Salata & Mezeler",
                "Meyve, Kuruyemiş & Tohum",
                "İçecekler, Kahve & Çay",
                "Atıştırmalık & Tatlılar",
                "Fast Food & Sokak Lezzetleri",
                "Sporcu, Diyet & Ek Ürünler"
        );
        List<Food> allFoods = foodRepository.findAll();
        assertTrue(allFoods.size() >= 1000, "Katalogda 1000+ besin bulunmalı");
        for (Food f : allFoods) {
            assertTrue(
                    validCategories.contains(f.getCategory()),
                    "Geçersiz veya tanımsız kategori: " + f.getName() + " -> " + f.getCategory()
            );
        }

        // 2. Kalan kalori yüksekken (~2200+ kcal) öneri motorunu çalıştır (limit=50 ile geniş havuzu incele)
        User user = registerUserWithProfile(
                "algo.realism@optimeal.com", Gender.MALE, 75.0, Goal.BUILD_MUSCLE_LOSE_FAT, Set.of(), Set.of()
        );
        LocalDate testDate = LocalDate.now();
        DailyRecommendationResponse rec = recommendationService.getDailyRecommendations(user, testDate, 50);
        assertFalse(rec.getItems().isEmpty());

        boolean sawDifferentiatedScores = false;
        Integer firstScore = rec.getItems().get(0).getMatchScore();
        for (RecommendedFoodDto item : rec.getItems()) {
            assertNotNull(item.getMatchScore());
            assertTrue(item.getMatchScore() <= 98,
                    "Düz %100 yığılması engellenmeli (max 98): " + item.getName() + " -> " + item.getMatchScore());
            if (!item.getMatchScore().equals(firstScore)) {
                sawDifferentiatedScores = true;
            }
            assertNotNull(item.getSuggestedPortionLabel());
            assertFalse(item.getSuggestedPortionLabel().contains("Önerilen Porsiyon"),
                    "Tekrarlı '(Önerilen Porsiyon)' etiketi kullanılmamalı: " + item.getSuggestedPortionLabel());

            String normName = healthGuardService.foldTurkish(item.getName());
            if (normName.contains("protein bar") || normName.contains("granola")) {
                assertTrue(item.getSuggestedGrams() <= 80.0,
                        "Protein bar / granola için suggestedGrams <= 80g olmalı: " + item.getName() + " -> " + item.getSuggestedGrams());
                assertTrue(item.getSuggestedKcal() <= 550.0,
                        "Protein bar / granola için suggestedKcal <= 550 olmalı: " + item.getName() + " -> " + item.getSuggestedKcal());
            }
            // Genel tek besin kalori tavanı kontrolü (1 doğal porsiyon hariç 550 kcal üstü fırlamamalı)
            assertTrue(item.getSuggestedKcal() <= 600.0,
                    "Önerilen tek besin gerçekçi kalori tavanını aşmamalı: " + item.getName() + " -> " + item.getSuggestedKcal());
        }
        assertTrue(sawDifferentiatedScores, "Öneri skorları düz tek değere yığılmadan ayrışmalı");

        // 3. Protein bar ve granola doğrudan FoodPortionPolicy sınırlarıyla test edilsin
        Food proteinBar = findPublishedFoodContaining("Protein Bar");
        Food granola = findPublishedFoodContaining("Granola");
        // Küçük/orta kalan kaloride (450 kcal) dahi protein bar ve granola <= 80g ve <= 550 kcal kalmalı
        DailyRecommendationResponse fullPool = recommendationService.getDailyRecommendations(user, testDate, 50);
        for (Food target : List.of(proteinBar, granola)) {
            fullPool.getItems().stream()
                    .filter(it -> it.getId().equals(target.getId()))
                    .findFirst()
                    .ifPresent(it -> {
                        assertTrue(it.getSuggestedGrams() <= 80.0, target.getName() + " <= 80g olmalı");
                        assertTrue(it.getSuggestedKcal() <= 550.0, target.getName() + " <= 550 kcal olmalı");
                    });
        }

        // 4. Smart Combo gerçekçi porsiyon tavanları ve ±%20 kalori toleransı kontrolü
        SmartComboResponse comboResp = smartComboService.generateSmartCombos(user, testDate, 3, 650.0);
        assertTrue(comboResp.isFeasible());
        assertFalse(comboResp.getCombos().isEmpty());
        for (SmartComboOptionDto opt : comboResp.getCombos()) {
            assertTrue(opt.getMatchPercentage() <= 98, "Combo skoru <= 98 olmalı");
            assertTrue(opt.getTotalKcal() >= 650.0 * 0.78 && opt.getTotalKcal() <= 650.0 * 1.22,
                    "Kombo toplam kalorisi hedef 650 kcal'ın ±%20 civarında olmalı: " + opt.getTitle() + " -> " + opt.getTotalKcal());
            for (SmartComboItemDto ci : opt.getItems()) {
                String n = healthGuardService.foldTurkish(ci.getFoodName());
                if (n.contains("granola") || n.contains("yulaf")) {
                    assertTrue(ci.getGrams() <= 80.0, "Komboda granola/yulaf <= 80g olmalı: " + ci.getFoodName() + " -> " + ci.getGrams());
                }
                if (n.contains("fistik ezmesi") || n.contains("badem") || n.contains("ceviz") || n.contains("whey")) {
                    assertTrue(ci.getGrams() <= 40.0, "Komboda kuruyemiş/ezme/whey <= 40g olmalı: " + ci.getFoodName() + " -> " + ci.getGrams());
                }
            }
        }

        // 5. Smart Swap mutfak rolü tutarlılığı: Ana yemek yerine su/içecek/yağ/toz önerilmemeli
        Food pizza = findPublishedFoodContaining("Karışık Pizza");
        List<FoodAlternativeDto> pizzaSwaps = smartSwapService.getAlternatives(pizza.getId(), user, 5);
        assertFalse(pizzaSwaps.isEmpty());
        for (FoodAlternativeDto alt : pizzaSwaps) {
            String altCat = healthGuardService.foldTurkish(alt.getCategory());
            String altName = healthGuardService.foldTurkish(alt.getName());
            assertFalse(altCat.contains("icecek"), "Ana yemek yerine içecek önerilmemeli: " + alt.getName());
            boolean isPureOil = alt.getKcal() >= 550.0 && alt.getProtein() < 3.0 && alt.getCarbs() < 5.0;
            assertFalse(isPureOil || altName.contains("whey") || altName.contains("protein tozu"),
                    "Ana yemek yerine saf yağ/toz önerilmemeli: " + alt.getName());
        }
    }

    @Test
    void shouldSumAll12MicronutrientsWithGenderSpecificRdaAndAlignWeeklyAnalyticsToMondaySunday() {
        User female = registerUserWithProfile(
                "algo.micro.female@optimeal.com", Gender.FEMALE, 62.0, Goal.MAINTAIN_HEALTHY, Set.of(), Set.of()
        );
        User male = registerUserWithProfile(
                "algo.micro.male@optimeal.com", Gender.MALE, 78.0, Goal.MAINTAIN_HEALTHY, Set.of(), Set.of()
        );

        Food milk = findPublishedFoodContaining("Tam Yağlı İnek Sütü");
        Food egg = findPublishedFoodContaining("Haşlanmış Yumurta (Tam)");
        Food orange = findPublishedFoodContaining("Portakal");
        Food oats = findPublishedFoodContaining("Yulaf Ezmesi (Kuru)");

        LocalDate monday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate tuesday = monday.plusDays(1);
        LocalDate wednesday = monday.plusDays(2);
        LocalDate thursday = monday.plusDays(3);

        // Kadın ve erkek kullanıcıların her birine Çarşamba günü öğün ekle (Salı günü referans alınsa dahi bu hafta içinde görünmeli)
        for (User u : List.of(female, male)) {
            mealService.addItemsBatch(u, buildBatch(wednesday, "KAHVALTI", List.of(
                    itemReq(milk.getId(), 200.0),
                    itemReq(egg.getId(), 100.0),
                    itemReq(orange.getId(), 150.0),
                    itemReq(oats.getId(), 50.0)
            )));
        }

        // Kadın günlük toplam ve RDA kontrolü
        DailyMealResponse femaleDaily = mealService.getDailyMealSummary(female, wednesday);
        DailyTotalsDto fTotals = femaleDaily.getTotals();
        assertTrue(fTotals.getVitaminA() > 200.0);
        assertTrue(fTotals.getVitaminC() >= 75.0);
        assertTrue(fTotals.getVitaminD() >= 2.0);
        assertTrue(fTotals.getVitaminE() > 1.0);
        assertTrue(fTotals.getVitaminB12() >= 1.8);
        assertTrue(fTotals.getFolate() >= 100.0);
        assertTrue(fTotals.getCalcium() >= 350.0);
        assertTrue(fTotals.getIron() >= 3.0);
        assertTrue(fTotals.getMagnesium() >= 100.0);
        assertTrue(fTotals.getPotassium() >= 750.0);
        assertTrue(fTotals.getZinc() >= 3.0);
        assertTrue(fTotals.getSodium() >= 200.0);
        assertEquals(13, fTotals.getRdaPercentages().size());
        assertEquals(13, femaleDaily.getMicronutrients().size());

        // Cinsiyete özel RDA doğrulaması
        assertEquals(700.0, femaleDaily.getTargets().getVitaminA(), 0.01);
        assertEquals(75.0, femaleDaily.getTargets().getVitaminC(), 0.01);
        assertEquals(18.0, femaleDaily.getTargets().getIron(), 0.01);
        assertEquals(310.0, femaleDaily.getTargets().getMagnesium(), 0.01);
        assertEquals(2600.0, femaleDaily.getTargets().getPotassium(), 0.01);
        assertEquals(8.0, femaleDaily.getTargets().getZinc(), 0.01);
        assertEquals(2300.0, femaleDaily.getTargets().getSodium(), 0.01);

        DailyMealResponse maleDaily = mealService.getDailyMealSummary(male, wednesday);
        assertEquals(900.0, maleDaily.getTargets().getVitaminA(), 0.01);
        assertEquals(90.0, maleDaily.getTargets().getVitaminC(), 0.01);
        assertEquals(8.0, maleDaily.getTargets().getIron(), 0.01);
        assertEquals(400.0, maleDaily.getTargets().getMagnesium(), 0.01);
        assertEquals(3400.0, maleDaily.getTargets().getPotassium(), 0.01);
        assertEquals(11.0, maleDaily.getTargets().getZinc(), 0.01);

        // Besin inceleme (inspect) 200g ölçekleme & RDA kontrolü
        FoodInspectResponse inspect200 = smartSwapService.inspectFood(milk.getId(), 200.0, wednesday, female);
        assertEquals(200.0, inspect200.getGrams(), 0.01);
        assertEquals(milk.getCalcium() * 2.0, inspect200.getScaledCalcium(), 0.2);
        assertEquals(milk.getVitaminB12() * 2.0, inspect200.getScaledVitaminB12(), 0.2);
        assertEquals(milk.getPotassium() * 2.0, inspect200.getScaledPotassium(), 0.2);
        assertNotNull(inspect200.getMicronutrientRdaTargets());
        assertEquals(18.0, inspect200.getMicronutrientRdaTargets().getIron(), 0.01);
        assertEquals(13, inspect200.getMicronutrientRdaPercentages().size());
        assertEquals(13, inspect200.getMicronutrients().size());

        // Perşembe gününe de erkek kullanıcı için öğün ekle ve Salı günü ref alınarak Pazartesi-Pazar haftasını sorgula
        AddMealItemRequest thuMeal = itemReq(oats.getId(), 100.0);
        thuMeal.setDate(thursday);
        thuMeal.setMealType("KAHVALTI");
        mealService.addItemToMeal(male, thuMeal);

        WeeklyAnalyticsResponse weeklyFromTuesday = analyticsService.getWeeklyAnalytics(male, tuesday);
        assertEquals(monday, weeklyFromTuesday.getWeekStartDate());
        assertEquals(monday.plusDays(6), weeklyFromTuesday.getWeekEndDate());
        assertEquals(monday, weeklyFromTuesday.getStartDate());
        assertEquals(monday.plusDays(6), weeklyFromTuesday.getEndDate());
        assertTrue(weeklyFromTuesday.isCurrentWeek());
        assertEquals(7, weeklyFromTuesday.getDays().size());
        assertEquals(monday, weeklyFromTuesday.getDays().get(0).getDate());
        assertEquals(monday.plusDays(6), weeklyFromTuesday.getDays().get(6).getDate());

        // Salı günü iken Çarşamba (index 2) ve Perşembe (index 3) öğünleri haftalık analizde dolu görünmeli
        double wedKcal = weeklyFromTuesday.getDays().get(2).getConsumedKcal();
        double thuKcal = weeklyFromTuesday.getDays().get(3).getConsumedKcal();
        assertTrue(wedKcal > 500.0, "Çarşamba öğünü Salı referanslı hafta analizinde görünmeli");
        assertTrue(thuKcal > 350.0, "Perşembe öğünü Salı referanslı hafta analizinde görünmeli");

        // Ortalama yalnızca aktif/kayıtlı 2 gün üzerinden hesaplanmalı (boş 5 gün ortalamayı çökertmemeli)
        assertEquals(2, weeklyFromTuesday.getSummary().getActiveDaysCount());
        double expectedAvg = Math.round(((wedKcal + thuKcal) / 2.0) * 10.0) / 10.0;
        assertEquals(expectedAvg, weeklyFromTuesday.getSummary().getAvgKcal(), 0.2);

        // Calorie Banking aynı Pazartesi-Pazar haftasını paylaşmalı
        CalorieBankingResponse banking = calorieBankingService.calculateCalorieBanking(male, tuesday);
        assertEquals(monday, banking.getWeekStart());
        assertEquals(monday.plusDays(6), banking.getWeekEnd());
    }

    @Test
    void shouldKeepRemainingWeekTargetsConsistentInCurrentAndFutureWeeks() {
        // 1. Mevcut hafta: demo@optimeal.com için bugün..Pazar tüm kalan günlerin hedefleri üst telafi kartıyla birebir eşit olmalı
        User demo = userRepository.findByEmail("demo@optimeal.com").orElseThrow();
        LocalDate today = LocalDate.now();
        CalorieBankingResponse currentBanking = analyticsService.getCalorieBanking(demo, today);
        WeeklyAnalyticsResponse currentWeekly = analyticsService.getWeeklyAnalytics(demo, today);
        assertTrue(currentBanking.isEnabled());
        for (WeeklyAnalyticsResponse.WeeklyDayMetricsDto day : currentWeekly.getDays()) {
            if (!day.getDate().isBefore(today)) {
                assertEquals(
                        currentBanking.getEffectiveTargetKcal(),
                        day.getTargetKcal(),
                        "Mevcut haftada bugün ve sonraki kalan günlerin tamamı üst kartla aynı hedefi göstermeli: " + day.getDate()
                );
            }
        }

        // 2. Gelecek hafta: Sadece Pazartesi (-300 kcal civarı açık) girildiğinde üst kart ve Salı..Pazar (6 gün) birebir eşit olmalı
        User futureUser = registerUserWithProfile(
                "algo.futurebanking@optimeal.com", Gender.MALE, 76.0, Goal.LOSE_WEIGHT, Set.of(), Set.of()
        );
        LocalDate nextWeekMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).plusWeeks(1);
        CalorieBankingResponse toggledOn = calorieBankingService.toggleCalorieBanking(futureUser, true, nextWeekMonday);
        int baseTarget = toggledOn.getBaseTargetKcal();

        // Pazartesi gününe (baseTarget - 300) kcal civarında gerçek öğün ekle
        Food chicken = findPublishedFoodContaining("Tavuk Göğsü (Izgara");
        Food rice = findPublishedFoodContaining("Haşlanmış Beyaz Pirinç");
        double targetMonKcal = Math.max(1200.0, baseTarget - 300.0);
        double remainingForRice = Math.max(200.0, targetMonKcal - (chicken.getKcal() * 4.0));
        double riceGrams = Math.min(4500.0, Math.round((remainingForRice / (rice.getKcal() / 100.0)) * 10.0) / 10.0);

        mealService.addItemsBatch(futureUser, buildBatch(nextWeekMonday, "OGLE", List.of(
                itemReq(chicken.getId(), 400.0),
                itemReq(rice.getId(), riceGrams)
        )));

        LocalDate wednesdayNextWeek = nextWeekMonday.plusDays(2);
        CalorieBankingResponse futureTopCard = analyticsService.getCalorieBanking(futureUser, wednesdayNextWeek);
        WeeklyAnalyticsResponse futureWeekly = analyticsService.getWeeklyAnalytics(futureUser, wednesdayNextWeek);

        assertEquals(1, futureTopCard.getLoggedDaysCount(), "Sadece gelecek Pazartesi girilmiş olmalı");
        assertEquals(6, futureTopCard.getRemainingDaysIncludingToday(), "Salı-Pazar kalan 6 gün olmalı");
        assertTrue(futureTopCard.getPreviewMessage().contains("kalan 6 gün"),
                "Üst kart mesajı kalan 6 günü göstermeli: " + futureTopCard.getPreviewMessage());

        // Pazartesi baz hedef (kendi kümülatif başlangıcı), Salı..Pazar (index 1..6) ise birebir futureTopCard.getEffectiveTargetKcal() olmalı
        assertEquals(baseTarget, futureWeekly.getDays().get(0).getTargetKcal());
        for (int i = 1; i < 7; i++) {
            assertEquals(
                    futureTopCard.getEffectiveTargetKcal(),
                    futureWeekly.getDays().get(i).getTargetKcal(),
                    "Gelecek haftada kalan gün (index " + i + ") üst kartla aynı hedefi göstermeli"
            );
        }
        assertEquals(futureTopCard.getEffectiveTargetKcal(),
                calorieBankingService.calculateForDate(futureUser, nextWeekMonday.plusDays(5)).getEffectiveTargetKcal());
    }

    @Test
    void shouldGenerateGrammarSafeLimitWarningsCoachInsightsAndAllergySafeQuickSuggestions() {
        User user = registerUserWithProfile(
                "algo.coach@optimeal.com", Gender.MALE, 75.0, Goal.LOSE_WEIGHT, Set.of("LAKTOZ"), Set.of()
        );
        LocalDate date = LocalDate.now();
        // Yağ hedefini (~60-65g) %115+ aşacak ama protein (~35g) ve lif (~6g) açığı bırakacak laktozsuz menü + kısmi su (1250 ml)
        Food oliveOil = findPublishedFoodContaining("Natürel Sızma Zeytinyağı");
        Food almonds = findPublishedFoodContaining("Çiğ Badem");
        Food bread = findPublishedFoodContaining("Tam Buğday Ekmeği");

        mealService.addItemsBatch(user, buildBatch(date, "KAHVALTI", List.of(
                itemReq(oliveOil.getId(), 50.0),   // ~50g yağ
                itemReq(almonds.getId(), 100.0),   // ~50g yağ, ~21g protein
                itemReq(bread.getId(), 100.0)      // ~10.6g protein
        )));
        int waterTarget = userProfileService.getProfile(user).getDailyWaterTargetMl();
        waterService.addWater(user, date, 1250, waterTarget);

        DailyNutritionScoreResponse score = analyticsService.getDailyNutritionScore(user, date);
        assertTrue(score.isHasData());
        assertFalse(score.getWarnings().isEmpty(), "Yağ aşımında warnings dolu olmalı");
        assertTrue(score.getWarnings().stream().anyMatch(w -> w.contains("Yağ limiti aşıldı")),
                "Yağ aşım uyarısı net metinle üretilmeli: " + score.getWarnings());

        // Dilbilgisi kontrolü: hiç %XX'ine veya %XX'inde hatası olmamalı
        List<String> allTexts = new java.util.ArrayList<>();
        allTexts.addAll(score.getDiagnoses());
        allTexts.addAll(score.getActionTips());
        allTexts.addAll(score.getWarnings());
        allTexts.addAll(score.getCoachInsights());
        for (String line : allTexts) {
            assertFalse(line.contains("'ine") || line.contains("'inde"),
                    "Dilbilgisi ek hatası bulundu: " + line);
        }

        // Zengin koç değerlendirmesi (3-5 madde)
        assertTrue(score.getCoachInsights().size() >= 3 && score.getCoachInsights().size() <= 5,
                "coachInsights 3-5 madde içermeli: " + score.getCoachInsights());

        // Laktozsuz hızlı besin önerileri (1-3 öğe)
        assertFalse(score.getQuickFoodSuggestions().isEmpty(), "quickFoodSuggestions dolu olmalı");
        assertTrue(score.getQuickFoodSuggestions().size() <= 3);
        for (QuickFoodSuggestionDto sug : score.getQuickFoodSuggestions()) {
            Food entity = foodRepository.findById(sug.getFoodId()).orElseThrow();
            assertEquals(FoodStatus.PUBLISHED, entity.getStatus());
            assertFalse(healthGuardService.isFoodHardExcluded(entity, Set.of("LAKTOZ"), Set.of()),
                    "Hızlı öneri laktozsuz olmalı: " + entity.getName());
            assertNotNull(sug.getHighlight());
            assertFalse(sug.getHighlight().isBlank());
        }
    }

    private BatchAddMealItemsRequest buildBatch(LocalDate date, String mealType, List<AddMealItemRequest> items) {
        BatchAddMealItemsRequest req = new BatchAddMealItemsRequest();
        req.setDate(date);
        req.setMealType(mealType);
        req.setItems(items);
        return req;
    }

    private AddMealItemRequest itemReq(Long foodId, double grams) {
        AddMealItemRequest req = new AddMealItemRequest();
        req.setFoodId(foodId);
        req.setPortionType(PortionType.GRAMS);
        req.setGrams(grams);
        req.setQuantity(grams);
        return req;
    }
}

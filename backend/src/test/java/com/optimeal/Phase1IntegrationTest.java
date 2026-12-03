package com.optimeal;

import com.optimeal.config.DataInitializer;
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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.TestPropertySource;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

// Faz 1 çekirdek geliştirmelerini (Dinamik Öğün Kategorileri, Soft Delete + Geçmiş Koruma, Dünü Kopyala, PUBLISHED/CATALOG ayrımı, WeightLog ve Calorie Banking) bellek içi H2 veritabanında doğrulayan entegrasyon testidir.
@SpringBootTest
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:optimeal_phase1_test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.h2.console.enabled=false"
})
class Phase1IntegrationTest {

    @Autowired private DataInitializer dataInitializer;
    @Autowired private FoodRepository foodRepository;
    @Autowired private FoodService foodService;
    @Autowired private AuthService authService;
    @Autowired private UserRepository userRepository;
    @Autowired private MealCategoryService mealCategoryService;
    @Autowired private MealService mealService;
    @Autowired private UserProfileService userProfileService;
    @Autowired private FoodSearchRanker foodSearchRanker;

    @Test
    void shouldSeedIdempotentlyAndEnforcePublishedVsCatalogVisibility() {
        long initialTotal = foodRepository.count();
        long initialPublished = foodRepository.countByStatus(FoodStatus.PUBLISHED);
        long initialCatalog = foodRepository.countByStatus(FoodStatus.CATALOG);

        assertTrue(initialTotal >= 1050, "Toplam besin sayısı >= 1050 olmalı");
        assertTrue(initialPublished >= 250, "PUBLISHED besin sayısı >= 250 olmalı");
        assertTrue(initialCatalog >= 750, "CATALOG besin sayısı >= 750 olmalı");

        // İkinci kez çalıştırıldığında duplicate oluşmamalı (idempotent).
        dataInitializer.run();
        assertEquals(initialTotal, foodRepository.count(), "Yeniden çalıştırmada duplicate besin eklenmemeli");

        // Normal kullanıcı uçları yalnızca PUBLISHED döndürmeli.
        List<Food> userVisible = foodService.getAllFoods();
        assertEquals(initialPublished, userVisible.size());
        assertTrue(userVisible.stream().allMatch(f -> f.getStatus() == FoodStatus.PUBLISHED));

        // Admin katalog havuzu sadece CATALOG besinlerini döndürmeli.
        AdminFoodListResponse catalogPage = foodService.getAdminCatalogFoods(null, null, 0, 10);
        assertFalse(catalogPage.getItems().isEmpty());
        Food catalogFood = catalogPage.getItems().get(0);
        assertEquals(FoodStatus.CATALOG, catalogFood.getStatus());

        // Normal kullanıcı CATALOG besine ID ile erişememeli (404).
        assertThrows(ResponseStatusException.class, () -> foodService.getFoodById(catalogFood.getId()));

        // Admin besini güncelleyerek PUBLISHED yapabilmeli, sonra tekrar CATALOG'a çekebilmeli.
        PublishFoodRequest patchReq = new PublishFoodRequest();
        patchReq.setKcal(catalogFood.getKcal());
        Food publishedFood = foodService.publishFood(catalogFood.getId(), patchReq);
        assertEquals(FoodStatus.PUBLISHED, publishedFood.getStatus());
        assertEquals(catalogFood.getId(), foodService.getFoodById(catalogFood.getId()).getId());

        Food unpublishedFood = foodService.unpublishFood(catalogFood.getId());
        assertEquals(FoodStatus.CATALOG, unpublishedFood.getStatus());

        // Toplu yayınlama (publish-batch) testi
        List<Long> batchIds = catalogPage.getItems().stream().limit(3).map(Food::getId).toList();
        Map<String, Object> batchResult = foodService.publishFoodsBatch(batchIds);
        assertEquals(true, batchResult.get("success"));
        assertEquals(3, batchResult.get("publishedCount"));

        // Test sonrası durumu geri al (diğer testleri etkilememek için).
        batchIds.forEach(foodService::unpublishFood);
    }

    @Test
    void shouldManageDynamicMealCategoriesPreserveHistoryAndCopyYesterdaySafely() {
        RegisterRequest reg1 = new RegisterRequest();
        reg1.setName("Test");
        reg1.setSurname("Kullanici");
        reg1.setEmail("faz1.test@optimeal.com");
        reg1.setPassword("secret123");
        authService.register(reg1);

        RegisterRequest reg2 = new RegisterRequest();
        reg2.setName("Diger");
        reg2.setSurname("Kullanici");
        reg2.setEmail("faz1.other@optimeal.com");
        reg2.setPassword("secret123");
        authService.register(reg2);

        User user1 = userRepository.findByEmail("faz1.test@optimeal.com").orElseThrow();
        User user2 = userRepository.findByEmail("faz1.other@optimeal.com").orElseThrow();

        // Kayıt anında 4 varsayılan kategori oluşturulmuş olmalı.
        List<MealCategoryDto> defaults = mealCategoryService.getActiveCategories(user1);
        assertEquals(4, defaults.size());
        assertEquals("KAHVALTI", defaults.get(0).getLegacyCode());
        assertEquals("ARA_OGUN", defaults.get(3).getLegacyCode());

        // Özel kategori ekle + aynı isimde ikinci ekleme 400 vermeli.
        MealCategoryDto custom = mealCategoryService.createCategory(user1, new MealCategoryRequest("Antrenman Sonrası", null));
        assertNotNull(custom.getId());
        assertEquals(5, custom.getDisplayOrder());
        assertThrows(IllegalArgumentException.class,
                () -> mealCategoryService.createCategory(user1, new MealCategoryRequest("antrenman sonrası", null)));

        // Başka kullanıcı düzenlemeye/silmeye çalışırsa 403 fırlatmalı.
        assertThrows(AccessDeniedException.class,
                () -> mealCategoryService.updateCategory(user2, custom.getId(), new MealCategoryRequest("Hack", null)));
        assertThrows(AccessDeniedException.class,
                () -> mealCategoryService.deleteCategory(user2, custom.getId()));

        // Yeniden sıralama (reorder) testi
        List<Long> reversed = List.of(custom.getId(), defaults.get(0).getId());
        List<MealCategoryDto> reordered = mealCategoryService.reorderCategories(user1, new ReorderMealCategoriesRequest(reversed));
        assertEquals(custom.getId(), reordered.get(0).getId());
        assertEquals(1, reordered.get(0).getDisplayOrder());

        // Dün tarihine hem legacy mealType ("KAHVALTI") hem custom mealCategoryId ile yemek ekle.
        Food sampleFood = foodService.getAllFoods().get(0);
        LocalDate yesterday = LocalDate.now().minusDays(1);
        LocalDate today = LocalDate.now();

        AddMealItemRequest legacyReq = new AddMealItemRequest();
        legacyReq.setDate(yesterday);
        legacyReq.setMealType("KAHVALTI");
        legacyReq.setFoodId(sampleFood.getId());
        legacyReq.setGrams(100.0);
        mealService.addItemToMeal(user1, legacyReq);

        AddMealItemRequest customReq = new AddMealItemRequest();
        customReq.setDate(yesterday);
        customReq.setMealCategoryId(custom.getId());
        customReq.setFoodId(sampleFood.getId());
        customReq.setGrams(150.0);
        mealService.addItemToMeal(user1, customReq);

        // Özel kategoriyi Soft Delete yap.
        mealCategoryService.deleteCategory(user1, custom.getId());

        // Dünün özetinde silinen kategorideki yemek kaybı OLMAMALI; bugünde sadece 4 aktif kategori dönmeli.
        DailyMealResponse yesterdaySummary = mealService.getDailyMealSummary(user1, yesterday);
        assertEquals(5, yesterdaySummary.getMeals().size());
        assertTrue(yesterdaySummary.getMeals().stream().anyMatch(m -> custom.getId().equals(m.getMealCategoryId()) && m.getItems().size() == 1));

        DailyMealResponse todaySummaryBefore = mealService.getDailyMealSummary(user1, today);
        assertEquals(4, todaySummaryBefore.getMeals().size());

        // Dünü Kopyala: aktif Kahvaltı kopyalanmalı, silinmiş custom kategori güvenle atlanmalı!
        CopyMealRequest copyReq = new CopyMealRequest();
        copyReq.setTargetDate(today);
        CopyMealResponse firstCopy = mealService.copyYesterdayMeals(user1, copyReq);
        assertTrue(firstCopy.isSuccess());
        assertEquals(1, firstCopy.getCopiedCount());
        assertEquals(1, firstCopy.getSkippedInactiveCategories());

        // Aynı güne arka arkaya ikinci kez kopyalama: mükerrer ekleme OLMAMALI!
        CopyMealResponse secondCopy = mealService.copyYesterdayMeals(user1, copyReq);
        assertTrue(secondCopy.isSuccess());
        assertEquals(0, secondCopy.getCopiedCount());
        assertEquals(1, secondCopy.getSkippedDuplicates());

        // Boş bir günden kopyalama: 500 fırlatmadan temiz JSON dönmeli.
        CopyMealRequest emptyCopyReq = new CopyMealRequest();
        emptyCopyReq.setSourceDate(LocalDate.now().minusDays(20));
        emptyCopyReq.setTargetDate(today);
        CopyMealResponse emptyCopy = mealService.copyYesterdayMeals(user1, emptyCopyReq);
        assertTrue(emptyCopy.isSuccess());
        assertEquals(0, emptyCopy.getCopiedCount());

        // Son aktif kategori silinemez kuralı testi: 3 kategoriyi sil, son 1'i silerken 400 fırlatmalı.
        List<MealCategoryDto> remaining = mealCategoryService.getActiveCategories(user1);
        for (int i = 0; i < remaining.size() - 1; i++) {
            mealCategoryService.deleteCategory(user1, remaining.get(i).getId());
        }
        Long lastActiveId = mealCategoryService.getActiveCategories(user1).get(0).getId();
        assertThrows(IllegalArgumentException.class, () -> mealCategoryService.deleteCategory(user1, lastActiveId));
    }

    @Test
    void shouldTrackWeightHistoryAndCalorieBankingFlag() {
        RegisterRequest reg = new RegisterRequest();
        reg.setName("Kilo");
        reg.setSurname("Takip");
        reg.setEmail("faz1.weight@optimeal.com");
        reg.setPassword("secret123");
        authService.register(reg);

        User user = userRepository.findByEmail("faz1.weight@optimeal.com").orElseThrow();

        OnboardingRequest onboarding = new OnboardingRequest();
        onboarding.setGender(Gender.MALE);
        onboarding.setAge(28);
        onboarding.setHeight(180.0);
        onboarding.setCurrentWeight(85.0);
        onboarding.setTargetWeight(78.0);
        onboarding.setGoal(Goal.LOSE_WEIGHT);
        onboarding.setPace(Pace.BALANCED);
        onboarding.setActivityFrequency(ActivityFrequency.DAYS_3_5);
        onboarding.setActivityIntensity(ActivityIntensity.ADVANCED_WEIGHT);
        onboarding.setConditionLevel(ConditionLevel.INTERMEDIATE);
        onboarding.setAllergies(Set.of());
        onboarding.setChronicConditions(Set.of());
        onboarding.setCalorieBankingEnabled(true);

        ProfileResponse profile = userProfileService.saveOnboarding(user, onboarding);
        assertEquals(true, profile.getCalorieBankingEnabled());

        // Onboarding bugüne ait WeightLog kaydını otomatik oluşturmalı.
        List<WeightLogDto> history1 = userProfileService.getWeightHistory(user);
        assertEquals(1, history1.size());
        assertEquals(85.0, history1.get(0).getWeightKg());

        // Geçmiş tarihli bir ölçüm + bugün için güncel ölçüm ekle.
        WeightLogRequest pastLog = new WeightLogRequest();
        pastLog.setWeightKg(86.2);
        pastLog.setRecordedDate(LocalDate.now().minusDays(7));
        pastLog.setNote("Başlangıç haftası");
        userProfileService.recordWeightLog(user, pastLog);

        WeightLogRequest todayLog = new WeightLogRequest();
        todayLog.setWeightKg(84.3);
        todayLog.setNote("Sabah aç karnına");
        userProfileService.recordWeightLog(user, todayLog);

        List<WeightLogDto> history2 = userProfileService.getWeightHistory(user);
        assertEquals(2, history2.size());
        assertEquals(86.2, history2.get(0).getWeightKg());
        assertEquals(84.3, history2.get(1).getWeightKg());
        assertEquals("Sabah aç karnına", history2.get(1).getNote());

        // Profildeki currentWeight alanı 84.3 kg olarak güncellenmiş olmalı.
        ProfileResponse updatedProfile = userProfileService.getProfile(user);
        assertEquals(84.3, updatedProfile.getCurrentWeight());
        assertEquals(true, updatedProfile.getCalorieBankingEnabled());
    }

    @Test
    void shouldRankSearchResultsByFoodNameRelevanceBeforeCategoryMatch() {
        // 1. "süt" ve aksansız "sut" aramalarında ilk 5 sonucun TAMAMININ adında "süt" bulunmalı (yumurta/zeytin asla üstte olmamalı)
        for (String q : List.of("süt", "sut")) {
            List<Food> milkResults = foodService.searchFoods(q);
            assertTrue(milkResults.size() >= 5, "'" + q + "' araması en az 5 sonuç döndürmeli");
            for (int i = 0; i < 5; i++) {
                String foldedName = foodSearchRanker.foldAscii(milkResults.get(i).getName());
                assertTrue(
                        foldedName.contains("sut"),
                        "'" + q + "' aramasında ilk 5 sonucun adı 'süt' içermeli, bulunan #" + (i + 1) + ": " + milkResults.get(i).getName()
                );
            }
        }

        // 2. "yumurta" aramasında ilk 4 sonuç yumurta olmalı
        List<Food> eggResults = foodService.searchFoods("yumurta");
        assertTrue(eggResults.size() >= 4);
        for (int i = 0; i < 4; i++) {
            assertTrue(
                    foodSearchRanker.foldAscii(eggResults.get(i).getName()).contains("yumurta"),
                    "Yumurta aramasında ilk 4 sonuç yumurta olmalı: " + eggResults.get(i).getName()
            );
        }

        // 3. "tavuk", "yulaf", "ekmek", "et" aramalarında ilk 5 sonucun tamamı ilgili besin adını taşımalı
        for (String q : List.of("tavuk", "yulaf")) {
            List<Food> results = foodService.searchFoods(q);
            assertTrue(results.size() >= 5);
            for (int i = 0; i < 5; i++) {
                assertTrue(
                        foodSearchRanker.foldAscii(results.get(i).getName()).contains(q),
                        "'" + q + "' aramasında üst sonuç ilgili besin olmalı: " + results.get(i).getName()
                );
            }
        }

        List<Food> breadResults = foodService.searchFoods("ekmek");
        assertTrue(breadResults.size() >= 5);
        for (int i = 0; i < 5; i++) {
            assertTrue(
                    foodSearchRanker.foldAscii(breadResults.get(i).getName()).contains("ekme"),
                    "Ekmek aramasında ilk 5 sonuç ekmek olmalı: " + breadResults.get(i).getName()
            );
        }

        List<Food> meatResults = foodService.searchFoods("et");
        assertTrue(meatResults.size() >= 5);
        for (int i = 0; i < 5; i++) {
            String trName = foodSearchRanker.normalizeTr(meatResults.get(i).getName());
            assertTrue(
                    trName.contains("et"),
                    "'et' aramasında ilk 5 sonuç doğrudan et yemeği olmalı: " + meatResults.get(i).getName()
            );
        }

        // 4. "su" aramasında ilk sonuç İçme Suyu olmalı ve kısa sorgu "süt" kelimesine yanlışlıkla eşleşmemeli
        List<Food> waterResults = foodService.searchFoods("su");
        assertFalse(waterResults.isEmpty());
        assertEquals("İçme Suyu", waterResults.get(0).getName());
        assertFalse(foodSearchRanker.normalizeTr(waterResults.get(0).getName()).contains("süt"));

        // 5. Admin aramasında da alaka sıralaması uygulanmalı
        AdminFoodListResponse adminMilk = foodService.getAdminFoods("ALL", null, "sut", 0, 10);
        assertTrue(adminMilk.getItems().size() >= 5);
        for (int i = 0; i < 5; i++) {
            assertTrue(
                    foodSearchRanker.foldAscii(adminMilk.getItems().get(i).getName()).contains("sut"),
                    "Admin aramasında ilk 5 sonucun adı 'süt' içermeli: " + adminMilk.getItems().get(i).getName()
            );
        }
    }

    @Test
    void shouldScaleCustomGramsAccuratelyWithoutDoubleMultiplicationAndRejectOutOfBounds() {
        User demoUser = userRepository.findByEmail("demo@optimeal.com").orElseThrow();
        Food oats = foodService.searchFoods("Yulaf Ezmesi (Kuru)").get(0);
        assertEquals("Yulaf Ezmesi (Kuru)", oats.getName());

        LocalDate gramsTestDate = LocalDate.now().minusDays(4);

        // Durum A: portionType=GRAMS, grams=100, quantity=100 -> asla 100*100=10000g (37900 kcal) olmamalı!
        AddMealItemRequest bothHundred = new AddMealItemRequest();
        bothHundred.setDate(gramsTestDate);
        bothHundred.setMealType("KAHVALTI");
        bothHundred.setFoodId(oats.getId());
        bothHundred.setPortionType(PortionType.GRAMS);
        bothHundred.setGrams(100.0);
        bothHundred.setQuantity(100.0);
        MealItemDto dtoA = mealService.addItemToMeal(demoUser, bothHundred);
        assertEquals(100.0, dtoA.getGrams(), 0.01);
        assertTrue(dtoA.getCalculatedKcal() >= 350.0 && dtoA.getCalculatedKcal() <= 420.0,
                "100g yulaf ezmesi kalorisi 350-420 kcal aralığında olmalı: " + dtoA.getCalculatedKcal());

        // Durum B: portionType=PORTION, grams=100, quantity=100 -> net grams doğrudan kullanılmalı, çift çarpım yok
        AddMealItemRequest portionWithGrams = new AddMealItemRequest();
        portionWithGrams.setDate(gramsTestDate);
        portionWithGrams.setMealType("ARA_OGUN");
        portionWithGrams.setFoodId(oats.getId());
        portionWithGrams.setPortionType(PortionType.PORTION);
        portionWithGrams.setGrams(100.0);
        portionWithGrams.setQuantity(100.0);
        MealItemDto dtoB = mealService.addItemToMeal(demoUser, portionWithGrams);
        assertEquals(100.0, dtoB.getGrams(), 0.01);
        assertTrue(dtoB.getCalculatedKcal() >= 350.0 && dtoB.getCalculatedKcal() <= 420.0);

        // Durum C: Batch ekleme 50g -> yarı kalori (~189.5 kcal)
        AddMealItemRequest halfReq = new AddMealItemRequest();
        halfReq.setFoodId(oats.getId());
        halfReq.setPortionType(PortionType.GRAMS);
        halfReq.setGrams(50.0);
        halfReq.setQuantity(50.0);
        BatchAddMealItemsRequest batchReq = new BatchAddMealItemsRequest();
        batchReq.setDate(gramsTestDate);
        batchReq.setMealType("OGLE");
        batchReq.setItems(List.of(halfReq));
        List<MealItemDto> batchDtos = mealService.addItemsBatch(demoUser, batchReq);
        assertEquals(1, batchDtos.size());
        assertEquals(50.0, batchDtos.get(0).getGrams(), 0.01);
        assertTrue(batchDtos.get(0).getCalculatedKcal() >= 175.0 && batchDtos.get(0).getCalculatedKcal() <= 210.0);

        // Durum D: Bozuk / sınır dışı gramajlar 400 Bad Request (IllegalArgumentException) fırlatmalı
        for (double badGrams : List.of(0.0, -25.0, 5001.0, 6000.0)) {
            AddMealItemRequest badReq = new AddMealItemRequest();
            badReq.setDate(gramsTestDate);
            badReq.setMealType("KAHVALTI");
            badReq.setFoodId(oats.getId());
            badReq.setPortionType(PortionType.GRAMS);
            badReq.setGrams(badGrams);
            assertThrows(IllegalArgumentException.class, () -> mealService.addItemToMeal(demoUser, badReq),
                    "Geçersiz gramaj reddedilmeli: " + badGrams);
        }
    }
}

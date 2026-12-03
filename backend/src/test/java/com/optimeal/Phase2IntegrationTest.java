package com.optimeal;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.optimeal.entity.Food;
import com.optimeal.enums.FoodStatus;
import com.optimeal.repository.FoodRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Faz 2'de eklenen tüm karar destek, Smart Combo, Smart Swap, Besin İnceleme ve Analitik HTTP uçlarını gerçek JWT akışıyla uçtan uca test eden MockMvc entegrasyon test sınıfıdır.
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:optimeal_phase2_mvc_test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.h2.console.enabled=false"
})
class Phase2IntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private FoodRepository foodRepository;

    private String loginDemoAndGetToken() throws Exception {
        String body = "{\"email\":\"demo@optimeal.com\",\"password\":\"demo123\"}";
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
        return root.get("token").asText();
    }

    @Test
    void shouldExecuteAllPhase2EndpointsEndToEndWithRealJwtAndAnonymousSupport() throws Exception {
        String token = loginDemoAndGetToken();
        String today = LocalDate.now().toString();

        Food publishedPizza = foodRepository.findByStatusOrderByIdAsc(FoodStatus.PUBLISHED).stream()
                .filter(f -> f.getName().toLowerCase().contains("pizza"))
                .findFirst()
                .orElseGet(() -> foodRepository.findByStatusOrderByIdAsc(FoodStatus.PUBLISHED).get(0));

        Food catalogFood = foodRepository.findByStatusOrderByIdAsc(FoodStatus.CATALOG).get(0);

        // 1. GET /api/foods/recommended — hem anonim (eski testConnection uyumu) hem JWT ile 200 dönmeli
        mockMvc.perform(get("/api/foods/recommended?limit=5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$[0].matchScore").isNumber())
                .andExpect(jsonPath("$[0].suggestedGrams").isNumber())
                .andExpect(jsonPath("$[0].recommendationReason").isNotEmpty());

        mockMvc.perform(get("/api/foods/recommended?mealType=KAHVALTI&limit=5&date=" + today)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$[0].id").isNumber())
                .andExpect(jsonPath("$[0].matchScore").isNumber())
                .andExpect(jsonPath("$[0].suggestedKcal").isNumber());

        // 2. GET /api/recommendations/daily — JWT ile kalan açıklar ve öneri özeti dönmeli
        mockMvc.perform(get("/api/recommendations/daily?date=" + today + "&limit=8")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.effectiveTargetKcal").isNumber())
                .andExpect(jsonPath("$.remainingKcal").isNumber())
                .andExpect(jsonPath("$.dominantNeed").isNotEmpty())
                .andExpect(jsonPath("$.statusMessage").isNotEmpty())
                .andExpect(jsonPath("$.items", hasSize(greaterThan(0))));

        // 3. GET /api/meals/smart-combo — 2-3 besinlik kombinasyon üretmeli ve batch eklemeye hazır formatta olmalı
        MvcResult comboResult = mockMvc.perform(get("/api/meals/smart-combo?date=" + today + "&comboCount=3&targetKcalOverride=650")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feasible").value(true))
                .andExpect(jsonPath("$.combos", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.combos[0].matchPercentage").isNumber())
                .andExpect(jsonPath("$.combos[0].items", hasSize(greaterThanOrEqualTo(2))))
                .andExpect(jsonPath("$.combos[0].items[0].foodId").isNumber())
                .andExpect(jsonPath("$.combos[0].items[0].grams").isNumber())
                .andReturn();

        // Smart Combo çıktısındaki ilk kombinasyonu doğrudan POST /api/meals/items/batch ucuna gönderip kaydet!
        JsonNode firstComboItems = objectMapper.readTree(comboResult.getResponse().getContentAsString())
                .get("combos").get(0).get("items");
        String batchPayload = "{\"date\":\"" + today + "\",\"mealType\":\"OGLE\",\"items\":" + firstComboItems.toString() + "}";
        mockMvc.perform(post("/api/meals/items/batch")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(batchPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(firstComboItems.size())));

        // 4. GET /api/foods/{id}/alternatives — PUBLISHED için alternatif dönmeli, CATALOG için 404 dönmeli
        mockMvc.perform(get("/api/foods/" + publishedPizza.getId() + "/alternatives?limit=4")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$[0].swapScore").isNumber())
                .andExpect(jsonPath("$[0].swapReason").isNotEmpty())
                .andExpect(jsonPath("$[0].kcalDiffPer100").isNumber());

        mockMvc.perform(get("/api/foods/" + catalogFood.getId() + "/alternatives")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());

        // 5. GET /api/foods/{id}/inspect — hem anonim hem JWT ile sorunsuz çalışmalı
        mockMvc.perform(get("/api/foods/" + publishedPizza.getId() + "/inspect?grams=150"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(false))
                .andExpect(jsonPath("$.grams").value(150.0))
                .andExpect(jsonPath("$.scaledKcal").isNumber())
                .andExpect(jsonPath("$.alternatives").isArray());

        mockMvc.perform(get("/api/foods/" + publishedPizza.getId() + "/inspect?grams=150&date=" + today)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.isSafeForUser").isBoolean())
                .andExpect(jsonPath("$.percentOfDailyKcal").isNumber())
                .andExpect(jsonPath("$.percentOfRemainingKcal").isNumber())
                .andExpect(jsonPath("$.alternatives", hasSize(lessThanOrEqualTo(3))));

        // 6. GET /api/analytics/daily-score — az önce öğün eklendiği için hasData=true, >0 skor + warnings/coachInsights/quickFoodSuggestions dizileri dönmeli
        mockMvc.perform(get("/api/analytics/daily-score?date=" + today)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasData").value(true))
                .andExpect(jsonPath("$.totalScore", greaterThan(0)))
                .andExpect(jsonPath("$.grade").isNotEmpty())
                .andExpect(jsonPath("$.diagnoses", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$.warnings").isArray())
                .andExpect(jsonPath("$.coachInsights", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.quickFoodSuggestions", hasSize(greaterThanOrEqualTo(1))));

        // 7. GET /api/analytics/weekly — 7 gün + özet + kilo eğrisi
        mockMvc.perform(get("/api/analytics/weekly?endDate=" + today)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days", hasSize(7)))
                .andExpect(jsonPath("$.summary.activeDaysCount", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.weightTrend.logs", hasSize(greaterThanOrEqualTo(1))));

        // 8. GET /api/analytics/calorie-banking ve PATCH /api/analytics/calorie-banking/toggle
        // Not: Sunum seed'i demo hesabını Calorie Banking AÇIK ve haftanın geçmiş günleri dolu olarak başlatır.
        mockMvc.perform(get("/api/analytics/calorie-banking?date=" + today)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.weeklyBudgetKcal").isNumber())
                .andExpect(jsonPath("$.safetyFloorKcal").isNumber())
                .andExpect(jsonPath("$.previewMessage").isNotEmpty());

        // Kapat -> etkin hedef temel hedefe eşitlenmeli; tekrar aç -> telafi modu geri gelmeli (başlangıç durumundan bağımsız deterministik akış).
        mockMvc.perform(patch("/api/analytics/calorie-banking/toggle")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":false,\"date\":\"" + today + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));

        mockMvc.perform(patch("/api/analytics/calorie-banking/toggle")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":true,\"date\":\"" + today + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true));

        // 9. GET /api/meals/daily entegrasyonu — yeni Calorie Banking alanları geriye dönük uyumlu şekilde dolu dönmeli
        mockMvc.perform(get("/api/meals/daily?date=" + today)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.calorieBankingEnabled").value(true))
                .andExpect(jsonPath("$.effectiveTargetKcal").isNumber())
                .andExpect(jsonPath("$.calorieBankingAdjustment").isNumber())
                .andExpect(jsonPath("$.meals", hasSize(greaterThanOrEqualTo(4))));
    }

    @Test
    void shouldVerifySearchRankingGramsGuard12MicronutrientsAndCalendarWeekOverHttp() throws Exception {
        String token = loginDemoAndGetToken();

        // 1. GET /api/foods/search?q=süt -> ilk 5 sonucun adı "süt" içermeli
        MvcResult searchRes = mockMvc.perform(get("/api/foods/search")
                        .param("q", "süt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(5))))
                .andReturn();
        JsonNode searchArr = objectMapper.readTree(searchRes.getResponse().getContentAsString(StandardCharsets.UTF_8));
        Locale tr = Locale.forLanguageTag("tr-TR");
        for (int i = 0; i < 5; i++) {
            String foodName = searchArr.get(i).get("name").asText().toLowerCase(tr);
            assertTrue(foodName.contains("süt"), "HTTP süt araması ilk 5 içinde ilgisiz besin döndü: " + foodName);
        }

        // 2. Özel gramaj çarpım testi (POST /api/meals/items -> 100g Yulaf Ezmesi = 350-420 kcal) + sınır dışı 400 kontrolü
        Food oats = foodRepository.findByStatusOrderByIdAsc(FoodStatus.PUBLISHED).stream()
                .filter(f -> f.getName().equals("Yulaf Ezmesi (Kuru)"))
                .findFirst()
                .orElseThrow();

        LocalDate monday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate tuesday = monday.plusDays(1);
        LocalDate wednesday = monday.plusDays(2);

        String validGramsPayload = String.format(Locale.ROOT,
                "{\"date\":\"%s\",\"mealType\":\"KAHVALTI\",\"foodId\":%d,\"portionType\":\"GRAMS\",\"grams\":100,\"quantity\":100}",
                wednesday, oats.getId()
        );
        mockMvc.perform(post("/api/meals/items")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validGramsPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grams").value(100.0))
                .andExpect(jsonPath("$.calculatedKcal", allOf(greaterThanOrEqualTo(350.0), lessThanOrEqualTo(420.0))))
                .andExpect(jsonPath("$.calculatedMagnesium", greaterThan(50.0)));

        for (String badGrams : new String[]{"0", "-5", "6000"}) {
            String badPayload = String.format(Locale.ROOT,
                    "{\"date\":\"%s\",\"mealType\":\"KAHVALTI\",\"foodId\":%d,\"portionType\":\"GRAMS\",\"grams\":%s}",
                    wednesday, oats.getId(), badGrams
            );
            mockMvc.perform(post("/api/meals/items")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(badPayload))
                    .andExpect(status().isBadRequest());
        }

        // 3. GET /api/meals/daily -> 12 mikro besin & RDA alanları dolu
        mockMvc.perform(get("/api/meals/daily?date=" + wednesday)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totals.magnesium", greaterThan(50.0)))
                .andExpect(jsonPath("$.totals.potassium", greaterThan(100.0)))
                .andExpect(jsonPath("$.totals.zinc", greaterThan(1.0)))
                .andExpect(jsonPath("$.totals.rdaPercentages.magnesium", greaterThan(0.0)))
                .andExpect(jsonPath("$.targets.vitaminD").value(15.0))
                .andExpect(jsonPath("$.targets.sodium").value(2300.0))
                .andExpect(jsonPath("$.micronutrients", hasSize(13)));

        // 4. GET /api/foods/{id}/inspect?grams=200 -> 12 mikro besin ölçekleme ve RDA listesi
        Food egg = foodRepository.findByStatusOrderByIdAsc(FoodStatus.PUBLISHED).stream()
                .filter(f -> f.getName().equals("Haşlanmış Yumurta (Tam)"))
                .findFirst()
                .orElseThrow();
        mockMvc.perform(get("/api/foods/" + egg.getId() + "/inspect?grams=200&date=" + wednesday)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scaledVitaminD", greaterThan(2.0)))
                .andExpect(jsonPath("$.scaledVitaminB12", greaterThan(1.0)))
                .andExpect(jsonPath("$.scaledFolate", greaterThan(50.0)))
                .andExpect(jsonPath("$.micronutrientRdaTargets.folate").value(400.0))
                .andExpect(jsonPath("$.micronutrients", hasSize(13)));

        // 5. GET /api/analytics/weekly?weekDate=<tuesday> -> Pazartesi-Pazar haftası dönüp Çarşamba'yı dolu göstermeli
        mockMvc.perform(get("/api/analytics/weekly?weekDate=" + tuesday)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weekStartDate").value(monday.toString()))
                .andExpect(jsonPath("$.weekEndDate").value(monday.plusDays(6).toString()))
                .andExpect(jsonPath("$.isCurrentWeek").value(true))
                .andExpect(jsonPath("$.days", hasSize(7)))
                .andExpect(jsonPath("$.days[0].date").value(monday.toString()))
                .andExpect(jsonPath("$.days[2].date").value(wednesday.toString()))
                .andExpect(jsonPath("$.days[2].consumedKcal", greaterThanOrEqualTo(350.0)));
    }

    @Test
    void shouldUpdateMealItemGramsRecalculate12MicronutrientsAndMoveCategorySafely() throws Exception {
        String token = loginDemoAndGetToken();

        // İkinci bir kullanıcı oluştur (yetkisiz 403 kontrolü için)
        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Other\",\"surname\":\"User\",\"email\":\"edit.other@optimeal.com\",\"password\":\"secret123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String otherToken = objectMapper.readTree(regRes.getResponse().getContentAsString()).get("token").asText();

        // Kullanıcının aktif öğün kategorilerini al (Kahvaltı & Öğle Yemeği)
        MvcResult catsRes = mockMvc.perform(get("/api/meal-categories")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode catsArr = objectMapper.readTree(catsRes.getResponse().getContentAsString(StandardCharsets.UTF_8));
        long kahvaltiId = catsArr.get(0).get("id").asLong();
        long ogleId = catsArr.get(1).get("id").asLong();

        Food oats = foodRepository.findByStatusOrderByIdAsc(FoodStatus.PUBLISHED).stream()
                .filter(f -> f.getName().equals("Yulaf Ezmesi (Kuru)"))
                .findFirst()
                .orElseThrow();

        LocalDate editDate = LocalDate.now().plusDays(14);
        String addPayload = String.format(Locale.ROOT,
                "{\"date\":\"%s\",\"mealCategoryId\":%d,\"foodId\":%d,\"portionType\":\"GRAMS\",\"grams\":100,\"quantity\":1,\"portionLabel\":\"100g\"}",
                editDate, kahvaltiId, oats.getId()
        );
        MvcResult addRes = mockMvc.perform(post("/api/meals/items")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grams").value(100.0))
                .andExpect(jsonPath("$.mealCategoryId").value(kahvaltiId))
                .andReturn();

        JsonNode addedNode = objectMapper.readTree(addRes.getResponse().getContentAsString(StandardCharsets.UTF_8));
        long itemId = addedNode.get("id").asLong();
        double mag100 = addedNode.get("calculatedMagnesium").asDouble();
        assertTrue(mag100 > 50.0);

        // Başka kullanıcı güncellerse 403 Forbidden dönmeli
        mockMvc.perform(put("/api/meals/items/" + itemId)
                        .header("Authorization", "Bearer " + otherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"portionType\":\"GRAMS\",\"grams\":60}"))
                .andExpect(status().isForbidden());

        // Olmayan ID 404 Not Found dönmeli
        mockMvc.perform(put("/api/meals/items/999999")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"portionType\":\"GRAMS\",\"grams\":60}"))
                .andExpect(status().isNotFound());

        // Geçersiz gramajlar (0, -5, 6000) 400 Bad Request dönmeli
        for (String bad : new String[]{"0", "-5", "6000"}) {
            mockMvc.perform(put("/api/meals/items/" + itemId)
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"portionType\":\"GRAMS\",\"grams\":" + bad + "}"))
                    .andExpect(status().isBadRequest());
        }

        // Geçerli güncelleme: 60g yap ve Öğle Yemeği kategorisine taşı
        String updatePayload = String.format(Locale.ROOT,
                "{\"portionType\":\"GRAMS\",\"grams\":60,\"quantity\":1,\"portionLabel\":\"60g\",\"mealCategoryId\":%d}",
                ogleId
        );
        MvcResult updateRes = mockMvc.perform(put("/api/meals/items/" + itemId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(itemId))
                .andExpect(jsonPath("$.grams").value(60.0))
                .andExpect(jsonPath("$.portionDescription").value("60g"))
                .andExpect(jsonPath("$.mealCategoryId").value(ogleId))
                .andExpect(jsonPath("$.calculatedKcal", allOf(greaterThanOrEqualTo(210.0), lessThanOrEqualTo(255.0))))
                .andExpect(jsonPath("$.foodKcalPer100", greaterThan(340.0)))
                .andReturn();

        JsonNode updatedNode = objectMapper.readTree(updateRes.getResponse().getContentAsString(StandardCharsets.UTF_8));
        double expectedMag60 = Math.round((mag100 * 0.6) * 10.0) / 10.0;
        assertEquals(expectedMag60, updatedNode.get("calculatedMagnesium").asDouble(), 0.25);

        // Günlük özet Kahvaltı'da 0, Öğle Yemeği'nde 1 öğe (~227 kcal) göstermeli
        MvcResult dailyAfter = mockMvc.perform(get("/api/meals/daily?date=" + editDate)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totals.kcal", allOf(greaterThanOrEqualTo(210.0), lessThanOrEqualTo(255.0))))
                .andExpect(jsonPath("$.meals[0].items", hasSize(0)))
                .andExpect(jsonPath("$.meals[1].items", hasSize(1)))
                .andExpect(jsonPath("$.meals[1].items[0].id").value(itemId))
                .andReturn();
        assertNotNull(dailyAfter);
    }
}

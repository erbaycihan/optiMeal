package com.optimeal;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.optimeal.dto.FoodSeedDto;
import com.optimeal.entity.PortionOption;
import com.optimeal.enums.FoodStatus;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.io.InputStream;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

// resources/data/foods/*.json dosyalarındaki tüm besin kataloğunu syntax, sayı, benzersizlik, makro-kalori tutarlılığı ve 12 mikro besin sınırları açısından doğrulayan birim test sınıfıdır.
class FoodCatalogJsonValidationTest {

    private static final Locale TR_LOCALE = Locale.forLanguageTag("tr-TR");

    @Test
    void shouldValidateAllFoodCatalogJsonFiles() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        Resource[] resources = resolver.getResources("classpath*:data/foods/*.json");

        assertEquals(10, resources.length, "10 adet kategori JSON dosyası bulunmalıdır");

        Set<String> seenNames = new HashSet<>();
        List<String> duplicates = new ArrayList<>();
        List<String> macroErrors = new ArrayList<>();
        List<String> microErrors = new ArrayList<>();

        int totalCount = 0;
        int publishedCount = 0;
        int catalogCount = 0;

        for (Resource resource : resources) {
            try (InputStream is = resource.getInputStream()) {
                List<FoodSeedDto> foods = mapper.readValue(is, new TypeReference<List<FoodSeedDto>>() {});
                assertNotNull(foods, "JSON dosyası boş olmamalı: " + resource.getFilename());
                assertTrue(foods.size() >= 105, "Her kategoride en az 105 besin olmalı: " + resource.getFilename() + " -> " + foods.size());

                for (FoodSeedDto food : foods) {
                    totalCount++;
                    assertNotNull(food.getName(), "Besin adı null olamaz");
                    assertFalse(food.getName().isBlank(), "Besin adı boş olamaz");
                    assertNotNull(food.getCategory(), "Kategori boş olamaz: " + food.getName());
                    assertNotNull(food.getStatus(), "Status boş olamaz: " + food.getName());
                    assertNotNull(food.getQualityRating(), "QualityRating boş olamaz: " + food.getName());
                    assertNotNull(food.getBaseUnit(), "BaseUnit boş olamaz: " + food.getName());
                    assertNotNull(food.getPortionOptions(), "Porsiyon listesi null olamaz: " + food.getName());
                    assertFalse(food.getPortionOptions().isEmpty(), "En az 1 porsiyon seçeneği olmalı: " + food.getName());

                    for (PortionOption portion : food.getPortionOptions()) {
                        assertNotNull(portion.getLabel(), "Porsiyon etiketi null olamaz: " + food.getName());
                        assertFalse(portion.getLabel().isBlank(), "Porsiyon etiketi boş olamaz: " + food.getName());
                        assertNotNull(portion.getGramWeight(), "Porsiyon gramajı null olamaz: " + food.getName());
                        assertTrue(portion.getGramWeight() > 0, "Porsiyon gramajı pozitif olmalı: " + food.getName());
                    }

                    if (food.getStatus() == FoodStatus.PUBLISHED) {
                        publishedCount++;
                    } else if (food.getStatus() == FoodStatus.CATALOG) {
                        catalogCount++;
                    }

                    String normalized = food.getName().trim().replaceAll("\\s+", " ").toLowerCase(TR_LOCALE);
                    if (!seenNames.add(normalized)) {
                        duplicates.add(food.getName() + " (" + resource.getFilename() + ")");
                    }

                    double kcal = food.getKcal();
                    double prot = food.getProtein();
                    double carbs = food.getCarbs();
                    double fat = food.getFat();
                    double fiber = food.getFiber();

                    if (kcal < 0 || prot < 0 || carbs < 0 || fat < 0 || fiber < 0) {
                        macroErrors.add("Negatif makro/kalori: " + food.getName());
                    }
                    if (fiber > carbs + 0.5) {
                        macroErrors.add("Lif karbonhidrattan büyük: " + food.getName());
                    }
                    if (prot + carbs + fat > 101.0) {
                        macroErrors.add("Makro toplamı 100g'ı aşıyor: " + food.getName());
                    }
                    if (prot + carbs + fat == 0.0 && kcal > 5.0) {
                        macroErrors.add("0 makrolu yüksek kalorili kayıt: " + food.getName());
                    }

                    if (kcal >= 15.0) {
                        double rawKcal = (prot * 4.0) + (carbs * 4.0) + (fat * 9.0);
                        double netCarbs = Math.max(0.0, carbs - fiber);
                        double fiberAdjKcal = (prot * 4.0) + (netCarbs * 4.0) + (fiber * 2.0) + (fat * 9.0);
                        double rawDiff = Math.abs(kcal - rawKcal) / Math.max(rawKcal, 1.0);
                        double fibDiff = Math.abs(kcal - fiberAdjKcal) / Math.max(fiberAdjKcal, 1.0);
                        if (rawDiff > 0.15 && fibDiff > 0.15) {
                            macroErrors.add(String.format(
                                    "Kalori-makro tutarsızlığı: %s (kcal=%.1f, raw=%.1f, fibAdj=%.1f)",
                                    food.getName(), kcal, rawKcal, fiberAdjKcal
                            ));
                        }
                    }

                    // 12 Mikro Besin aralık ve fizyolojik üst sınır kontrolü
                    checkMicroBound(microErrors, food.getName(), "vitaminA", food.getVitaminAMcgPer100(), 8000.0);
                    checkMicroBound(microErrors, food.getName(), "vitaminC", food.getVitaminCMgPer100(), 300.0);
                    checkMicroBound(microErrors, food.getName(), "vitaminD", food.getVitaminDMcgPer100(), 50.0);
                    checkMicroBound(microErrors, food.getName(), "vitaminE", food.getVitaminEMgPer100(), 150.0);
                    checkMicroBound(microErrors, food.getName(), "vitaminB12", food.getVitaminB12McgPer100(), 85.0);
                    checkMicroBound(microErrors, food.getName(), "folate", food.getFolateMcgPer100(), 700.0);
                    checkMicroBound(microErrors, food.getName(), "calcium", food.getCalciumMgPer100(), 1500.0);
                    checkMicroBound(microErrors, food.getName(), "iron", food.getIronMgPer100(), 50.0);
                    checkMicroBound(microErrors, food.getName(), "magnesium", food.getMagnesiumMgPer100(), 800.0);
                    checkMicroBound(microErrors, food.getName(), "potassium", food.getPotassiumMgPer100(), 2500.0);
                    checkMicroBound(microErrors, food.getName(), "zinc", food.getZincMgPer100(), 25.0);
                    checkMicroBound(microErrors, food.getName(), "sodium", food.getSodiumMgPer100(), 5000.0);
                }
            }
        }

        assertTrue(duplicates.isEmpty(), "Mükerrer besin isimleri bulundu: " + duplicates);
        assertTrue(macroErrors.isEmpty(), "Bozuk makro/kalori kayıtları bulundu: " + macroErrors);
        assertTrue(microErrors.isEmpty(), "Geçersiz mikro besin kayıtları bulundu: " + microErrors);
        assertTrue(totalCount >= 1000, "Toplam benzersiz besin sayısı >= 1000 olmalı (mevcut: " + totalCount + ")");
        assertTrue(publishedCount >= 250, "PUBLISHED besin sayısı >= 250 olmalı (mevcut: " + publishedCount + ")");
        assertTrue(catalogCount >= 750, "CATALOG besin sayısı >= 750 olmalı (mevcut: " + catalogCount + ")");
    }

    @Test
    void shouldCarryRealisticMicronutrientsAcrossStapleFoodsAndZeroForPlainWater() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        Resource[] resources = resolver.getResources("classpath*:data/foods/*.json");

        Map<String, FoodSeedDto> byName = new HashMap<>();
        for (Resource resource : resources) {
            try (InputStream is = resource.getInputStream()) {
                List<FoodSeedDto> foods = mapper.readValue(is, new TypeReference<List<FoodSeedDto>>() {});
                for (FoodSeedDto dto : foods) {
                    byName.put(dto.getName(), dto);
                }
            }
        }

        FoodSeedDto milk = byName.get("Tam Yağlı İnek Sütü");
        assertNotNull(milk);
        assertTrue(milk.getCalciumMgPer100() >= 100.0);
        assertTrue(milk.getVitaminB12McgPer100() > 0.2);
        assertTrue(milk.getPotassiumMgPer100() >= 100.0);
        assertTrue(milk.getSodiumMgPer100() > 20.0);

        FoodSeedDto egg = byName.get("Haşlanmış Yumurta (Tam)");
        assertNotNull(egg);
        assertTrue(egg.getVitaminAMcgPer100() > 100.0);
        assertTrue(egg.getVitaminDMcgPer100() >= 1.5);
        assertTrue(egg.getVitaminEMgPer100() > 0.5);
        assertTrue(egg.getVitaminB12McgPer100() >= 0.8);
        assertTrue(egg.getFolateMcgPer100() >= 30.0);
        assertTrue(egg.getZincMgPer100() >= 0.8);

        FoodSeedDto oats = byName.get("Yulaf Ezmesi (Kuru)");
        assertNotNull(oats);
        assertTrue(oats.getMagnesiumMgPer100() >= 100.0);
        assertTrue(oats.getIronMgPer100() >= 3.0);
        assertTrue(oats.getZincMgPer100() >= 2.5);
        assertTrue(oats.getFolateMcgPer100() >= 20.0);
        assertTrue(oats.getPotassiumMgPer100() >= 300.0);
        assertEquals(0.0, oats.getVitaminB12McgPer100(), 0.001);

        FoodSeedDto chicken = byName.get("Tavuk Göğsü (Izgara / Yağsız)");
        assertNotNull(chicken);
        assertTrue(chicken.getVitaminB12McgPer100() > 0.2);
        assertTrue(chicken.getPotassiumMgPer100() >= 200.0);
        assertTrue(chicken.getMagnesiumMgPer100() >= 20.0);
        assertTrue(chicken.getZincMgPer100() >= 0.8);

        FoodSeedDto orange = byName.get("Portakal");
        assertNotNull(orange);
        assertTrue(orange.getVitaminCMgPer100() >= 45.0);
        assertTrue(orange.getFolateMcgPer100() >= 20.0);
        assertTrue(orange.getPotassiumMgPer100() >= 150.0);
        assertEquals(0.0, orange.getVitaminB12McgPer100(), 0.001);

        FoodSeedDto salmon = byName.get("Somon Fileto (Izgara / Fırın)");
        assertNotNull(salmon);
        assertTrue(salmon.getVitaminDMcgPer100() >= 8.0);
        assertTrue(salmon.getVitaminB12McgPer100() >= 2.5);
        assertTrue(salmon.getVitaminEMgPer100() >= 1.0);

        FoodSeedDto water = byName.get("İçme Suyu");
        assertNotNull(water);
        assertEquals(0.0, water.getVitaminAMcgPer100(), 0.001);
        assertEquals(0.0, water.getVitaminCMgPer100(), 0.001);
        assertEquals(0.0, water.getVitaminDMcgPer100(), 0.001);
        assertEquals(0.0, water.getVitaminB12McgPer100(), 0.001);
        assertEquals(0.0, water.getFolateMcgPer100(), 0.001);
    }

    private void checkMicroBound(List<String> errors, String foodName, String field, Double value, double maxBound) {
        if (value == null || value.isNaN() || value.isInfinite() || value < 0.0 || value > maxBound) {
            errors.add(foodName + " -> " + field + "=" + value + " (sınır: 0.." + maxBound + ")");
        }
    }
}

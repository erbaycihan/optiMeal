package com.optimeal.controller;

import com.optimeal.dto.FoodAlternativeDto;
import com.optimeal.dto.FoodInspectResponse;
import com.optimeal.dto.RecommendedFoodDto;
import com.optimeal.entity.Food;
import com.optimeal.entity.User;
import com.optimeal.enums.MealType;
import com.optimeal.service.AuthService;
import com.optimeal.service.FoodService;
import com.optimeal.service.RecommendationService;
import com.optimeal.service.SmartSwapService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

// Besin kütüphanesinde arama, makro açığına göre öneri, Smart Swap alternatifleri, salt-okunur besin inceleme ve favori besin uç noktalarını sunan REST denetleyicisidir.
@Tag(name = "5. Besin Katalog ve Arama (food-controller)", description = "Yayındaki besinleri listeleme, arama, makro açığına göre öneriler, Smart Swap alternatifleri, inceleme ve favori işlemlerini yönetir")
@RestController
@RequestMapping("/api/foods")
public class FoodController {

    private final FoodService foodService;
    private final AuthService authService;
    private final RecommendationService recommendationService;
    private final SmartSwapService smartSwapService;

    public FoodController(FoodService foodService,
                          AuthService authService,
                          RecommendationService recommendationService,
                          SmartSwapService smartSwapService) {
        this.foodService = foodService;
        this.authService = authService;
        this.recommendationService = recommendationService;
        this.smartSwapService = smartSwapService;
    }

    // İstemciden gelen arama terimine (q) göre yayındaki besinler arasında isim veya kategori araması yapar.
    @Operation(summary = "[GET - Veri Arama] İsme veya kategoriye göre yayındaki besinlerde arama yapar")
    @GetMapping("/search")
    public ResponseEntity<List<Food>> searchFoods(@RequestParam(name = "q", required = false, defaultValue = "") String query) {
        return ResponseEntity.ok(foodService.searchFoods(query));
    }

    // Kategori kilidi olmadan kullanıcının gün içindeki kalan kalori ve makro açıklarına göre akıllı öneri listesi döndürür (eski mealType parametresi geriye dönük uyumluluk için kabul edilir).
    @Operation(summary = "[GET - Makro Önerileri] Kullanıcının o günkü kalan kalori/makro açığına göre Kosinüs Benzerliği ile sıralanmış besinleri getirir")
    @GetMapping("/recommended")
    public ResponseEntity<List<RecommendedFoodDto>> getRecommendedFoods(
            @RequestParam(name = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(name = "limit", required = false, defaultValue = "15") int limit,
            @RequestParam(name = "mealType", required = false) MealType mealType) {
        User optionalUser = authService.getCurrentAuthenticatedUserOptional().orElse(null);
        return ResponseEntity.ok(recommendationService.getRecommendedFoodList(optionalUser, date, limit));
    }

    // Oturum açmış kullanıcının favorilerine eklediği besinlerin listesini döndürür.
    @Operation(summary = "[GET - Veri Çekme] Kullanıcının favori besinlerini listeler")
    @GetMapping("/favorites")
    public ResponseEntity<List<Food>> getFavorites() {
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(foodService.getFavoriteFoods(user));
    }

    // Belirtilen kimlik numarasına (id) sahip besini oturum açmış kullanıcının favoriler listesine ekler.
    @Operation(summary = "[POST - Veri Ekleme] Seçilen besini kullanıcının favorilerine ekler")
    @PostMapping("/{id}/favorite")
    public ResponseEntity<Map<String, Object>> addFavorite(@PathVariable Long id) {
        User user = authService.getCurrentAuthenticatedUser();
        foodService.addFavorite(user, id);
        return ResponseEntity.ok(Map.of("success", true, "foodId", id));
    }

    // Belirtilen kimlik numarasına (id) sahip besini oturum açmış kullanıcının favoriler listesinden kaldırır.
    @Operation(summary = "[DELETE - Veri Silme] Seçilen besini kullanıcının favorilerinden çıkarır")
    @DeleteMapping("/{id}/favorite")
    public ResponseEntity<Map<String, Object>> removeFavorite(@PathVariable Long id) {
        User user = authService.getCurrentAuthenticatedUser();
        foodService.removeFavorite(user, id);
        return ResponseEntity.ok(Map.of("success", true, "foodId", id));
    }

    // Seçilen besinin yerine daha düşük kalorili, daha yüksek protein/lifli veya daha kaliteli Smart Swap alternatiflerini döndürür.
    @Operation(summary = "[GET - Smart Swap] Seçilen besin yerine hedefe daha uygun ve ölçülebilir biçimde avantajlı alternatifleri önerir")
    @GetMapping("/{id}/alternatives")
    public ResponseEntity<List<FoodAlternativeDto>> getFoodAlternatives(
            @PathVariable Long id,
            @RequestParam(name = "limit", required = false, defaultValue = "4") int limit) {
        User optionalUser = authService.getCurrentAuthenticatedUserOptional().orElse(null);
        return ResponseEntity.ok(smartSwapService.getAlternatives(id, optionalUser, limit));
    }

    // Öğün eklemeden bir besini girilen gramaj için ölçekli değerleri, kullanıcıya özel alerjen/kronik uyarıları, günlük hedef yüzdeleri ve en iyi 3 alternatifiyle inceler.
    @Operation(summary = "[GET - Besin İnceleme] Besini seçilen gramaja göre ölçekler; oturum varsa alerjen/kronik uyarılar, günlük hedef etkisi ve en iyi 3 alternatifi döndürür")
    @GetMapping("/{id}/inspect")
    public ResponseEntity<FoodInspectResponse> inspectFood(
            @PathVariable Long id,
            @RequestParam(name = "grams", required = false, defaultValue = "100") Double grams,
            @RequestParam(name = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        User optionalUser = authService.getCurrentAuthenticatedUserOptional().orElse(null);
        return ResponseEntity.ok(smartSwapService.inspectFood(id, grams, date, optionalUser));
    }

    // Veritabanında yayında (PUBLISHED) olan tüm besinlerin tam listesini döndürür.
    @Operation(summary = "[GET - Veri Çekme] Veritabanındaki yayında olan tüm besinleri listeler")
    @GetMapping
    public ResponseEntity<List<Food>> getAllFoods() {
        return ResponseEntity.ok(foodService.getAllFoods());
    }

    // Belirtilen kimlik numarasına (id) sahip tekil yayındaki besinin tüm detaylarını döndürür.
    @Operation(summary = "[GET - Veri Çekme] ID numarası verilen tek bir besinin tüm detaylarını getirir")
    @GetMapping("/{id}")
    public ResponseEntity<Food> getFoodById(@PathVariable Long id) {
        return ResponseEntity.ok(foodService.getFoodById(id));
    }
}

package com.optimeal.controller;

import com.optimeal.dto.AdminFoodListResponse;
import com.optimeal.dto.BatchPublishFoodsRequest;
import com.optimeal.dto.CreateFoodRequest;
import com.optimeal.dto.PublishFoodRequest;
import com.optimeal.entity.Food;
import com.optimeal.service.FoodService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

// Yalnızca ADMIN rolüne sahip kullanıcıların erişebildiği, PUBLISHED/CATALOG besin havuzu yönetimi, toplu yayınlama ve besin CRUD uç noktalarını barındıran denetleyicidir.
@Tag(name = "2. Admin Besin Yönetimi (admin-food-controller)", description = "Yöneticinin veritabanına yeni besin ekleme, katalog havuzunu yönetme, yayına alma/kaldırma, güncelleme ve silme işlemlerini yönetir")
@RestController
@RequestMapping("/api/admin/foods")
@PreAuthorize("hasRole('ADMIN')")
public class AdminFoodController {

    // Besin veritabanı işlemlerini yürüten servis bağımlılığıdır.
    private final FoodService foodService;

    // Yönetici besin denetleyicisine FoodService bağımlılığını enjekte eden yapıcı metottur.
    public AdminFoodController(FoodService foodService) {
        this.foodService = foodService;
    }

    // Yönetici için tüm besinleri (ALL, PUBLISHED veya CATALOG), kategori ve arama kelimesine göre sayfalı olarak listeler.
    @Operation(summary = "[GET - Yönetici Listeleme] Durum (PUBLISHED/CATALOG/ALL), kategori ve arama sorgusuyla tüm besinleri sayfalı listeler")
    @GetMapping
    public ResponseEntity<AdminFoodListResponse> getAdminFoods(
            @RequestParam(name = "status", required = false, defaultValue = "ALL") String status,
            @RequestParam(name = "category", required = false) String category,
            @RequestParam(name = "query", required = false) String query,
            @RequestParam(name = "q", required = false) String q,
            @RequestParam(name = "page", required = false, defaultValue = "0") int page,
            @RequestParam(name = "size", required = false, defaultValue = "50") int size) {
        String effectiveQuery = (query != null && !query.isBlank()) ? query : q;
        return ResponseEntity.ok(foodService.getAdminFoods(status, category, effectiveQuery, page, size));
    }

    // Yönetici için yalnızca henüz yayına alınmamış (CATALOG) hazır besin havuzunda arama ve listeleme yapar.
    @Operation(summary = "[GET - Katalog Havuzu] Henüz yayına alınmamış (CATALOG) hazır besin havuzunu aratır ve sayfalı listeler")
    @GetMapping("/catalog")
    public ResponseEntity<AdminFoodListResponse> getCatalogFoods(
            @RequestParam(name = "category", required = false) String category,
            @RequestParam(name = "query", required = false) String query,
            @RequestParam(name = "q", required = false) String q,
            @RequestParam(name = "page", required = false, defaultValue = "0") int page,
            @RequestParam(name = "size", required = false, defaultValue = "50") int size) {
        String effectiveQuery = (query != null && !query.isBlank()) ? query : q;
        return ResponseEntity.ok(foodService.getAdminCatalogFoods(category, effectiveQuery, page, size));
    }

    // Yönetici için durum gözetmeksizin (PUBLISHED veya CATALOG) tek bir besinin detayını döndürür.
    @Operation(summary = "[GET - Detay] ID numarası verilen besini (PUBLISHED veya CATALOG) yönetici görünümünde getirir")
    @GetMapping("/{id}")
    public ResponseEntity<Food> getAdminFoodById(@PathVariable Long id) {
        return ResponseEntity.ok(foodService.getFoodByIdForAdmin(id));
    }

    // İstemciden gelen yeni besin bilgilerini alır, varsayılan olarak PUBLISHED durumunda kaydeder ve oluşturulan besin nesnesini döndürür.
    @Operation(summary = "[POST - Veri Ekleme] Veritabanına yeni bir besin çeşidi ekler (varsayılan PUBLISHED)")
    @PostMapping
    public ResponseEntity<Food> createFood(@Valid @RequestBody CreateFoodRequest request) {
        return ResponseEntity.ok(foodService.createFood(request));
    }

    // Belirtilen kimlik numarasına (id) sahip besinin makro, mikro ve porsiyon bilgilerini güncelleyip yeni halini döndürür.
    @Operation(summary = "[PUT - Veri Güncelleme] Veritabanındaki mevcut bir besinin kalori ve makro bilgilerini günceller")
    @PutMapping("/{id}")
    public ResponseEntity<Food> updateFood(@PathVariable Long id, @Valid @RequestBody CreateFoodRequest request) {
        return ResponseEntity.ok(foodService.updateFood(id, request));
    }

    // Katalog havuzundaki bir besini (isteğe bağlı makro/porsiyon güncellemesiyle) PUBLISHED durumuna geçirerek kullanıcılara açar.
    @Operation(summary = "[PATCH - Yayına Alma] Katalogdaki bir besini (opsiyonel güncellemeyle) PUBLISHED yaparak kullanıcılara açar")
    @PatchMapping("/{id}/publish")
    public ResponseEntity<Food> publishFood(
            @PathVariable Long id,
            @RequestBody(required = false) PublishFoodRequest request) {
        return ResponseEntity.ok(foodService.publishFood(id, request));
    }

    // Yayındaki bir besini silmeden tekrar CATALOG havuzuna çekerek geçmiş öğün kayıtlarının bozulmasını engeller.
    @Operation(summary = "[PATCH - Yayından Kaldırma] Yayındaki besini silmeden tekrar CATALOG havuzuna çeker (geçmiş kayıtlar bozulmaz)")
    @PatchMapping("/{id}/unpublish")
    public ResponseEntity<Food> unpublishFood(@PathVariable Long id) {
        return ResponseEntity.ok(foodService.unpublishFood(id));
    }

    // Birden fazla katalog besinini tek seferde PUBLISHED durumuna geçirir.
    @Operation(summary = "[POST - Toplu Yayına Alma] Verilen besin ID listesini tek seferde PUBLISHED durumuna geçirir")
    @PostMapping("/publish-batch")
    public ResponseEntity<Map<String, Object>> publishFoodsBatch(@Valid @RequestBody BatchPublishFoodsRequest request) {
        return ResponseEntity.ok(foodService.publishFoodsBatch(request.getFoodIds()));
    }

    // Belirtilen kimlik numarasına (id) sahip besini veritabanından siler ve başarı mesajı döndürür.
    @Operation(summary = "[DELETE - Veri Silme] ID numarası girilen besini veritabanından tamamen siler")
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteFood(@PathVariable Long id) {
        foodService.deleteFood(id);
        return ResponseEntity.ok(Map.of("success", true, "message", "Besin maddesi başarıyla silindi"));
    }
}

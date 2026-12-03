package com.optimeal.controller;

import com.optimeal.dto.*;
import com.optimeal.entity.User;
import com.optimeal.service.AuthService;
import com.optimeal.service.MealService;
import com.optimeal.service.SmartComboService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

// Günlük öğün özetini sorgulama, öğüne tekli/toplu besin ekleme, önceki günü kopyalama ve öğünden besin silme HTTP uç noktalarını sunan REST denetleyicisidir.
@Tag(name = "4. Öğün ve Kalori Takibi (meal-controller)", description = "Sabah, öğle, akşam ve özel öğünlere yemek ekleme, kopyalama, silme ve günlük kalori özetini yönetir")
@RestController
@RequestMapping("/api/meals")
public class MealController {

    // Öğün ve besin hesaplama işlemlerini yürüten servis bağımlılığıdır.
    private final MealService mealService;
    // Aktif oturum kullanıcısını getiren kimlik doğrulama servis bağımlılığıdır.
    private final AuthService authService;
    // Kalan makro açığına göre 2-3 besinlik hazır öğün kombinasyonları üreten servis bağımlılığıdır.
    private final SmartComboService smartComboService;

    // Öğün denetleyicisine gerekli servis bağımlılıklarını enjekte eden yapıcı metottur.
    public MealController(MealService mealService, AuthService authService, SmartComboService smartComboService) {
        this.mealService = mealService;
        this.authService = authService;
        this.smartComboService = smartComboService;
    }

    // Belirtilen tarihteki (veya bugünkü) tüm öğünleri, alınan toplam kalori/makroları, hedefleri ve su durumunu döndürür.
    @Operation(summary = "[GET - Veri Çekme] Seçilen günde yenilen tüm öğünleri ve toplam kalori/makro özetini getirir")
    @GetMapping("/daily")
    public ResponseEntity<DailyMealResponse> getDailyMeals(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        if (date == null) {
            date = LocalDate.now();
        }
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(mealService.getDailyMealSummary(user, date));
    }

    // Seçilen öğüne tek bir besin kaydı ekler ve hesaplanan besin değerleriyle birlikte döndürür.
    @Operation(summary = "[POST - Veri Ekleme] Kullanıcının öğününe tek bir besin ekler (mealCategoryId veya geriye dönük uyumlu mealType destekler)")
    @PostMapping("/items")
    public ResponseEntity<MealItemDto> addItem(@Valid @RequestBody AddMealItemRequest request) {
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(mealService.addItemToMeal(user, request));
    }

    // Seçilen öğüne ait çoklu besin kayıtlarını veritabanına tek seferde toplu olarak kaydeder ve eklenen listeyi döndürür.
    @Operation(summary = "[POST - Toplu Veri Ekleme] Kullanıcının öğününe aynı anda birden fazla besin ekler")
    @PostMapping("/items/batch")
    public ResponseEntity<List<MealItemDto>> addItemsBatch(@RequestBody BatchAddMealItemsRequest request) {
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(mealService.addItemsBatch(user, request));
    }

    // Önceki günün (veya belirtilen kaynak tarihin) öğünlerini seçilen güne kopyalar; pasif kategorileri atlar ve mükerrer kayıtları önler.
    @Operation(summary = "[POST - Dünü Kopyala] Dünkü tüm öğünleri veya seçilen tek bir öğün kategorisini bugüne/hedef tarihe güvenle kopyalar")
    @PostMapping("/copy-yesterday")
    public ResponseEntity<CopyMealResponse> copyYesterday(
            @RequestBody(required = false) CopyMealRequest request,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long mealCategoryId,
            @RequestParam(required = false) String mealType) {
        CopyMealRequest effective = request != null ? request : new CopyMealRequest();
        if (effective.getTargetDate() == null && date != null) {
            effective.setTargetDate(date);
        }
        if (effective.getMealCategoryId() == null && mealCategoryId != null) {
            effective.setMealCategoryId(mealCategoryId);
        }
        if ((effective.getMealType() == null || effective.getMealType().isBlank()) && mealType != null && !mealType.isBlank()) {
            effective.setMealType(mealType);
        }
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(mealService.copyYesterdayMeals(user, effective));
    }

    // Kalan kalori ve makro açığını kapatacak 2-3 besinlik mutfak tutarlılığına sahip optimize öğün kombinasyonları üretir.
    @Operation(summary = "[GET - Akıllı Öğün Tamamlayıcı] Kalan kalori ve makro açığına göre 2-3 besinlik optimize öğün kombinasyonları (Smart Combo) üretir")
    @GetMapping("/smart-combo")
    public ResponseEntity<SmartComboResponse> getSmartCombo(
            @RequestParam(name = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(name = "comboCount", required = false, defaultValue = "3") int comboCount,
            @RequestParam(name = "targetKcalOverride", required = false) Double targetKcalOverride) {
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(smartComboService.generateSmartCombos(user, date, comboCount, targetKcalOverride));
    }

    // Öğüne eklenmiş mevcut bir besin kaleminin porsiyon/gramaj değerini ve/veya öğün kategorisini günceller; tüm makro ve 12 mikro besinleri yeniden hesaplar.
    @Operation(summary = "[PUT - Öğün Besini Güncelleme] Öğüne eklenmiş bir besinin gramajını, porsiyonunu veya bulunduğu öğün kategorisini günceller")
    @PutMapping("/items/{itemId}")
    public ResponseEntity<MealItemDto> updateItem(
            @PathVariable Long itemId,
            @RequestBody UpdateMealItemRequest request) {
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(mealService.updateMealItem(user, itemId, request));
    }

    // Belirtilen kimlik numarasına (id) sahip besin kalemini kullanıcının öğününden siler.
    @Operation(summary = "[DELETE - Veri Silme] Öğüne eklenmiş bir besini kayıtlardan siler")
    @DeleteMapping("/items/{id}")
    public ResponseEntity<Map<String, Object>> deleteItem(@PathVariable Long id) {
        User user = authService.getCurrentAuthenticatedUser();
        mealService.deleteItemFromMeal(user, id);
        return ResponseEntity.ok(Map.of("success", true, "message", "Öğün maddesi başarıyla silindi"));
    }
}

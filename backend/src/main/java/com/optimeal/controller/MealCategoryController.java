package com.optimeal.controller;

import com.optimeal.dto.MealCategoryDto;
import com.optimeal.dto.MealCategoryRequest;
import com.optimeal.dto.ReorderMealCategoriesRequest;
import com.optimeal.entity.User;
import com.optimeal.service.AuthService;
import com.optimeal.service.MealCategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

// Kullanıcının kendine özel dinamik öğün kategorilerini listeleme, ekleme, güncelleme, sıralama ve yumuşak silme (soft delete) uç noktalarını sunan REST denetleyicisidir.
@Tag(name = "7. Dinamik Öğün Kategorileri (meal-category-controller)", description = "Kullanıcının kendine özel öğün kategorilerini listeleme, ekleme, düzenleme, sıralama ve silme işlemlerini yönetir")
@RestController
@RequestMapping("/api/meal-categories")
public class MealCategoryController {

    // Öğün kategorisi iş mantığını yürüten servis bağımlılığıdır.
    private final MealCategoryService mealCategoryService;
    // Aktif oturum kullanıcısını getiren kimlik doğrulama servis bağımlılığıdır.
    private final AuthService authService;

    // Öğün kategorisi denetleyicisine gerekli servis bağımlılıklarını enjekte eden yapıcı metottur.
    public MealCategoryController(MealCategoryService mealCategoryService, AuthService authService) {
        this.mealCategoryService = mealCategoryService;
        this.authService = authService;
    }

    // Oturum açmış kullanıcının aktif öğün kategorilerini displayOrder sırasına göre listeler.
    @Operation(summary = "[GET - Veri Çekme] Kullanıcının aktif öğün kategorilerini görüntüleme sırasına göre getirir")
    @GetMapping
    public ResponseEntity<List<MealCategoryDto>> getActiveCategories() {
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(mealCategoryService.getActiveCategories(user));
    }

    // Kullanıcı için yeni bir özel öğün kategorisi oluşturur; aynı isimde aktif kategori varsa 400 Bad Request döner.
    @Operation(summary = "[POST - Veri Ekleme] Kullanıcıya özel yeni bir öğün kategorisi ekler")
    @PostMapping
    public ResponseEntity<MealCategoryDto> createCategory(@Valid @RequestBody MealCategoryRequest request) {
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(mealCategoryService.createCategory(user, request));
    }

    // Kullanıcının aktif öğün kategorilerinin displayOrder değerlerini verilen ID listesi sırasına göre toplu günceller.
    @Operation(summary = "[PUT - Sıralama Güncelleme] Kullanıcının öğün kategorilerinin görüntüleme sırasını toplu olarak günceller")
    @PutMapping("/reorder")
    public ResponseEntity<List<MealCategoryDto>> reorderCategories(@Valid @RequestBody ReorderMealCategoriesRequest request) {
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(mealCategoryService.reorderCategories(user, request));
    }

    // Belirtilen öğün kategorisinin adını ve/veya sırasını günceller.
    @Operation(summary = "[PUT - Veri Güncelleme] Seçilen öğün kategorisinin adını ve/veya sırasını günceller")
    @PutMapping("/{id}")
    public ResponseEntity<MealCategoryDto> updateCategory(@PathVariable Long id, @Valid @RequestBody MealCategoryRequest request) {
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(mealCategoryService.updateCategory(user, id, request));
    }

    // Belirtilen öğün kategorisine Soft Delete (isActive=false) uygular; geçmiş kayıtlar korunur ve son aktif kategori silinemez.
    @Operation(summary = "[DELETE - Soft Delete] Seçilen öğün kategorisini geçmiş kayıtları bozmadan pasife alır (son aktif kategori silinemez)")
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteCategory(@PathVariable Long id) {
        User user = authService.getCurrentAuthenticatedUser();
        mealCategoryService.deleteCategory(user, id);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Öğün kategorisi başarıyla kaldırıldı; geçmiş kayıtlarınız korundu"
        ));
    }
}

package com.optimeal.controller;

import com.optimeal.dto.OnboardingRequest;
import com.optimeal.dto.ProfileResponse;
import com.optimeal.dto.WeightLogDto;
import com.optimeal.dto.WeightLogRequest;
import com.optimeal.entity.User;
import com.optimeal.service.AuthService;
import com.optimeal.service.UserProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Kullanıcının onboarding hedef sihirbazı verilerini kaydetme, profilini görüntüleme/güncelleme ve kilo geçmişini takip etme HTTP uç noktalarını sunan REST denetleyicisidir.
@Tag(name = "1. Profil Yönetimi (profile-controller)", description = "Kullanıcının boy, kilo, yaş bilgileri, kilo geçmişi ve günlük kalori/makro hedeflerini yönetir")
@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    // Metabolizma, makro ve kilo geçmişi hesaplamalarını yürüten profil servisi bağımlılığıdır.
    private final UserProfileService userProfileService;
    // Aktif oturum kullanıcısını getiren kimlik doğrulama servis bağımlılığıdır.
    private final AuthService authService;

    // Profil denetleyicisine gerekli servis bağımlılıklarını enjekte eden yapıcı metottur.
    public ProfileController(UserProfileService userProfileService, AuthService authService) {
        this.userProfileService = userProfileService;
        this.authService = authService;
    }

    // Onboarding sihirbazından gelen fiziksel ölçü, hedef ve aktivite bilgilerini kaydedip hesaplanan beslenme planını döndürür.
    @Operation(summary = "[POST - Veri Kaydetme] Yeni kayıt olan kullanıcının ilk profil bilgilerini kaydeder ve kalori hedefini hesaplar")
    @PostMapping("/onboarding")
    public ResponseEntity<ProfileResponse> submitOnboarding(@Valid @RequestBody OnboardingRequest request) {
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(userProfileService.saveOnboarding(user, request));
    }

    // Oturum açmış kullanıcının mevcut profil bilgilerini, günlük kalori/makro hedeflerini ve tahmini hedef tarihini döndürür.
    @Operation(summary = "[GET - Veri Çekme] Giriş yapan kullanıcının profil ve kalori hedefi bilgilerini getirir")
    @GetMapping
    public ResponseEntity<ProfileResponse> getProfile() {
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(userProfileService.getProfile(user));
    }

    // Kullanıcının profil ve hedef bilgilerini güncelleyerek metabolik hesaplamaları yeniden yapar ve güncel planı döndürür.
    @Operation(summary = "[PUT - Veri Güncelleme] Kullanıcının mevcut boy, kilo ve hedef bilgilerini günceller")
    @PutMapping
    public ResponseEntity<ProfileResponse> updateProfile(@Valid @RequestBody OnboardingRequest request) {
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(userProfileService.updateProfile(user, request));
    }

    // Oturum açmış kullanıcının tarih sıralı (kronolojik) kilo geçmişi kayıtlarını döndürür.
    @Operation(summary = "[GET - Kilo Geçmişi] Kullanıcının tarih sıralı kilo geçmişi kayıtlarını getirir")
    @GetMapping("/weight-history")
    public ResponseEntity<List<WeightLogDto>> getWeightHistory() {
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(userProfileService.getWeightHistory(user));
    }

    // Kullanıcının yeni bir kilo ölçümü kaydetmesini sağlar ve güncel ölçümse profildeki currentWeight değerini de günceller.
    @Operation(summary = "[POST - Kilo Kaydı] Yeni kilo ölçümü ekler/günceller ve profildeki mevcut kiloyu senkronize eder")
    @PostMapping("/weight-log")
    public ResponseEntity<WeightLogDto> recordWeightLog(@Valid @RequestBody WeightLogRequest request) {
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(userProfileService.recordWeightLog(user, request));
    }
}

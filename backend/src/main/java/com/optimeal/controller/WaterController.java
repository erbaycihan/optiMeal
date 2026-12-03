package com.optimeal.controller;

import com.optimeal.dto.WaterActionRequest;
import com.optimeal.dto.WaterStatusDto;
import com.optimeal.entity.User;
import com.optimeal.entity.UserProfile;
import com.optimeal.repository.UserProfileRepository;
import com.optimeal.service.AuthService;
import com.optimeal.service.WaterService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

// Kullanıcının günlük su tüketimini bardak bazında (+250 ml / -250 ml) yöneten ve su durumunu sorgulayan REST denetleyicisidir.
@Tag(name = "3. Su Takibi (water-controller)", description = "Kullanıcının günlük su içme miktarını ekleme, azaltma ve görüntüleme işlemlerini yönetir")
@RestController
@RequestMapping("/api/water")
public class WaterController {

    // Su tüketimi iş mantığını yürüten servis bağımlılığıdır.
    private final WaterService waterService;
    // Aktif oturum kullanıcısını getiren kimlik doğrulama servis bağımlılığıdır.
    private final AuthService authService;
    // Kullanıcının günlük su hedefini okumak için kullanılan profil repository bağımlılığıdır.
    private final UserProfileRepository userProfileRepository;

    // Su denetleyicisine gerekli servis ve repository bağımlılıklarını enjekte eden yapıcı metottur.
    public WaterController(WaterService waterService, AuthService authService, UserProfileRepository userProfileRepository) {
        this.waterService = waterService;
        this.authService = authService;
        this.userProfileRepository = userProfileRepository;
    }

    // Kullanıcının profilinde tanımlı olan günlük hedef su miktarını (ml) getirir; profil yoksa varsayılan 2500 ml döndürür.
    private int getUserTargetWater(Long userId) {
        return userProfileRepository.findByUserId(userId)
                .map(UserProfile::getDailyWaterTargetMl)
                .orElse(2500);
    }

    // İstemciden gelen tarihteki su tüketimine belirtilen miktarda (varsayılan +250 ml) su ekler ve güncel su durumunu döndürür.
    @Operation(summary = "[POST - Veri Ekleme] Günlük içilen su miktarına ekleme yapar")
    @PostMapping("/add")
    public ResponseEntity<WaterStatusDto> addGlass(@RequestBody(required = false) WaterActionRequest request) {
        WaterActionRequest effectiveReq = request != null ? request : new WaterActionRequest();
        User user = authService.getCurrentAuthenticatedUser();
        int target = getUserTargetWater(user.getId());
        return ResponseEntity.ok(waterService.addWater(user, effectiveReq.getDate(), effectiveReq.getAmountMl(), target));
    }

    // İstemciden gelen tarihteki su tüketiminden belirtilen miktarda (varsayılan -250 ml) su eksiltir ve güncel su durumunu döndürür.
    @Operation(summary = "[POST - Veri Azaltma] Günlük içilen su miktarından düşüş yapar")
    @PostMapping("/remove")
    public ResponseEntity<WaterStatusDto> removeGlass(@RequestBody(required = false) WaterActionRequest request) {
        WaterActionRequest effectiveReq = request != null ? request : new WaterActionRequest();
        User user = authService.getCurrentAuthenticatedUser();
        int target = getUserTargetWater(user.getId());
        return ResponseEntity.ok(waterService.removeWater(user, effectiveReq.getDate(), effectiveReq.getAmountMl(), target));
    }

    // Belirtilen tarihteki (veya bugünkü) toplam içilen bardak sayısını, mililitreyi ve hedef karşılama yüzdesini döndürür.
    @Operation(summary = "[GET - Veri Çekme] Seçilen tarihte toplam içilen su miktarını getirir")
    @GetMapping
    public ResponseEntity<WaterStatusDto> getWater(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        if (date == null) {
            date = LocalDate.now();
        }
        User user = authService.getCurrentAuthenticatedUser();
        int target = getUserTargetWater(user.getId());
        return ResponseEntity.ok(waterService.getWaterStatus(user, date, target));
    }
}

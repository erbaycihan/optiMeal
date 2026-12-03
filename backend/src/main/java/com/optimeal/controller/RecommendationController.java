package com.optimeal.controller;

import com.optimeal.dto.DailyRecommendationResponse;
import com.optimeal.entity.User;
import com.optimeal.service.AuthService;
import com.optimeal.service.RecommendationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

// Kullanıcının günlük kalan makro/kalori açıklarıyla birlikte açıklanabilir öneri özetini sunan REST denetleyicisidir.
@Tag(name = "9. Akıllı Öneri Motoru (recommendation-controller)", description = "Kalan kalori, protein, karbonhidrat, yağ ve lif açıklarına göre Kosinüs Benzerliği tabanlı kişiselleştirilmiş öneri özetini sunar")
@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {

    private final RecommendationService recommendationService;
    private final AuthService authService;

    public RecommendationController(RecommendationService recommendationService, AuthService authService) {
        this.recommendationService = recommendationService;
        this.authService = authService;
    }

    // Seçilen tarih için kalan makro açıklarını, baskın ihtiyacı ve en uyumlu besin önerilerini tek JSON yanıtında döndürür.
    @Operation(summary = "[GET - Günlük Öneri Özeti] Kalan kalori/makro açıklarını, baskın ihtiyacı ve sıralı öneri listesini getirir")
    @GetMapping("/daily")
    public ResponseEntity<DailyRecommendationResponse> getDailyRecommendations(
            @RequestParam(name = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(name = "limit", required = false, defaultValue = "15") int limit) {
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(recommendationService.getDailyRecommendations(user, date, limit));
    }
}

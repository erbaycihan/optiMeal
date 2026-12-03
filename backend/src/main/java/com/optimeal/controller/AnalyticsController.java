package com.optimeal.controller;

import com.optimeal.dto.CalorieBankingResponse;
import com.optimeal.dto.CalorieBankingToggleRequest;
import com.optimeal.dto.DailyNutritionScoreResponse;
import com.optimeal.dto.WeeklyAnalyticsResponse;
import com.optimeal.entity.User;
import com.optimeal.service.AnalyticsService;
import com.optimeal.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

// Deterministik Günlük Beslenme Skoru, Pazartesi-Pazar Haftalık Analiz + Kilo Eğrisi ve Haftalık Kalori Telafisi (Calorie Banking) uç noktalarını sunan REST denetleyicisidir.
@Tag(name = "8. Analitik, Beslenme Skoru ve Telafi Modu", description = "Günlük beslenme kalite skoru, Pazartesi-Pazar takvim haftası analizi, kilo eğrisi ve haftalık kalori telafisi (Calorie Banking) işlemlerini yönetir")
@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final AuthService authService;

    public AnalyticsController(AnalyticsService analyticsService, AuthService authService) {
        this.analyticsService = analyticsService;
        this.authService = authService;
    }

    @Operation(summary = "[GET - Günlük Beslenme Skoru] Kalori, makro, besin kalitesi/lif ve su tüketimine göre 0-100 arası beslenme skoru ve teşhisler üretir")
    @GetMapping("/daily-score")
    public ResponseEntity<DailyNutritionScoreResponse> getDailyScore(
            @RequestParam(name = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(analyticsService.getDailyNutritionScore(user, date));
    }

    // Referans tarihinin (weekDate / endDate / date; varsayılan bugün) içinde bulunduğu Pazartesi-Pazar takvim haftasının özet analizini ve kilo eğrisini döndürür.
    @Operation(summary = "[GET - Haftalık Analiz] Seçilen tarihin Pazartesi-Pazar takvim haftasına ait kalori/makro/su/skor verilerini, aktif gün ortalamalarını ve kilo eğrisini getirir")
    @GetMapping("/weekly")
    public ResponseEntity<WeeklyAnalyticsResponse> getWeeklyAnalytics(
            @RequestParam(name = "weekDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekDate,
            @RequestParam(name = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(name = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        User user = authService.getCurrentAuthenticatedUser();
        LocalDate refDate = weekDate != null ? weekDate : (endDate != null ? endDate : date);
        return ResponseEntity.ok(analyticsService.getWeeklyAnalytics(user, refDate));
    }

    @Operation(summary = "[GET - Kalori Telafisi (Calorie Banking)] Haftalık bütçe sapmasını, güvenlik tabanını ve telafi önerisini hesaplar")
    @GetMapping("/calorie-banking")
    public ResponseEntity<CalorieBankingResponse> getCalorieBanking(
            @RequestParam(name = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(analyticsService.getCalorieBanking(user, date));
    }

    @Operation(summary = "[PATCH - Telafi Modu Aç/Kapat] Kullanıcının haftalık kalori telafisi (calorieBankingEnabled) özelliğini günceller")
    @PatchMapping("/calorie-banking/toggle")
    public ResponseEntity<CalorieBankingResponse> toggleCalorieBanking(
            @Valid @RequestBody CalorieBankingToggleRequest request) {
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(analyticsService.toggleCalorieBanking(user, Boolean.TRUE.equals(request.getEnabled()), request.getDate()));
    }
}

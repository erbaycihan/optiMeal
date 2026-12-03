package com.optimeal.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Deterministik 0-100 Günlük Beslenme Kalite Skoru, 4 alt bileşen puanı ve kural tabanlı teşhis/aksiyon önerilerini taşıyan yanıt DTO sınıfıdır.
public class DailyNutritionScoreResponse {

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate date;
    private boolean hasData;
    private int totalScore;
    private String grade;

    // 4 temel bileşen skoru (30 + 30 + 25 + 15 = 100)
    private double calorieScore;
    private double macroScore;
    private double qualityAndFiberScore;
    private double hydrationScore;

    // Özet gerçekleşen ve hedef değerler
    private Integer effectiveTargetKcal;
    private Double consumedKcal;
    private Double consumedProtein;
    private Double targetProtein;
    private Double consumedCarbs;
    private Double targetCarbs;
    private Double consumedFat;
    private Double targetFat;
    private Double consumedFiber;
    private Double targetFiber;
    private Integer consumedWaterMl;
    private Integer targetWaterMl;

    // Kural tabanlı somut teşhisler ve aksiyon önerileri (geriye dönük uyumluluk için korunur)
    private List<String> diagnoses = new ArrayList<>();
    private List<String> actionTips = new ArrayList<>();

    // Belirgin limit aşımı uyarıları, zengin koç değerlendirmeleri ve bugüne özel güvenli besin önerileri
    private List<String> warnings = new ArrayList<>();
    private List<String> coachInsights = new ArrayList<>();
    private List<QuickFoodSuggestionDto> quickFoodSuggestions = new ArrayList<>();

    // JSON serileştirme için parametresiz varsayılan yapıcı metottur.
    public DailyNutritionScoreResponse() {
    }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public boolean isHasData() { return hasData; }
    public void setHasData(boolean hasData) { this.hasData = hasData; }

    public int getTotalScore() { return totalScore; }
    public void setTotalScore(int totalScore) { this.totalScore = totalScore; }

    public String getGrade() { return grade; }
    public void setGrade(String grade) { this.grade = grade; }

    public double getCalorieScore() { return calorieScore; }
    public void setCalorieScore(double calorieScore) { this.calorieScore = calorieScore; }

    public double getMacroScore() { return macroScore; }
    public void setMacroScore(double macroScore) { this.macroScore = macroScore; }

    public double getQualityAndFiberScore() { return qualityAndFiberScore; }
    public void setQualityAndFiberScore(double qualityAndFiberScore) { this.qualityAndFiberScore = qualityAndFiberScore; }

    public double getHydrationScore() { return hydrationScore; }
    public void setHydrationScore(double hydrationScore) { this.hydrationScore = hydrationScore; }

    public Integer getEffectiveTargetKcal() { return effectiveTargetKcal; }
    public void setEffectiveTargetKcal(Integer effectiveTargetKcal) { this.effectiveTargetKcal = effectiveTargetKcal; }

    public Double getConsumedKcal() { return consumedKcal; }
    public void setConsumedKcal(Double consumedKcal) { this.consumedKcal = consumedKcal; }

    public Double getConsumedProtein() { return consumedProtein; }
    public void setConsumedProtein(Double consumedProtein) { this.consumedProtein = consumedProtein; }

    public Double getTargetProtein() { return targetProtein; }
    public void setTargetProtein(Double targetProtein) { this.targetProtein = targetProtein; }

    public Double getConsumedCarbs() { return consumedCarbs; }
    public void setConsumedCarbs(Double consumedCarbs) { this.consumedCarbs = consumedCarbs; }

    public Double getTargetCarbs() { return targetCarbs; }
    public void setTargetCarbs(Double targetCarbs) { this.targetCarbs = targetCarbs; }

    public Double getConsumedFat() { return consumedFat; }
    public void setConsumedFat(Double consumedFat) { this.consumedFat = consumedFat; }

    public Double getTargetFat() { return targetFat; }
    public void setTargetFat(Double targetFat) { this.targetFat = targetFat; }

    public Double getConsumedFiber() { return consumedFiber; }
    public void setConsumedFiber(Double consumedFiber) { this.consumedFiber = consumedFiber; }

    public Double getTargetFiber() { return targetFiber; }
    public void setTargetFiber(Double targetFiber) { this.targetFiber = targetFiber; }

    public Integer getConsumedWaterMl() { return consumedWaterMl; }
    public void setConsumedWaterMl(Integer consumedWaterMl) { this.consumedWaterMl = consumedWaterMl; }

    public Integer getTargetWaterMl() { return targetWaterMl; }
    public void setTargetWaterMl(Integer targetWaterMl) { this.targetWaterMl = targetWaterMl; }

    public List<String> getDiagnoses() { return diagnoses; }
    public void setDiagnoses(List<String> diagnoses) { this.diagnoses = diagnoses != null ? diagnoses : new ArrayList<>(); }

    public List<String> getActionTips() { return actionTips; }
    public void setActionTips(List<String> actionTips) { this.actionTips = actionTips != null ? actionTips : new ArrayList<>(); }

    public List<String> getWarnings() { return warnings; }
    public void setWarnings(List<String> warnings) { this.warnings = warnings != null ? warnings : new ArrayList<>(); }

    public List<String> getCoachInsights() { return coachInsights; }
    public void setCoachInsights(List<String> coachInsights) { this.coachInsights = coachInsights != null ? coachInsights : new ArrayList<>(); }

    public List<QuickFoodSuggestionDto> getQuickFoodSuggestions() { return quickFoodSuggestions; }
    public void setQuickFoodSuggestions(List<QuickFoodSuggestionDto> quickFoodSuggestions) {
        this.quickFoodSuggestions = quickFoodSuggestions != null ? quickFoodSuggestions : new ArrayList<>();
    }
}

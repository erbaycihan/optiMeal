package com.optimeal.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Kullanıcının seçilen gündeki kalan kalori/makro açıklarını, baskın ihtiyacını ve akıllı sıralı besin önerilerini tek yanıtta döndüren DTO sınıfıdır.
public class DailyRecommendationResponse {

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate date;
    private Integer effectiveTargetKcal;
    private Double remainingKcal;
    private Double remainingProtein;
    private Double remainingCarbs;
    private Double remainingFat;
    private Double remainingFiber;
    private String dominantNeed;
    private String statusMessage;
    private List<RecommendedFoodDto> items = new ArrayList<>();

    // JSON serileştirme için parametresiz varsayılan yapıcı metottur.
    public DailyRecommendationResponse() {
    }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public Integer getEffectiveTargetKcal() { return effectiveTargetKcal; }
    public void setEffectiveTargetKcal(Integer effectiveTargetKcal) { this.effectiveTargetKcal = effectiveTargetKcal; }

    public Double getRemainingKcal() { return remainingKcal; }
    public void setRemainingKcal(Double remainingKcal) { this.remainingKcal = remainingKcal; }

    public Double getRemainingProtein() { return remainingProtein; }
    public void setRemainingProtein(Double remainingProtein) { this.remainingProtein = remainingProtein; }

    public Double getRemainingCarbs() { return remainingCarbs; }
    public void setRemainingCarbs(Double remainingCarbs) { this.remainingCarbs = remainingCarbs; }

    public Double getRemainingFat() { return remainingFat; }
    public void setRemainingFat(Double remainingFat) { this.remainingFat = remainingFat; }

    public Double getRemainingFiber() { return remainingFiber; }
    public void setRemainingFiber(Double remainingFiber) { this.remainingFiber = remainingFiber; }

    public String getDominantNeed() { return dominantNeed; }
    public void setDominantNeed(String dominantNeed) { this.dominantNeed = dominantNeed; }

    public String getStatusMessage() { return statusMessage; }
    public void setStatusMessage(String statusMessage) { this.statusMessage = statusMessage; }

    public List<RecommendedFoodDto> getItems() { return items; }
    public void setItems(List<RecommendedFoodDto> items) { this.items = items != null ? items : new ArrayList<>(); }
}

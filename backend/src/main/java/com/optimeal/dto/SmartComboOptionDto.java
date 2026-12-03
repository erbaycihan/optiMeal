package com.optimeal.dto;

import java.util.ArrayList;
import java.util.List;

// Kalan kalori ve makro açığına göre optimize edilmiş 2-3 besinlik tek bir hazır öğün kombinasyonunu temsil eden DTO sınıfıdır.
public class SmartComboOptionDto {

    private String title;
    private String archetype;
    private Integer matchPercentage;
    private String explanation;
    private Double totalKcal;
    private Double totalProtein;
    private Double totalCarbs;
    private Double totalFat;
    private Double totalFiber;
    private List<SmartComboItemDto> items = new ArrayList<>();

    // JSON serileştirme için parametresiz varsayılan yapıcı metottur.
    public SmartComboOptionDto() {
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getArchetype() { return archetype; }
    public void setArchetype(String archetype) { this.archetype = archetype; }

    public Integer getMatchPercentage() { return matchPercentage; }
    public void setMatchPercentage(Integer matchPercentage) { this.matchPercentage = matchPercentage; }

    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }

    public Double getTotalKcal() { return totalKcal; }
    public void setTotalKcal(Double totalKcal) { this.totalKcal = totalKcal; }

    public Double getTotalProtein() { return totalProtein; }
    public void setTotalProtein(Double totalProtein) { this.totalProtein = totalProtein; }

    public Double getTotalCarbs() { return totalCarbs; }
    public void setTotalCarbs(Double totalCarbs) { this.totalCarbs = totalCarbs; }

    public Double getTotalFat() { return totalFat; }
    public void setTotalFat(Double totalFat) { this.totalFat = totalFat; }

    public Double getTotalFiber() { return totalFiber; }
    public void setTotalFiber(Double totalFiber) { this.totalFiber = totalFiber; }

    public List<SmartComboItemDto> getItems() { return items; }
    public void setItems(List<SmartComboItemDto> items) { this.items = items != null ? items : new ArrayList<>(); }
}

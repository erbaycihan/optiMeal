package com.optimeal.dto;

import com.optimeal.entity.Food;
import com.optimeal.entity.PortionOption;
import com.optimeal.enums.QualityRating;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// "Bunun Yerine Ne Yesem?" (Smart Swap) servisi tarafından döndürülen daha avantajlı alternatif besin ve 100g makro farklarını taşıyan DTO sınıfıdır.
public class FoodAlternativeDto {

    private Long id;
    private String name;
    private String category;
    private Double kcal;
    private Double protein;
    private Double carbs;
    private Double fat;
    private Double fiber;
    private QualityRating qualityRating;
    private Set<String> allergens = new HashSet<>();
    private List<PortionOption> portionOptions = new ArrayList<>();

    private Integer swapScore;
    private String swapReason;
    private Double kcalDiffPer100;
    private Double proteinDiffPer100;
    private Double carbsDiffPer100;
    private Double fatDiffPer100;
    private Double fiberDiffPer100;

    // JSON serileştirme için parametresiz varsayılan yapıcı metottur.
    public FoodAlternativeDto() {
    }

    // Bir Food nesnesinden temel bilgileri doldurarak FoodAlternativeDto üreten fabrika metottur.
    public static FoodAlternativeDto fromFood(Food food) {
        FoodAlternativeDto dto = new FoodAlternativeDto();
        dto.setId(food.getId());
        dto.setName(food.getName());
        dto.setCategory(food.getCategory());
        dto.setKcal(food.getKcal());
        dto.setProtein(food.getProtein());
        dto.setCarbs(food.getCarbs());
        dto.setFat(food.getFat());
        dto.setFiber(food.getFiber());
        dto.setQualityRating(food.getQualityRating());
        dto.setAllergens(food.getAllergens() != null ? new HashSet<>(food.getAllergens()) : new HashSet<>());
        dto.setPortionOptions(food.getPortionOptions() != null ? new ArrayList<>(food.getPortionOptions()) : new ArrayList<>());
        return dto;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public Double getKcal() { return kcal; }
    public void setKcal(Double kcal) { this.kcal = kcal; }

    public Double getProtein() { return protein; }
    public void setProtein(Double protein) { this.protein = protein; }

    public Double getCarbs() { return carbs; }
    public void setCarbs(Double carbs) { this.carbs = carbs; }

    public Double getFat() { return fat; }
    public void setFat(Double fat) { this.fat = fat; }

    public Double getFiber() { return fiber; }
    public void setFiber(Double fiber) { this.fiber = fiber; }

    public QualityRating getQualityRating() { return qualityRating; }
    public void setQualityRating(QualityRating qualityRating) { this.qualityRating = qualityRating; }

    public Set<String> getAllergens() { return allergens; }
    public void setAllergens(Set<String> allergens) { this.allergens = allergens != null ? allergens : new HashSet<>(); }

    public List<PortionOption> getPortionOptions() { return portionOptions; }
    public void setPortionOptions(List<PortionOption> portionOptions) { this.portionOptions = portionOptions != null ? portionOptions : new ArrayList<>(); }

    public Integer getSwapScore() { return swapScore; }
    public void setSwapScore(Integer swapScore) { this.swapScore = swapScore; }

    public String getSwapReason() { return swapReason; }
    public void setSwapReason(String swapReason) { this.swapReason = swapReason; }

    public Double getKcalDiffPer100() { return kcalDiffPer100; }
    public void setKcalDiffPer100(Double kcalDiffPer100) { this.kcalDiffPer100 = kcalDiffPer100; }

    public Double getProteinDiffPer100() { return proteinDiffPer100; }
    public void setProteinDiffPer100(Double proteinDiffPer100) { this.proteinDiffPer100 = proteinDiffPer100; }

    public Double getCarbsDiffPer100() { return carbsDiffPer100; }
    public void setCarbsDiffPer100(Double carbsDiffPer100) { this.carbsDiffPer100 = carbsDiffPer100; }

    public Double getFatDiffPer100() { return fatDiffPer100; }
    public void setFatDiffPer100(Double fatDiffPer100) { this.fatDiffPer100 = fatDiffPer100; }

    public Double getFiberDiffPer100() { return fiberDiffPer100; }
    public void setFiberDiffPer100(Double fiberDiffPer100) { this.fiberDiffPer100 = fiberDiffPer100; }
}

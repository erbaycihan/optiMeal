package com.optimeal.dto;

import com.optimeal.entity.Food;
import com.optimeal.entity.PortionOption;
import com.optimeal.enums.BaseUnit;
import com.optimeal.enums.FoodStatus;
import com.optimeal.enums.MealType;
import com.optimeal.enums.QualityRating;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Mevcut Food alanlarını geriye dönük uyumlu biçimde koruyarak makro açığı öneri skoru, önerilen gramaj ve 12 mikro besin bilgilerini taşıyan DTO sınıfıdır.
public class RecommendedFoodDto {

    private Long id;
    private String name;
    private Boolean isComposite;
    private BaseUnit baseUnit;
    private String servingSizeUnit;
    private Double kcal;
    private Double protein;
    private Double carbs;
    private Double fat;
    private Double fiber;
    private Double vitaminA;
    private Double vitaminC;
    private Double vitaminD;
    private Double vitaminE;
    private Double vitaminB12;
    private Double folate;
    private Double calcium;
    private Double iron;
    private Double magnesium;
    private Double potassium;
    private Double zinc;
    private Double sodium;
    private String category;
    private String imageUrl;
    private QualityRating qualityRating;
    private FoodStatus status;
    private Set<String> allergens = new HashSet<>();
    private Set<MealType> recommendedMeals = new HashSet<>();
    private List<PortionOption> portionOptions = new ArrayList<>();

    private Integer matchScore;
    private Double suggestedGrams;
    private String suggestedPortionLabel;
    private Double suggestedKcal;
    private Double suggestedProtein;
    private Double suggestedCarbs;
    private Double suggestedFat;
    private Double suggestedFiber;
    private String recommendationReason;
    private List<String> healthWarnings = new ArrayList<>();

    public RecommendedFoodDto() {
    }

    // Bir Food varlığından temel besin ve 12 mikro besin bilgilerini kopyalayarak RecommendedFoodDto oluşturan yardımcı fabrika metottur.
    public static RecommendedFoodDto fromFood(Food food) {
        RecommendedFoodDto dto = new RecommendedFoodDto();
        dto.setId(food.getId());
        dto.setName(food.getName());
        dto.setIsComposite(food.getIsComposite());
        dto.setBaseUnit(food.getBaseUnit());
        dto.setServingSizeUnit(food.getServingSizeUnit());
        dto.setKcal(food.getKcal());
        dto.setProtein(food.getProtein());
        dto.setCarbs(food.getCarbs());
        dto.setFat(food.getFat());
        dto.setFiber(food.getFiber());
        dto.setVitaminA(food.getVitaminA());
        dto.setVitaminC(food.getVitaminC());
        dto.setVitaminD(food.getVitaminD());
        dto.setVitaminE(food.getVitaminE());
        dto.setVitaminB12(food.getVitaminB12());
        dto.setFolate(food.getFolate());
        dto.setCalcium(food.getCalcium());
        dto.setIron(food.getIron());
        dto.setMagnesium(food.getMagnesium());
        dto.setPotassium(food.getPotassium());
        dto.setZinc(food.getZinc());
        dto.setSodium(food.getSodium());
        dto.setCategory(food.getCategory());
        dto.setImageUrl(food.getImageUrl());
        dto.setQualityRating(food.getQualityRating());
        dto.setStatus(food.getStatus());
        dto.setAllergens(food.getAllergens() != null ? new HashSet<>(food.getAllergens()) : new HashSet<>());
        dto.setRecommendedMeals(food.getRecommendedMeals() != null ? new HashSet<>(food.getRecommendedMeals()) : new HashSet<>());
        dto.setPortionOptions(food.getPortionOptions() != null ? new ArrayList<>(food.getPortionOptions()) : new ArrayList<>());
        return dto;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Boolean getIsComposite() { return isComposite; }
    public void setIsComposite(Boolean isComposite) { this.isComposite = isComposite; }

    public BaseUnit getBaseUnit() { return baseUnit; }
    public void setBaseUnit(BaseUnit baseUnit) { this.baseUnit = baseUnit; }

    public String getServingSizeUnit() { return servingSizeUnit; }
    public void setServingSizeUnit(String servingSizeUnit) { this.servingSizeUnit = servingSizeUnit; }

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

    public Double getVitaminA() { return vitaminA != null ? vitaminA : 0.0; }
    public void setVitaminA(Double vitaminA) { this.vitaminA = vitaminA; }

    public Double getVitaminC() { return vitaminC != null ? vitaminC : 0.0; }
    public void setVitaminC(Double vitaminC) { this.vitaminC = vitaminC; }

    public Double getVitaminD() { return vitaminD != null ? vitaminD : 0.0; }
    public void setVitaminD(Double vitaminD) { this.vitaminD = vitaminD; }

    public Double getVitaminE() { return vitaminE != null ? vitaminE : 0.0; }
    public void setVitaminE(Double vitaminE) { this.vitaminE = vitaminE; }

    public Double getVitaminB12() { return vitaminB12 != null ? vitaminB12 : 0.0; }
    public void setVitaminB12(Double vitaminB12) { this.vitaminB12 = vitaminB12; }

    public Double getFolate() { return folate != null ? folate : 0.0; }
    public void setFolate(Double folate) { this.folate = folate; }

    public Double getCalcium() { return calcium != null ? calcium : 0.0; }
    public void setCalcium(Double calcium) { this.calcium = calcium; }

    public Double getIron() { return iron != null ? iron : 0.0; }
    public void setIron(Double iron) { this.iron = iron; }

    public Double getMagnesium() { return magnesium != null ? magnesium : 0.0; }
    public void setMagnesium(Double magnesium) { this.magnesium = magnesium; }

    public Double getPotassium() { return potassium != null ? potassium : 0.0; }
    public void setPotassium(Double potassium) { this.potassium = potassium; }

    public Double getZinc() { return zinc != null ? zinc : 0.0; }
    public void setZinc(Double zinc) { this.zinc = zinc; }

    public Double getSodium() { return sodium != null ? sodium : 0.0; }
    public void setSodium(Double sodium) { this.sodium = sodium; }

    public Double getFiberPer100() { return fiber != null ? fiber : 0.0; }
    public void setFiberPer100(Double v) { if (v != null) this.fiber = v; }

    public Double getVitaminAMcgPer100() { return getVitaminA(); }
    public void setVitaminAMcgPer100(Double v) { if (v != null) this.vitaminA = v; }

    public Double getVitaminCMgPer100() { return getVitaminC(); }
    public void setVitaminCMgPer100(Double v) { if (v != null) this.vitaminC = v; }

    public Double getVitaminDMcgPer100() { return getVitaminD(); }
    public void setVitaminDMcgPer100(Double v) { if (v != null) this.vitaminD = v; }

    public Double getVitaminEMgPer100() { return getVitaminE(); }
    public void setVitaminEMgPer100(Double v) { if (v != null) this.vitaminE = v; }

    public Double getVitaminB12McgPer100() { return getVitaminB12(); }
    public void setVitaminB12McgPer100(Double v) { if (v != null) this.vitaminB12 = v; }

    public Double getFolateMcgPer100() { return getFolate(); }
    public void setFolateMcgPer100(Double v) { if (v != null) this.folate = v; }

    public Double getCalciumMgPer100() { return getCalcium(); }
    public void setCalciumMgPer100(Double v) { if (v != null) this.calcium = v; }

    public Double getIronMgPer100() { return getIron(); }
    public void setIronMgPer100(Double v) { if (v != null) this.iron = v; }

    public Double getMagnesiumMgPer100() { return getMagnesium(); }
    public void setMagnesiumMgPer100(Double v) { if (v != null) this.magnesium = v; }

    public Double getPotassiumMgPer100() { return getPotassium(); }
    public void setPotassiumMgPer100(Double v) { if (v != null) this.potassium = v; }

    public Double getZincMgPer100() { return getZinc(); }
    public void setZincMgPer100(Double v) { if (v != null) this.zinc = v; }

    public Double getSodiumMgPer100() { return getSodium(); }
    public void setSodiumMgPer100(Double v) { if (v != null) this.sodium = v; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public QualityRating getQualityRating() { return qualityRating; }
    public void setQualityRating(QualityRating qualityRating) { this.qualityRating = qualityRating; }

    public FoodStatus getStatus() { return status; }
    public void setStatus(FoodStatus status) { this.status = status; }

    public Set<String> getAllergens() { return allergens; }
    public void setAllergens(Set<String> allergens) { this.allergens = allergens != null ? allergens : new HashSet<>(); }

    public Set<MealType> getRecommendedMeals() { return recommendedMeals; }
    public void setRecommendedMeals(Set<MealType> recommendedMeals) { this.recommendedMeals = recommendedMeals != null ? recommendedMeals : new HashSet<>(); }

    public List<PortionOption> getPortionOptions() { return portionOptions; }
    public void setPortionOptions(List<PortionOption> portionOptions) { this.portionOptions = portionOptions != null ? portionOptions : new ArrayList<>(); }

    public Integer getMatchScore() { return matchScore; }
    public void setMatchScore(Integer matchScore) { this.matchScore = matchScore; }

    public Double getSuggestedGrams() { return suggestedGrams; }
    public void setSuggestedGrams(Double suggestedGrams) { this.suggestedGrams = suggestedGrams; }

    public String getSuggestedPortionLabel() { return suggestedPortionLabel; }
    public void setSuggestedPortionLabel(String suggestedPortionLabel) { this.suggestedPortionLabel = suggestedPortionLabel; }

    public Double getSuggestedKcal() { return suggestedKcal; }
    public void setSuggestedKcal(Double suggestedKcal) { this.suggestedKcal = suggestedKcal; }

    public Double getSuggestedProtein() { return suggestedProtein; }
    public void setSuggestedProtein(Double suggestedProtein) { this.suggestedProtein = suggestedProtein; }

    public Double getSuggestedCarbs() { return suggestedCarbs; }
    public void setSuggestedCarbs(Double suggestedCarbs) { this.suggestedCarbs = suggestedCarbs; }

    public Double getSuggestedFat() { return suggestedFat; }
    public void setSuggestedFat(Double suggestedFat) { this.suggestedFat = suggestedFat; }

    public Double getSuggestedFiber() { return suggestedFiber; }
    public void setSuggestedFiber(Double suggestedFiber) { this.suggestedFiber = suggestedFiber; }

    public String getRecommendationReason() { return recommendationReason; }
    public void setRecommendationReason(String recommendationReason) { this.recommendationReason = recommendationReason; }

    public List<String> getHealthWarnings() { return healthWarnings; }
    public void setHealthWarnings(List<String> healthWarnings) { this.healthWarnings = healthWarnings != null ? healthWarnings : new ArrayList<>(); }
}

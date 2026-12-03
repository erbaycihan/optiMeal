package com.optimeal.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.optimeal.entity.PortionOption;
import com.optimeal.enums.BaseUnit;
import com.optimeal.enums.MealType;
import com.optimeal.enums.QualityRating;

import java.util.List;
import java.util.Set;

// Yönetici katalogdaki bir besini yayına alırken (PATCH /api/admin/foods/{id}/publish) isteğe bağlı olarak besin değerlerini güncellemek için kullandığı DTO sınıfıdır.
public class PublishFoodRequest {

    private String name;
    private Boolean isComposite;
    private BaseUnit baseUnit;
    private String servingSizeUnit;

    @JsonAlias({"caloriesPer100"})
    private Double kcal;
    @JsonAlias({"proteinPer100"})
    private Double protein;
    @JsonAlias({"carbsPer100"})
    private Double carbs;
    @JsonAlias({"fatPer100"})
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
    private Set<String> allergens;
    private Set<MealType> recommendedMeals;
    private List<PortionOption> portionOptions;

    public PublishFoodRequest() {
    }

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

    public Double getVitaminA() { return vitaminA; }
    public void setVitaminA(Double vitaminA) { this.vitaminA = vitaminA; }

    public Double getVitaminC() { return vitaminC; }
    public void setVitaminC(Double vitaminC) { this.vitaminC = vitaminC; }

    public Double getVitaminD() { return vitaminD; }
    public void setVitaminD(Double vitaminD) { this.vitaminD = vitaminD; }

    public Double getVitaminE() { return vitaminE; }
    public void setVitaminE(Double vitaminE) { this.vitaminE = vitaminE; }

    public Double getVitaminB12() { return vitaminB12; }
    public void setVitaminB12(Double vitaminB12) { this.vitaminB12 = vitaminB12; }

    public Double getFolate() { return folate; }
    public void setFolate(Double folate) { this.folate = folate; }

    public Double getCalcium() { return calcium; }
    public void setCalcium(Double calcium) { this.calcium = calcium; }

    public Double getIron() { return iron; }
    public void setIron(Double iron) { this.iron = iron; }

    public Double getMagnesium() { return magnesium; }
    public void setMagnesium(Double magnesium) { this.magnesium = magnesium; }

    public Double getPotassium() { return potassium; }
    public void setPotassium(Double potassium) { this.potassium = potassium; }

    public Double getZinc() { return zinc; }
    public void setZinc(Double zinc) { this.zinc = zinc; }

    public Double getSodium() { return sodium; }
    public void setSodium(Double sodium) { this.sodium = sodium; }

    // --- 12 Mikro Besin + Lif için *Per100 Delegasyon Erişimcileri ---

    public Double getFiberPer100() { return fiber; }
    public void setFiberPer100(Double v) { if (v != null) this.fiber = v; }

    public Double getVitaminAMcgPer100() { return vitaminA; }
    public void setVitaminAMcgPer100(Double v) { if (v != null) this.vitaminA = v; }

    public Double getVitaminCMgPer100() { return vitaminC; }
    public void setVitaminCMgPer100(Double v) { if (v != null) this.vitaminC = v; }

    public Double getVitaminDMcgPer100() { return vitaminD; }
    public void setVitaminDMcgPer100(Double v) { if (v != null) this.vitaminD = v; }

    public Double getVitaminEMgPer100() { return vitaminE; }
    public void setVitaminEMgPer100(Double v) { if (v != null) this.vitaminE = v; }

    public Double getVitaminB12McgPer100() { return vitaminB12; }
    public void setVitaminB12McgPer100(Double v) { if (v != null) this.vitaminB12 = v; }

    public Double getFolateMcgPer100() { return folate; }
    public void setFolateMcgPer100(Double v) { if (v != null) this.folate = v; }

    public Double getCalciumMgPer100() { return calcium; }
    public void setCalciumMgPer100(Double v) { if (v != null) this.calcium = v; }

    public Double getIronMgPer100() { return iron; }
    public void setIronMgPer100(Double v) { if (v != null) this.iron = v; }

    public Double getMagnesiumMgPer100() { return magnesium; }
    public void setMagnesiumMgPer100(Double v) { if (v != null) this.magnesium = v; }

    public Double getPotassiumMgPer100() { return potassium; }
    public void setPotassiumMgPer100(Double v) { if (v != null) this.potassium = v; }

    public Double getZincMgPer100() { return zinc; }
    public void setZincMgPer100(Double v) { if (v != null) this.zinc = v; }

    public Double getSodiumMgPer100() { return sodium; }
    public void setSodiumMgPer100(Double v) { if (v != null) this.sodium = v; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public QualityRating getQualityRating() { return qualityRating; }
    public void setQualityRating(QualityRating qualityRating) { this.qualityRating = qualityRating; }

    public Set<String> getAllergens() { return allergens; }
    public void setAllergens(Set<String> allergens) { this.allergens = allergens; }

    public Set<MealType> getRecommendedMeals() { return recommendedMeals; }
    public void setRecommendedMeals(Set<MealType> recommendedMeals) { this.recommendedMeals = recommendedMeals; }

    public List<PortionOption> getPortionOptions() { return portionOptions; }
    public void setPortionOptions(List<PortionOption> portionOptions) { this.portionOptions = portionOptions; }
}

package com.optimeal.dto;

import com.optimeal.entity.PortionOption;
import com.optimeal.enums.PortionType;
import com.optimeal.enums.QualityRating;
import java.util.List;

// Bir öğün içerisine eklenmiş tekil besinin adını, kategorisini, porsiyon açıklamasını, 100g referansını ve hesaplanmış makro + 12 mikro besin değerlerini taşıyan DTO sınıfıdır.
public class MealItemDto {

    private Long id;
    private Long foodId;
    private String foodName;
    private String foodCategory;
    private String foodImageUrl;
    private QualityRating qualityRating;
    private Long mealCategoryId;
    private String mealCategoryName;
    private Double quantity;
    private Double grams;
    private PortionType portionType;
    private String portionDescription;
    private List<PortionOption> portionOptions;

    private Double calculatedKcal;
    private Double calculatedProtein;
    private Double calculatedCarbs;
    private Double calculatedFat;
    private Double calculatedFiber;

    private Double calculatedVitaminA;
    private Double calculatedVitaminC;
    private Double calculatedVitaminD;
    private Double calculatedVitaminE;
    private Double calculatedVitaminB12;
    private Double calculatedFolate;

    private Double calculatedCalcium;
    private Double calculatedIron;
    private Double calculatedMagnesium;
    private Double calculatedPotassium;
    private Double calculatedZinc;
    private Double calculatedSodium;

    private Double foodKcalPer100;
    private Double foodProteinPer100;
    private Double foodCarbsPer100;
    private Double foodFatPer100;
    private Double foodFiberPer100;
    private Double foodVitaminAPer100;
    private Double foodVitaminCPer100;
    private Double foodVitaminDPer100;
    private Double foodVitaminEPer100;
    private Double foodVitaminB12Per100;
    private Double foodFolatePer100;
    private Double foodCalciumPer100;
    private Double foodIronPer100;
    private Double foodMagnesiumPer100;
    private Double foodPotassiumPer100;
    private Double foodZincPer100;
    private Double foodSodiumPer100;

    public MealItemDto() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getFoodId() { return foodId; }
    public void setFoodId(Long foodId) { this.foodId = foodId; }

    public String getFoodName() { return foodName; }
    public void setFoodName(String foodName) { this.foodName = foodName; }

    public String getFoodCategory() { return foodCategory; }
    public void setFoodCategory(String foodCategory) { this.foodCategory = foodCategory; }

    public String getFoodImageUrl() { return foodImageUrl; }
    public void setFoodImageUrl(String foodImageUrl) { this.foodImageUrl = foodImageUrl; }

    public QualityRating getQualityRating() { return qualityRating; }
    public void setQualityRating(QualityRating qualityRating) { this.qualityRating = qualityRating; }

    public Long getMealCategoryId() { return mealCategoryId; }
    public void setMealCategoryId(Long mealCategoryId) { this.mealCategoryId = mealCategoryId; }

    public String getMealCategoryName() { return mealCategoryName; }
    public void setMealCategoryName(String mealCategoryName) { this.mealCategoryName = mealCategoryName; }

    public List<PortionOption> getPortionOptions() { return portionOptions; }
    public void setPortionOptions(List<PortionOption> portionOptions) { this.portionOptions = portionOptions; }

    public Double getFoodKcalPer100() { return foodKcalPer100; }
    public void setFoodKcalPer100(Double foodKcalPer100) { this.foodKcalPer100 = foodKcalPer100; }
    public Double getFoodProteinPer100() { return foodProteinPer100; }
    public void setFoodProteinPer100(Double foodProteinPer100) { this.foodProteinPer100 = foodProteinPer100; }
    public Double getFoodCarbsPer100() { return foodCarbsPer100; }
    public void setFoodCarbsPer100(Double foodCarbsPer100) { this.foodCarbsPer100 = foodCarbsPer100; }
    public Double getFoodFatPer100() { return foodFatPer100; }
    public void setFoodFatPer100(Double foodFatPer100) { this.foodFatPer100 = foodFatPer100; }
    public Double getFoodFiberPer100() { return foodFiberPer100; }
    public void setFoodFiberPer100(Double foodFiberPer100) { this.foodFiberPer100 = foodFiberPer100; }
    public Double getFoodVitaminAPer100() { return foodVitaminAPer100; }
    public void setFoodVitaminAPer100(Double foodVitaminAPer100) { this.foodVitaminAPer100 = foodVitaminAPer100; }
    public Double getFoodVitaminCPer100() { return foodVitaminCPer100; }
    public void setFoodVitaminCPer100(Double foodVitaminCPer100) { this.foodVitaminCPer100 = foodVitaminCPer100; }
    public Double getFoodVitaminDPer100() { return foodVitaminDPer100; }
    public void setFoodVitaminDPer100(Double foodVitaminDPer100) { this.foodVitaminDPer100 = foodVitaminDPer100; }
    public Double getFoodVitaminEPer100() { return foodVitaminEPer100; }
    public void setFoodVitaminEPer100(Double foodVitaminEPer100) { this.foodVitaminEPer100 = foodVitaminEPer100; }
    public Double getFoodVitaminB12Per100() { return foodVitaminB12Per100; }
    public void setFoodVitaminB12Per100(Double foodVitaminB12Per100) { this.foodVitaminB12Per100 = foodVitaminB12Per100; }
    public Double getFoodFolatePer100() { return foodFolatePer100; }
    public void setFoodFolatePer100(Double foodFolatePer100) { this.foodFolatePer100 = foodFolatePer100; }
    public Double getFoodCalciumPer100() { return foodCalciumPer100; }
    public void setFoodCalciumPer100(Double foodCalciumPer100) { this.foodCalciumPer100 = foodCalciumPer100; }
    public Double getFoodIronPer100() { return foodIronPer100; }
    public void setFoodIronPer100(Double foodIronPer100) { this.foodIronPer100 = foodIronPer100; }
    public Double getFoodMagnesiumPer100() { return foodMagnesiumPer100; }
    public void setFoodMagnesiumPer100(Double foodMagnesiumPer100) { this.foodMagnesiumPer100 = foodMagnesiumPer100; }
    public Double getFoodPotassiumPer100() { return foodPotassiumPer100; }
    public void setFoodPotassiumPer100(Double foodPotassiumPer100) { this.foodPotassiumPer100 = foodPotassiumPer100; }
    public Double getFoodZincPer100() { return foodZincPer100; }
    public void setFoodZincPer100(Double foodZincPer100) { this.foodZincPer100 = foodZincPer100; }
    public Double getFoodSodiumPer100() { return foodSodiumPer100; }
    public void setFoodSodiumPer100(Double foodSodiumPer100) { this.foodSodiumPer100 = foodSodiumPer100; }

    public Double getQuantity() { return quantity; }
    public void setQuantity(Double quantity) { this.quantity = quantity; }

    public Double getGrams() { return grams; }
    public void setGrams(Double grams) { this.grams = grams; }

    public PortionType getPortionType() { return portionType; }
    public void setPortionType(PortionType portionType) { this.portionType = portionType; }

    public String getPortionDescription() { return portionDescription; }
    public void setPortionDescription(String portionDescription) { this.portionDescription = portionDescription; }

    public Double getCalculatedKcal() { return calculatedKcal; }
    public void setCalculatedKcal(Double calculatedKcal) { this.calculatedKcal = calculatedKcal; }

    public Double getCalculatedProtein() { return calculatedProtein; }
    public void setCalculatedProtein(Double calculatedProtein) { this.calculatedProtein = calculatedProtein; }

    public Double getCalculatedCarbs() { return calculatedCarbs; }
    public void setCalculatedCarbs(Double calculatedCarbs) { this.calculatedCarbs = calculatedCarbs; }

    public Double getCalculatedFat() { return calculatedFat; }
    public void setCalculatedFat(Double calculatedFat) { this.calculatedFat = calculatedFat; }

    public Double getCalculatedFiber() { return calculatedFiber; }
    public void setCalculatedFiber(Double calculatedFiber) { this.calculatedFiber = calculatedFiber; }

    public Double getCalculatedVitaminA() { return calculatedVitaminA; }
    public void setCalculatedVitaminA(Double calculatedVitaminA) { this.calculatedVitaminA = calculatedVitaminA; }

    public Double getCalculatedVitaminC() { return calculatedVitaminC; }
    public void setCalculatedVitaminC(Double calculatedVitaminC) { this.calculatedVitaminC = calculatedVitaminC; }

    public Double getCalculatedVitaminD() { return calculatedVitaminD; }
    public void setCalculatedVitaminD(Double calculatedVitaminD) { this.calculatedVitaminD = calculatedVitaminD; }

    public Double getCalculatedVitaminE() { return calculatedVitaminE; }
    public void setCalculatedVitaminE(Double calculatedVitaminE) { this.calculatedVitaminE = calculatedVitaminE; }

    public Double getCalculatedVitaminB12() { return calculatedVitaminB12; }
    public void setCalculatedVitaminB12(Double calculatedVitaminB12) { this.calculatedVitaminB12 = calculatedVitaminB12; }

    public Double getCalculatedFolate() { return calculatedFolate; }
    public void setCalculatedFolate(Double calculatedFolate) { this.calculatedFolate = calculatedFolate; }

    public Double getCalculatedCalcium() { return calculatedCalcium; }
    public void setCalculatedCalcium(Double calculatedCalcium) { this.calculatedCalcium = calculatedCalcium; }

    public Double getIron() { return calculatedIron; }
    public Double getCalculatedIron() { return calculatedIron; }
    public void setCalculatedIron(Double calculatedIron) { this.calculatedIron = calculatedIron; }

    public Double getCalculatedMagnesium() { return calculatedMagnesium; }
    public void setCalculatedMagnesium(Double calculatedMagnesium) { this.calculatedMagnesium = calculatedMagnesium; }

    public Double getCalculatedPotassium() { return calculatedPotassium; }
    public void setCalculatedPotassium(Double calculatedPotassium) { this.calculatedPotassium = calculatedPotassium; }

    public Double getCalculatedZinc() { return calculatedZinc; }
    public void setCalculatedZinc(Double calculatedZinc) { this.calculatedZinc = calculatedZinc; }

    public Double getCalculatedSodium() { return calculatedSodium; }
    public void setCalculatedSodium(Double calculatedSodium) { this.calculatedSodium = calculatedSodium; }
}

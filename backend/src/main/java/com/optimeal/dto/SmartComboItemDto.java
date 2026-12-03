package com.optimeal.dto;

import com.optimeal.enums.PortionType;
import com.optimeal.enums.QualityRating;

// Akıllı öğün kombinasyonu içindeki tek bir besin kalemini ve POST /api/meals/items/batch ucuna doğrudan gönderilebilecek gramaj/etiket alanlarını taşır.
public class SmartComboItemDto {

    private Long foodId;
    private String foodName;
    private String category;
    private Double grams;
    private Double quantity;
    private PortionType portionType = PortionType.GRAMS;
    private String portionLabel;
    private Double kcal;
    private Double protein;
    private Double carbs;
    private Double fat;
    private Double fiber;
    private QualityRating qualityRating;

    // JSON serileştirme için parametresiz varsayılan yapıcı metottur.
    public SmartComboItemDto() {
    }

    public Long getFoodId() { return foodId; }
    public void setFoodId(Long foodId) { this.foodId = foodId; }

    public String getFoodName() { return foodName; }
    public void setFoodName(String foodName) { this.foodName = foodName; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public Double getGrams() { return grams; }
    public void setGrams(Double grams) {
        this.grams = grams;
        this.quantity = grams;
    }

    public Double getQuantity() { return quantity; }
    public void setQuantity(Double quantity) { this.quantity = quantity; }

    public PortionType getPortionType() { return portionType; }
    public void setPortionType(PortionType portionType) { this.portionType = portionType != null ? portionType : PortionType.GRAMS; }

    public String getPortionLabel() { return portionLabel; }
    public void setPortionLabel(String portionLabel) { this.portionLabel = portionLabel; }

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
}

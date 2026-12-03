package com.optimeal.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.optimeal.enums.PortionType;
import io.swagger.v3.oas.annotations.media.Schema;

// Öğüne eklenmiş mevcut bir besin kaleminin porsiyon/gramaj bilgisini veya bulunduğu öğün kategorisini güncellemek için kullanılan istek DTO sınıfıdır.
public class UpdateMealItemRequest {

    private PortionType portionType = PortionType.GRAMS;

    @JsonAlias({"gramWeight", "gram"})
    private Double grams;

    private Double quantity;

    private String portionLabel;

    @Schema(description = "Besini başka bir aktif öğün kategorisine taşımak için opsiyonel hedef kategori ID'si")
    private Long mealCategoryId;

    @Schema(description = "Geriye dönük uyumluluk için opsiyonel öğün kodu (KAHVALTI, OGLE, AKSAM, ARA_OGUN)")
    private String mealType;

    public UpdateMealItemRequest() {
    }

    public PortionType getPortionType() {
        return portionType;
    }

    public void setPortionType(PortionType portionType) {
        this.portionType = portionType != null ? portionType : PortionType.GRAMS;
    }

    public Double getGrams() {
        return grams;
    }

    public void setGrams(Double grams) {
        this.grams = grams;
    }

    public Double getQuantity() {
        return quantity;
    }

    public void setQuantity(Double quantity) {
        this.quantity = quantity;
    }

    public String getPortionLabel() {
        return portionLabel;
    }

    public void setPortionLabel(String portionLabel) {
        this.portionLabel = portionLabel;
    }

    public Long getMealCategoryId() {
        return mealCategoryId;
    }

    public void setMealCategoryId(Long mealCategoryId) {
        this.mealCategoryId = mealCategoryId;
    }

    public String getMealType() {
        return mealType;
    }

    public void setMealType(String mealType) {
        this.mealType = mealType;
    }
}

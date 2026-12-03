package com.optimeal.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.optimeal.enums.PortionType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

// Kullanıcının bir öğüne tekil besin eklemek istediğinde gönderdiği tarih, dinamik öğün kategorisi veya eski öğün tipi, besin kimliği ve gramaj verilerini taşıyan DTO sınıfıdır.
public class AddMealItemRequest {

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate date;

    private Long mealCategoryId;

    @Schema(description = "Eski istemci uyumluluğu için öğün kodu (KAHVALTI, OGLE, AKSAM, ARA_OGUN) veya kategori adı", example = "KAHVALTI")
    private String mealType;

    @NotNull(message = "Besin seçilmelidir")
    private Long foodId;

    // Porsiyon adedi veya (grams verilmemişken portionType=GRAMS ise) gramaj değeridir.
    private Double quantity;

    private PortionType portionType = PortionType.GRAMS;

    @JsonAlias({"gramWeight", "gram"})
    private Double grams;

    private String portionLabel;

    public AddMealItemRequest() {
    }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public Long getMealCategoryId() { return mealCategoryId; }
    public void setMealCategoryId(Long mealCategoryId) { this.mealCategoryId = mealCategoryId; }

    public String getMealType() { return mealType; }
    public void setMealType(String mealType) { this.mealType = mealType; }

    public Long getFoodId() { return foodId; }
    public void setFoodId(Long foodId) { this.foodId = foodId; }

    public Double getQuantity() { return quantity; }
    public void setQuantity(Double quantity) { this.quantity = quantity; }

    public PortionType getPortionType() { return portionType; }
    public void setPortionType(PortionType portionType) {
        this.portionType = portionType != null ? portionType : PortionType.GRAMS;
    }

    public Double getGrams() { return grams; }
    public void setGrams(Double grams) { this.grams = grams; }

    public String getPortionLabel() { return portionLabel; }
    public void setPortionLabel(String portionLabel) { this.portionLabel = portionLabel; }
}

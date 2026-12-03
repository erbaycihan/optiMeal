package com.optimeal.dto;

// Günlük Beslenme Skoru kartında bugünün makro açığına ve alerjen profiline göre gösterilen kompakt besin önerisi DTO sınıfıdır.
public class QuickFoodSuggestionDto {

    private Long foodId;
    private String foodName;
    private String highlight;

    // JSON serileştirme için parametresiz varsayılan yapıcı metottur.
    public QuickFoodSuggestionDto() {
    }

    public QuickFoodSuggestionDto(Long foodId, String foodName, String highlight) {
        this.foodId = foodId;
        this.foodName = foodName;
        this.highlight = highlight;
    }

    public Long getFoodId() { return foodId; }
    public void setFoodId(Long foodId) { this.foodId = foodId; }

    public String getFoodName() { return foodName; }
    public void setFoodName(String foodName) { this.foodName = foodName; }

    public String getHighlight() { return highlight; }
    public void setHighlight(String highlight) { this.highlight = highlight; }
}

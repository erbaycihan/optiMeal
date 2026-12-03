package com.optimeal.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Akıllı öğün tamamlayıcı (Smart Combo) servisinin kalan hedefler ve önerilen kombinasyon listesiyle birlikte döndürdüğü yanıt DTO sınıfıdır.
public class SmartComboResponse {

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate date;
    private boolean feasible;
    private String message;
    private RemainingMacrosDto remainingTargets = new RemainingMacrosDto();
    private List<SmartComboOptionDto> combos = new ArrayList<>();

    // Kalan hedefleri özetleyen sade alt DTO sınıfıdır.
    public static class RemainingMacrosDto {
        private Double kcal = 0.0;
        private Double protein = 0.0;
        private Double carbs = 0.0;
        private Double fat = 0.0;

        public RemainingMacrosDto() {
        }

        public RemainingMacrosDto(Double kcal, Double protein, Double carbs, Double fat) {
            this.kcal = kcal;
            this.protein = protein;
            this.carbs = carbs;
            this.fat = fat;
        }

        public Double getKcal() { return kcal; }
        public void setKcal(Double kcal) { this.kcal = kcal; }

        public Double getProtein() { return protein; }
        public void setProtein(Double protein) { this.protein = protein; }

        public Double getCarbs() { return carbs; }
        public void setCarbs(Double carbs) { this.carbs = carbs; }

        public Double getFat() { return fat; }
        public void setFat(Double fat) { this.fat = fat; }
    }

    // JSON serileştirme için parametresiz varsayılan yapıcı metottur.
    public SmartComboResponse() {
    }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public boolean isFeasible() { return feasible; }
    public void setFeasible(boolean feasible) { this.feasible = feasible; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public RemainingMacrosDto getRemainingTargets() { return remainingTargets; }
    public void setRemainingTargets(RemainingMacrosDto remainingTargets) { this.remainingTargets = remainingTargets; }

    public List<SmartComboOptionDto> getCombos() { return combos; }
    public void setCombos(List<SmartComboOptionDto> combos) { this.combos = combos != null ? combos : new ArrayList<>(); }
}

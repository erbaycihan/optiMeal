package com.optimeal.dto;

import com.optimeal.entity.Food;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Ana sayfadan öğün eklemeden bir besini gramaj ölçekli, 12 mikro besin & RDA detaylı, sağlık/alerjen uyarılı ve alternatifli incelemek için kullanılan yanıt DTO sınıfıdır.
public class FoodInspectResponse {

    private Food food;

    private Double grams;
    private Double scaledKcal;
    private Double scaledProtein;
    private Double scaledCarbs;
    private Double scaledFat;
    private Double scaledFiber;

    private Double scaledVitaminA;
    private Double scaledVitaminC;
    private Double scaledVitaminD;
    private Double scaledVitaminE;
    private Double scaledVitaminB12;
    private Double scaledFolate;

    private Double scaledCalcium;
    private Double scaledIron;
    private Double scaledMagnesium;
    private Double scaledPotassium;
    private Double scaledZinc;
    private Double scaledSodium;

    private DailyTotalsDto micronutrientRdaTargets;
    private Map<String, Double> micronutrientRdaPercentages = new LinkedHashMap<>();
    private List<MicronutrientItemSummaryDto> micronutrients = new ArrayList<>();

    private Boolean authenticated = false;
    private Boolean isSafeForUser;
    private List<String> allergenMatches = new ArrayList<>();
    private List<String> chronicWarnings = new ArrayList<>();
    private Double percentOfDailyKcal;
    private Double percentOfRemainingKcal;
    private Double percentOfDailyProtein;
    private Double percentOfDailyCarbs;
    private Double percentOfDailyFat;

    private List<FoodAlternativeDto> alternatives = new ArrayList<>();

    public FoodInspectResponse() {
    }

    public Food getFood() { return food; }
    public void setFood(Food food) { this.food = food; }

    public Double getGrams() { return grams; }
    public void setGrams(Double grams) { this.grams = grams; }

    public Double getScaledKcal() { return scaledKcal; }
    public void setScaledKcal(Double scaledKcal) { this.scaledKcal = scaledKcal; }

    public Double getScaledProtein() { return scaledProtein; }
    public void setScaledProtein(Double scaledProtein) { this.scaledProtein = scaledProtein; }

    public Double getScaledCarbs() { return scaledCarbs; }
    public void setScaledCarbs(Double scaledCarbs) { this.scaledCarbs = scaledCarbs; }

    public Double getScaledFat() { return scaledFat; }
    public void setScaledFat(Double scaledFat) { this.scaledFat = scaledFat; }

    public Double getScaledFiber() { return scaledFiber; }
    public void setScaledFiber(Double scaledFiber) { this.scaledFiber = scaledFiber; }

    public Double getScaledVitaminA() { return scaledVitaminA; }
    public void setScaledVitaminA(Double scaledVitaminA) { this.scaledVitaminA = scaledVitaminA; }

    public Double getScaledVitaminC() { return scaledVitaminC; }
    public void setScaledVitaminC(Double scaledVitaminC) { this.scaledVitaminC = scaledVitaminC; }

    public Double getScaledVitaminD() { return scaledVitaminD; }
    public void setScaledVitaminD(Double scaledVitaminD) { this.scaledVitaminD = scaledVitaminD; }

    public Double getScaledVitaminE() { return scaledVitaminE; }
    public void setScaledVitaminE(Double scaledVitaminE) { this.scaledVitaminE = scaledVitaminE; }

    public Double getScaledVitaminB12() { return scaledVitaminB12; }
    public void setScaledVitaminB12(Double scaledVitaminB12) { this.scaledVitaminB12 = scaledVitaminB12; }

    public Double getScaledFolate() { return scaledFolate; }
    public void setScaledFolate(Double scaledFolate) { this.scaledFolate = scaledFolate; }

    public Double getScaledCalcium() { return scaledCalcium; }
    public void setScaledCalcium(Double scaledCalcium) { this.scaledCalcium = scaledCalcium; }

    public Double getScaledIron() { return scaledIron; }
    public void setScaledIron(Double scaledIron) { this.scaledIron = scaledIron; }

    public Double getScaledMagnesium() { return scaledMagnesium; }
    public void setScaledMagnesium(Double scaledMagnesium) { this.scaledMagnesium = scaledMagnesium; }

    public Double getScaledPotassium() { return scaledPotassium; }
    public void setScaledPotassium(Double scaledPotassium) { this.scaledPotassium = scaledPotassium; }

    public Double getScaledZinc() { return scaledZinc; }
    public void setScaledZinc(Double scaledZinc) { this.scaledZinc = scaledZinc; }

    public Double getScaledSodium() { return scaledSodium; }
    public void setScaledSodium(Double scaledSodium) { this.scaledSodium = scaledSodium; }

    public DailyTotalsDto getMicronutrientRdaTargets() { return micronutrientRdaTargets; }
    public void setMicronutrientRdaTargets(DailyTotalsDto micronutrientRdaTargets) {
        this.micronutrientRdaTargets = micronutrientRdaTargets;
    }

    public Map<String, Double> getMicronutrientRdaPercentages() { return micronutrientRdaPercentages; }
    public void setMicronutrientRdaPercentages(Map<String, Double> micronutrientRdaPercentages) {
        this.micronutrientRdaPercentages = micronutrientRdaPercentages != null ? micronutrientRdaPercentages : new LinkedHashMap<>();
    }

    public List<MicronutrientItemSummaryDto> getMicronutrients() { return micronutrients; }
    public void setMicronutrients(List<MicronutrientItemSummaryDto> micronutrients) {
        this.micronutrients = micronutrients != null ? micronutrients : new ArrayList<>();
    }

    public Boolean getAuthenticated() { return authenticated; }
    public void setAuthenticated(Boolean authenticated) { this.authenticated = authenticated; }

    public Boolean getIsSafeForUser() { return isSafeForUser; }
    public void setIsSafeForUser(Boolean safeForUser) { isSafeForUser = safeForUser; }

    public List<String> getAllergenMatches() { return allergenMatches; }
    public void setAllergenMatches(List<String> allergenMatches) { this.allergenMatches = allergenMatches != null ? allergenMatches : new ArrayList<>(); }

    public List<String> getChronicWarnings() { return chronicWarnings; }
    public void setChronicWarnings(List<String> chronicWarnings) { this.chronicWarnings = chronicWarnings != null ? chronicWarnings : new ArrayList<>(); }

    public Double getPercentOfDailyKcal() { return percentOfDailyKcal; }
    public void setPercentOfDailyKcal(Double percentOfDailyKcal) { this.percentOfDailyKcal = percentOfDailyKcal; }

    public Double getPercentOfRemainingKcal() { return percentOfRemainingKcal; }
    public void setPercentOfRemainingKcal(Double percentOfRemainingKcal) { this.percentOfRemainingKcal = percentOfRemainingKcal; }

    public Double getPercentOfDailyProtein() { return percentOfDailyProtein; }
    public void setPercentOfDailyProtein(Double percentOfDailyProtein) { this.percentOfDailyProtein = percentOfDailyProtein; }

    public Double getPercentOfDailyCarbs() { return percentOfDailyCarbs; }
    public void setPercentOfDailyCarbs(Double percentOfDailyCarbs) { this.percentOfDailyCarbs = percentOfDailyCarbs; }

    public Double getPercentOfDailyFat() { return percentOfDailyFat; }
    public void setPercentOfDailyFat(Double percentOfDailyFat) { this.percentOfDailyFat = percentOfDailyFat; }

    public List<FoodAlternativeDto> getAlternatives() { return alternatives; }
    public void setAlternatives(List<FoodAlternativeDto> alternatives) { this.alternatives = alternatives != null ? alternatives : new ArrayList<>(); }
}

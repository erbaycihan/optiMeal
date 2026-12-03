package com.optimeal.dto;

import java.util.LinkedHashMap;
import java.util.Map;

// Günlük toplam alınan veya hedeflenen kalori, makro (protein, karb, yağ, lif), 12 mikro besin ve RDA yüzdelerini taşıyan DTO sınıfıdır.
public class DailyTotalsDto {

    private Double kcal = 0.0;
    private Double protein = 0.0;
    private Double carbs = 0.0;
    private Double fat = 0.0;
    private Double fiber = 0.0;

    private Double vitaminA = 0.0;
    private Double vitaminC = 0.0;
    private Double vitaminD = 0.0;
    private Double vitaminE = 0.0;
    private Double vitaminB12 = 0.0;
    private Double folate = 0.0;

    private Double calcium = 0.0;
    private Double iron = 0.0;
    private Double magnesium = 0.0;
    private Double potassium = 0.0;
    private Double zinc = 0.0;
    private Double sodium = 0.0;

    private Map<String, Double> rdaPercentages = new LinkedHashMap<>();

    public DailyTotalsDto() {
    }

    public Double getKcal() { return kcal; }
    public void setKcal(Double kcal) { this.kcal = kcal != null ? kcal : 0.0; }

    public Double getProtein() { return protein; }
    public void setProtein(Double protein) { this.protein = protein != null ? protein : 0.0; }

    public Double getCarbs() { return carbs; }
    public void setCarbs(Double carbs) { this.carbs = carbs != null ? carbs : 0.0; }

    public Double getFat() { return fat; }
    public void setFat(Double fat) { this.fat = fat != null ? fat : 0.0; }

    public Double getFiber() { return fiber; }
    public void setFiber(Double fiber) { this.fiber = fiber != null ? fiber : 0.0; }

    public Double getVitaminA() { return vitaminA != null ? vitaminA : 0.0; }
    public void setVitaminA(Double v) { this.vitaminA = v != null ? v : 0.0; }

    public Double getVitaminC() { return vitaminC != null ? vitaminC : 0.0; }
    public void setVitaminC(Double v) { this.vitaminC = v != null ? v : 0.0; }

    public Double getVitaminD() { return vitaminD != null ? vitaminD : 0.0; }
    public void setVitaminD(Double v) { this.vitaminD = v != null ? v : 0.0; }

    public Double getVitaminE() { return vitaminE != null ? vitaminE : 0.0; }
    public void setVitaminE(Double v) { this.vitaminE = v != null ? v : 0.0; }

    public Double getVitaminB12() { return vitaminB12 != null ? vitaminB12 : 0.0; }
    public void setVitaminB12(Double v) { this.vitaminB12 = v != null ? v : 0.0; }

    public Double getFolate() { return folate != null ? folate : 0.0; }
    public void setFolate(Double v) { this.folate = v != null ? v : 0.0; }

    public Double getCalcium() { return calcium != null ? calcium : 0.0; }
    public void setCalcium(Double v) { this.calcium = v != null ? v : 0.0; }

    public Double getIron() { return iron != null ? iron : 0.0; }
    public void setIron(Double v) { this.iron = v != null ? v : 0.0; }

    public Double getMagnesium() { return magnesium != null ? magnesium : 0.0; }
    public void setMagnesium(Double v) { this.magnesium = v != null ? v : 0.0; }

    public Double getPotassium() { return potassium != null ? potassium : 0.0; }
    public void setPotassium(Double v) { this.potassium = v != null ? v : 0.0; }

    public Double getZinc() { return zinc != null ? zinc : 0.0; }
    public void setZinc(Double v) { this.zinc = v != null ? v : 0.0; }

    public Double getSodium() { return sodium != null ? sodium : 0.0; }
    public void setSodium(Double v) { this.sodium = v != null ? v : 0.0; }

    // --- Birim sonekli açık delegasyon erişimcileri ---

    public Double getVitaminAMcg() { return getVitaminA(); }
    public void setVitaminAMcg(Double v) { if (v != null) this.vitaminA = v; }

    public Double getVitaminCMg() { return getVitaminC(); }
    public void setVitaminCMg(Double v) { if (v != null) this.vitaminC = v; }

    public Double getVitaminDMcg() { return getVitaminD(); }
    public void setVitaminDMcg(Double v) { if (v != null) this.vitaminD = v; }

    public Double getVitaminEMg() { return getVitaminE(); }
    public void setVitaminEMg(Double v) { if (v != null) this.vitaminE = v; }

    public Double getVitaminB12Mcg() { return getVitaminB12(); }
    public void setVitaminB12Mcg(Double v) { if (v != null) this.vitaminB12 = v; }

    public Double getFolateMcg() { return getFolate(); }
    public void setFolateMcg(Double v) { if (v != null) this.folate = v; }

    public Double getCalciumMg() { return getCalcium(); }
    public void setCalciumMg(Double v) { if (v != null) this.calcium = v; }

    public Double getIronMg() { return getIron(); }
    public void setIronMg(Double v) { if (v != null) this.iron = v; }

    public Double getMagnesiumMg() { return getMagnesium(); }
    public void setMagnesiumMg(Double v) { if (v != null) this.magnesium = v; }

    public Double getPotassiumMg() { return getPotassium(); }
    public void setPotassiumMg(Double v) { if (v != null) this.potassium = v; }

    public Double getZincMg() { return getZinc(); }
    public void setZincMg(Double v) { if (v != null) this.zinc = v; }

    public Double getSodiumMg() { return getSodium(); }
    public void setSodiumMg(Double v) { if (v != null) this.sodium = v; }

    public Map<String, Double> getRdaPercentages() { return rdaPercentages; }
    public void setRdaPercentages(Map<String, Double> rdaPercentages) {
        this.rdaPercentages = rdaPercentages != null ? rdaPercentages : new LinkedHashMap<>();
    }
}

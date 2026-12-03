package com.optimeal.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.optimeal.enums.PortionType;
import jakarta.persistence.*;

// Kullanıcının bir öğün içerisine eklediği tekil besin kaydını ve seçilen gramaja göre hesaplanmış makro + 12 mikro besin değerlerini tutan JPA varlığıdır.
@Entity
@Table(name = "meal_items")
@Access(AccessType.FIELD)
public class MealItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "meal_log_id", nullable = false)
    @JsonBackReference
    private MealLog mealLog;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "food_id", nullable = false)
    private Food food;

    @Column(nullable = false)
    private Double quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PortionType portionType = PortionType.GRAMS;

    private String portionLabel;
    private Double grams;

    private Double calculatedKcal = 0.0;
    private Double calculatedProtein = 0.0;
    private Double calculatedCarbs = 0.0;
    private Double calculatedFat = 0.0;
    private Double calculatedFiber = 0.0;

    private Double calculatedVitaminA = 0.0;
    private Double calculatedVitaminC = 0.0;
    private Double calculatedVitaminD = 0.0;
    private Double calculatedVitaminE = 0.0;
    private Double calculatedVitaminB12 = 0.0;
    private Double calculatedFolate = 0.0;

    private Double calculatedCalcium = 0.0;
    private Double calculatedIron = 0.0;
    private Double calculatedMagnesium = 0.0;
    private Double calculatedPotassium = 0.0;
    private Double calculatedZinc = 0.0;
    private Double calculatedSodium = 0.0;

    public MealItem() {
    }

    public MealItem(MealLog mealLog, Food food, Double quantity, PortionType portionType) {
        this.mealLog = mealLog;
        this.food = food;
        this.quantity = quantity;
        this.portionType = portionType;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public MealLog getMealLog() { return mealLog; }
    public void setMealLog(MealLog mealLog) { this.mealLog = mealLog; }

    public Food getFood() { return food; }
    public void setFood(Food food) { this.food = food; }

    public Double getQuantity() { return quantity; }
    public void setQuantity(Double quantity) { this.quantity = quantity; }

    public PortionType getPortionType() { return portionType; }
    public void setPortionType(PortionType portionType) { this.portionType = portionType; }

    public String getPortionLabel() { return portionLabel; }
    public void setPortionLabel(String portionLabel) { this.portionLabel = portionLabel; }

    public Double getGrams() { return grams; }
    public void setGrams(Double grams) { this.grams = grams; }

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

    public Double getCalculatedVitaminA() { return calculatedVitaminA != null ? calculatedVitaminA : 0.0; }
    public void setCalculatedVitaminA(Double v) { this.calculatedVitaminA = v != null ? v : 0.0; }

    public Double getCalculatedVitaminC() { return calculatedVitaminC != null ? calculatedVitaminC : 0.0; }
    public void setCalculatedVitaminC(Double v) { this.calculatedVitaminC = v != null ? v : 0.0; }

    public Double getCalculatedVitaminD() { return calculatedVitaminD != null ? calculatedVitaminD : 0.0; }
    public void setCalculatedVitaminD(Double v) { this.calculatedVitaminD = v != null ? v : 0.0; }

    public Double getCalculatedVitaminE() { return calculatedVitaminE != null ? calculatedVitaminE : 0.0; }
    public void setCalculatedVitaminE(Double v) { this.calculatedVitaminE = v != null ? v : 0.0; }

    public Double getCalculatedVitaminB12() { return calculatedVitaminB12 != null ? calculatedVitaminB12 : 0.0; }
    public void setCalculatedVitaminB12(Double v) { this.calculatedVitaminB12 = v != null ? v : 0.0; }

    public Double getCalculatedFolate() { return calculatedFolate != null ? calculatedFolate : 0.0; }
    public void setCalculatedFolate(Double v) { this.calculatedFolate = v != null ? v : 0.0; }

    public Double getCalculatedCalcium() { return calculatedCalcium != null ? calculatedCalcium : 0.0; }
    public void setCalculatedCalcium(Double v) { this.calculatedCalcium = v != null ? v : 0.0; }

    public Double getCalculatedIron() { return calculatedIron != null ? calculatedIron : 0.0; }
    public void setCalculatedIron(Double v) { this.calculatedIron = v != null ? v : 0.0; }

    public Double getCalculatedMagnesium() { return calculatedMagnesium != null ? calculatedMagnesium : 0.0; }
    public void setCalculatedMagnesium(Double v) { this.calculatedMagnesium = v != null ? v : 0.0; }

    public Double getCalculatedPotassium() { return calculatedPotassium != null ? calculatedPotassium : 0.0; }
    public void setCalculatedPotassium(Double v) { this.calculatedPotassium = v != null ? v : 0.0; }

    public Double getCalculatedZinc() { return calculatedZinc != null ? calculatedZinc : 0.0; }
    public void setCalculatedZinc(Double v) { this.calculatedZinc = v != null ? v : 0.0; }

    public Double getCalculatedSodium() { return calculatedSodium != null ? calculatedSodium : 0.0; }
    public void setCalculatedSodium(Double v) { this.calculatedSodium = v != null ? v : 0.0; }
}

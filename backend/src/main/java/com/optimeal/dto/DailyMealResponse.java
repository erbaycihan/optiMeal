package com.optimeal.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Ana ekran (Dashboard) için seçilen tarihteki tüm öğünleri, günlük toplam alınan besinleri, hedefleri, 12 mikro besin özetini ve su durumunu bir arada döndüren yanıt DTO sınıfıdır.
public class DailyMealResponse {

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate date;
    private List<MealGroupDto> meals = new ArrayList<>();
    private DailyTotalsDto totals = new DailyTotalsDto();
    private DailyTotalsDto targets = new DailyTotalsDto();
    private List<MicronutrientItemSummaryDto> micronutrients = new ArrayList<>();
    private WaterStatusDto water = new WaterStatusDto();
    private Boolean calorieBankingEnabled = false;
    private Integer effectiveTargetKcal;
    private Integer calorieBankingAdjustment = 0;

    public DailyMealResponse() {
    }

    public DailyMealResponse(LocalDate date, List<MealGroupDto> meals, DailyTotalsDto totals, DailyTotalsDto targets, WaterStatusDto water) {
        this.date = date;
        this.meals = meals;
        this.totals = totals;
        this.targets = targets;
        this.water = water;
    }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public List<MealGroupDto> getMeals() { return meals; }
    public void setMeals(List<MealGroupDto> meals) { this.meals = meals; }

    public DailyTotalsDto getTotals() { return totals; }
    public void setTotals(DailyTotalsDto totals) { this.totals = totals; }

    public DailyTotalsDto getTargets() { return targets; }
    public void setTargets(DailyTotalsDto targets) { this.targets = targets; }

    public List<MicronutrientItemSummaryDto> getMicronutrients() { return micronutrients; }
    public void setMicronutrients(List<MicronutrientItemSummaryDto> micronutrients) {
        this.micronutrients = micronutrients != null ? micronutrients : new ArrayList<>();
    }

    public WaterStatusDto getWater() { return water; }
    public void setWater(WaterStatusDto water) { this.water = water; }

    public Boolean getCalorieBankingEnabled() { return calorieBankingEnabled; }
    public void setCalorieBankingEnabled(Boolean calorieBankingEnabled) {
        this.calorieBankingEnabled = calorieBankingEnabled != null ? calorieBankingEnabled : false;
    }

    public Integer getEffectiveTargetKcal() { return effectiveTargetKcal; }
    public void setEffectiveTargetKcal(Integer effectiveTargetKcal) { this.effectiveTargetKcal = effectiveTargetKcal; }

    public Integer getCalorieBankingAdjustment() { return calorieBankingAdjustment; }
    public void setCalorieBankingAdjustment(Integer calorieBankingAdjustment) {
        this.calorieBankingAdjustment = calorieBankingAdjustment != null ? calorieBankingAdjustment : 0;
    }
}

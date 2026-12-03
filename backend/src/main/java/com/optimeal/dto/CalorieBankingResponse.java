package com.optimeal.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;

// Haftalık kalori bütçesi, biriken sapma, güvenlik tabanı (safetyFloor) ve otomatik telafi modu (Calorie Banking) hesaplamasını döndüren DTO sınıfıdır.
public class CalorieBankingResponse {

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate date;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate weekStart;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate weekEnd;

    private boolean enabled;
    private int baseTargetKcal;
    private int weeklyBudgetKcal;
    private int loggedDaysCount;
    private double accumulatedDeltaKcal;
    private int remainingDaysIncludingToday;
    private double rawAdjustmentKcal;
    private int appliedAdjustmentKcal;
    private int adjustedDailyTargetKcal;
    private int effectiveTargetKcal;
    private int safetyFloorKcal;
    private boolean safetyFloorApplied;
    private String previewMessage;

    // JSON serileştirme için parametresiz varsayılan yapıcı metottur.
    public CalorieBankingResponse() {
    }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public LocalDate getWeekStart() { return weekStart; }
    public void setWeekStart(LocalDate weekStart) { this.weekStart = weekStart; }

    public LocalDate getWeekEnd() { return weekEnd; }
    public void setWeekEnd(LocalDate weekEnd) { this.weekEnd = weekEnd; }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public int getBaseTargetKcal() { return baseTargetKcal; }
    public void setBaseTargetKcal(int baseTargetKcal) { this.baseTargetKcal = baseTargetKcal; }

    public int getWeeklyBudgetKcal() { return weeklyBudgetKcal; }
    public void setWeeklyBudgetKcal(int weeklyBudgetKcal) { this.weeklyBudgetKcal = weeklyBudgetKcal; }

    public int getLoggedDaysCount() { return loggedDaysCount; }
    public void setLoggedDaysCount(int loggedDaysCount) { this.loggedDaysCount = loggedDaysCount; }

    public double getAccumulatedDeltaKcal() { return accumulatedDeltaKcal; }
    public void setAccumulatedDeltaKcal(double accumulatedDeltaKcal) { this.accumulatedDeltaKcal = accumulatedDeltaKcal; }

    public int getRemainingDaysIncludingToday() { return remainingDaysIncludingToday; }
    public void setRemainingDaysIncludingToday(int remainingDaysIncludingToday) { this.remainingDaysIncludingToday = remainingDaysIncludingToday; }

    public double getRawAdjustmentKcal() { return rawAdjustmentKcal; }
    public void setRawAdjustmentKcal(double rawAdjustmentKcal) { this.rawAdjustmentKcal = rawAdjustmentKcal; }

    public int getAppliedAdjustmentKcal() { return appliedAdjustmentKcal; }
    public void setAppliedAdjustmentKcal(int appliedAdjustmentKcal) { this.appliedAdjustmentKcal = appliedAdjustmentKcal; }

    public int getAdjustedDailyTargetKcal() { return adjustedDailyTargetKcal; }
    public void setAdjustedDailyTargetKcal(int adjustedDailyTargetKcal) { this.adjustedDailyTargetKcal = adjustedDailyTargetKcal; }

    public int getEffectiveTargetKcal() { return effectiveTargetKcal; }
    public void setEffectiveTargetKcal(int effectiveTargetKcal) { this.effectiveTargetKcal = effectiveTargetKcal; }

    public int getSafetyFloorKcal() { return safetyFloorKcal; }
    public void setSafetyFloorKcal(int safetyFloorKcal) { this.safetyFloorKcal = safetyFloorKcal; }

    public boolean isSafetyFloorApplied() { return safetyFloorApplied; }
    public void setSafetyFloorApplied(boolean safetyFloorApplied) { this.safetyFloorApplied = safetyFloorApplied; }

    public String getPreviewMessage() { return previewMessage; }
    public void setPreviewMessage(String previewMessage) { this.previewMessage = previewMessage; }
}

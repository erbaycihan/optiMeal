package com.optimeal.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Pazartesi-Pazar takvim haftası beslenme analizi, özet ortalamalar ve kronolojik kilo eğrisini taşıyan yanıt DTO sınıfıdır.
public class WeeklyAnalyticsResponse {

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate startDate;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate endDate;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate weekStartDate;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate weekEndDate;
    @JsonProperty("isCurrentWeek")
    private boolean isCurrentWeek;

    private List<WeeklyDayMetricsDto> days = new ArrayList<>();
    private WeeklySummaryDto summary = new WeeklySummaryDto();
    private WeightTrendDto weightTrend = new WeightTrendDto();

    public static class WeeklyDayMetricsDto {
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
        private LocalDate date;
        private Double consumedKcal = 0.0;
        private Integer targetKcal = 2000;
        private Double protein = 0.0;
        private Double carbs = 0.0;
        private Double fat = 0.0;
        private Double fiber = 0.0;
        private Integer waterMl = 0;
        private Integer dailyScore = 0;
        private boolean targetMet = false;

        public WeeklyDayMetricsDto() {
        }

        public LocalDate getDate() { return date; }
        public void setDate(LocalDate date) { this.date = date; }

        public Double getConsumedKcal() { return consumedKcal; }
        public void setConsumedKcal(Double consumedKcal) { this.consumedKcal = consumedKcal; }

        public Integer getTargetKcal() { return targetKcal; }
        public void setTargetKcal(Integer targetKcal) { this.targetKcal = targetKcal; }

        public Double getProtein() { return protein; }
        public void setProtein(Double protein) { this.protein = protein; }

        public Double getCarbs() { return carbs; }
        public void setCarbs(Double carbs) { this.carbs = carbs; }

        public Double getFat() { return fat; }
        public void setFat(Double fat) { this.fat = fat; }

        public Double getFiber() { return fiber; }
        public void setFiber(Double fiber) { this.fiber = fiber; }

        public Integer getWaterMl() { return waterMl; }
        public void setWaterMl(Integer waterMl) { this.waterMl = waterMl; }

        public Integer getDailyScore() { return dailyScore; }
        public void setDailyScore(Integer dailyScore) { this.dailyScore = dailyScore; }

        public boolean isTargetMet() { return targetMet; }
        public void setTargetMet(boolean targetMet) { this.targetMet = targetMet; }
    }

    public static class WeeklySummaryDto {
        private Double avgKcal = 0.0;
        private Double avgProtein = 0.0;
        private Double avgCarbs = 0.0;
        private Double avgFat = 0.0;
        private Double avgWaterMl = 0.0;
        private Double avgScore = 0.0;
        private int activeDaysCount = 0;
        private int targetMetDaysCount = 0;
        private Double adherenceRatePercent = 0.0;

        public WeeklySummaryDto() {
        }

        public Double getAvgKcal() { return avgKcal; }
        public void setAvgKcal(Double avgKcal) { this.avgKcal = avgKcal; }

        public Double getAvgProtein() { return avgProtein; }
        public void setAvgProtein(Double avgProtein) { this.avgProtein = avgProtein; }

        public Double getAvgCarbs() { return avgCarbs; }
        public void setAvgCarbs(Double avgCarbs) { this.avgCarbs = avgCarbs; }

        public Double getAvgFat() { return avgFat; }
        public void setAvgFat(Double avgFat) { this.avgFat = avgFat; }

        public Double getAvgWaterMl() { return avgWaterMl; }
        public void setAvgWaterMl(Double avgWaterMl) { this.avgWaterMl = avgWaterMl; }

        public Double getAvgScore() { return avgScore; }
        public void setAvgScore(Double avgScore) { this.avgScore = avgScore; }

        public int getActiveDaysCount() { return activeDaysCount; }
        public void setActiveDaysCount(int activeDaysCount) { this.activeDaysCount = activeDaysCount; }

        public int getTargetMetDaysCount() { return targetMetDaysCount; }
        public void setTargetMetDaysCount(int targetMetDaysCount) { this.targetMetDaysCount = targetMetDaysCount; }

        public Double getAdherenceRatePercent() { return adherenceRatePercent; }
        public void setAdherenceRatePercent(Double adherenceRatePercent) { this.adherenceRatePercent = adherenceRatePercent; }
    }

    public static class WeightTrendDto {
        private List<WeightLogDto> logs = new ArrayList<>();
        private Double startWeightKg;
        private Double latestWeightKg;
        private Double totalChangeKg = 0.0;

        public WeightTrendDto() {
        }

        public List<WeightLogDto> getLogs() { return logs; }
        public void setLogs(List<WeightLogDto> logs) { this.logs = logs != null ? logs : new ArrayList<>(); }

        public Double getStartWeightKg() { return startWeightKg; }
        public void setStartWeightKg(Double startWeightKg) { this.startWeightKg = startWeightKg; }

        public Double getLatestWeightKg() { return latestWeightKg; }
        public void setLatestWeightKg(Double latestWeightKg) { this.latestWeightKg = latestWeightKg; }

        public Double getTotalChangeKg() { return totalChangeKg; }
        public void setTotalChangeKg(Double totalChangeKg) { this.totalChangeKg = totalChangeKg; }
    }

    public WeeklyAnalyticsResponse() {
    }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }

    public LocalDate getWeekStartDate() { return weekStartDate; }
    public void setWeekStartDate(LocalDate weekStartDate) { this.weekStartDate = weekStartDate; }

    public LocalDate getWeekEndDate() { return weekEndDate; }
    public void setWeekEndDate(LocalDate weekEndDate) { this.weekEndDate = weekEndDate; }

    @JsonProperty("isCurrentWeek")
    public boolean isCurrentWeek() { return isCurrentWeek; }
    @JsonProperty("isCurrentWeek")
    public void setCurrentWeek(boolean currentWeek) { isCurrentWeek = currentWeek; }

    public List<WeeklyDayMetricsDto> getDays() { return days; }
    public void setDays(List<WeeklyDayMetricsDto> days) { this.days = days != null ? days : new ArrayList<>(); }

    public WeeklySummaryDto getSummary() { return summary; }
    public void setSummary(WeeklySummaryDto summary) { this.summary = summary; }

    public WeightTrendDto getWeightTrend() { return weightTrend; }
    public void setWeightTrend(WeightTrendDto weightTrend) { this.weightTrend = weightTrend; }
}

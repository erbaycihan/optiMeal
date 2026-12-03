package com.optimeal.dto;

// Tek bir vitamin, mineral veya diyet lifi kaleminin tüketilen miktarını, günlük referans (RDA) hedefini ve karşılama yüzdesini taşıyan DTO sınıfıdır.
public class MicronutrientItemSummaryDto {

    private String code;
    private String label;
    private String unit;
    private String group;
    private Double amount = 0.0;
    private Double rdaTarget = 0.0;
    private Double rdaPercent = 0.0;
    private boolean upperLimit = false;

    public MicronutrientItemSummaryDto() {
    }

    public MicronutrientItemSummaryDto(String code,
                                       String label,
                                       String unit,
                                       String group,
                                       Double amount,
                                       Double rdaTarget,
                                       Double rdaPercent,
                                       boolean upperLimit) {
        this.code = code;
        this.label = label;
        this.unit = unit;
        this.group = group;
        this.amount = amount != null ? amount : 0.0;
        this.rdaTarget = rdaTarget != null ? rdaTarget : 0.0;
        this.rdaPercent = rdaPercent != null ? rdaPercent : 0.0;
        this.upperLimit = upperLimit;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public String getGroup() {
        return group;
    }

    public void setGroup(String group) {
        this.group = group;
    }

    public Double getAmount() {
        return amount;
    }

    public void setAmount(Double amount) {
        this.amount = amount != null ? amount : 0.0;
    }

    public Double getRdaTarget() {
        return rdaTarget;
    }

    public void setRdaTarget(Double rdaTarget) {
        this.rdaTarget = rdaTarget != null ? rdaTarget : 0.0;
    }

    public Double getRdaPercent() {
        return rdaPercent;
    }

    public void setRdaPercent(Double rdaPercent) {
        this.rdaPercent = rdaPercent != null ? rdaPercent : 0.0;
    }

    public boolean isUpperLimit() {
        return upperLimit;
    }

    public void setUpperLimit(boolean upperLimit) {
        this.upperLimit = upperLimit;
    }
}

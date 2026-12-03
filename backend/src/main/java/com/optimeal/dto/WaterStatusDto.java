package com.optimeal.dto;

// Kullanıcının günlük içtiği bardak sayısını, toplam mililitreyi, günlük su hedefini ve tamamlanma yüzdesini taşıyan DTO sınıfıdır.
public class WaterStatusDto {

    // Gün içinde içilen toplam su bardağı sayısıdır (1 bardak = 250 ml).
    private Integer glassCount = 0;
    // Gün içinde içilen toplam su miktarıdır (mililitre).
    private Integer currentMl = 0;
    // Kullanıcının günlük ulaşması gereken hedef su miktarıdır (mililitre).
    private Integer targetMl = 2500;
    // Günlük su hedefinin yüzde kaçının tamamlandığını gösteren orandır (0 - 100).
    private Double percentage = 0.0;

    // JSON serileştirme için parametresiz varsayılan yapıcı metottur.
    public WaterStatusDto() {
    }

    // Bardak sayısı, mevcut ml, hedef ml ve yüzde bilgileriyle yeni bir su durumu nesnesi oluşturan yapıcı metottur.
    public WaterStatusDto(Integer glassCount, Integer currentMl, Integer targetMl, Double percentage) {
        this.glassCount = glassCount;
        this.currentMl = currentMl;
        this.targetMl = targetMl;
        this.percentage = percentage;
    }

    // İçilen bardak sayısını döndürür.
    public Integer getGlassCount() {
        return glassCount;
    }

    // İçilen bardak sayısını günceller.
    public void setGlassCount(Integer glassCount) {
        this.glassCount = glassCount;
    }

    // Mevcut içilen su miktarını (ml) döndürür.
    public Integer getCurrentMl() {
        return currentMl;
    }

    // Mevcut içilen su miktarını (ml) günceller.
    public void setCurrentMl(Integer currentMl) {
        this.currentMl = currentMl;
    }

    // Günlük su hedefini (ml) döndürür.
    public Integer getTargetMl() {
        return targetMl;
    }

    // Günlük su hedefini (ml) günceller.
    public void setTargetMl(Integer targetMl) {
        this.targetMl = targetMl;
    }

    // Su hedefi tamamlanma yüzdesini döndürür.
    public Double getPercentage() {
        return percentage;
    }

    // Su hedefi tamamlanma yüzdesini günceller.
    public void setPercentage(Double percentage) {
        this.percentage = percentage;
    }
}

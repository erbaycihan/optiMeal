package com.optimeal.dto;

// Kullanıcının dinamik öğün kategorisini API yanıtlarında taşımak için kullanılan DTO sınıfıdır.
public class MealCategoryDto {

    // Öğün kategorisinin benzersiz veritabanı kimliğidir.
    private Long id;
    // Öğün kategorisinin görünen adıdır (Örn: "Kahvaltı", "Antrenman Sonrası").
    private String name;
    // Geriye dönük uyumluluk kodudur ("KAHVALTI", "OGLE", "AKSAM", "ARA_OGUN" veya "CUSTOM_<id>").
    private String legacyCode;
    // Öğünlerin ekranda gösterilme sırasıdır.
    private Integer displayOrder;
    // Kategorinin aktif (true) veya soft-delete ile arşivlenmiş (false) olma durumudur.
    private Boolean isActive;
    // Sistem tarafından varsayılan olarak oluşturulan ana kategorilerden biri olup olmadığını belirtir.
    private Boolean isDefault;

    // JSON serileştirme için parametresiz varsayılan yapıcı metottur.
    public MealCategoryDto() {
    }

    // Tüm alanlarla MealCategoryDto nesnesi oluşturan yapıcı metottur.
    public MealCategoryDto(Long id, String name, String legacyCode, Integer displayOrder, Boolean isActive, Boolean isDefault) {
        this.id = id;
        this.name = name;
        this.legacyCode = legacyCode;
        this.displayOrder = displayOrder;
        this.isActive = isActive;
        this.isDefault = isDefault;
    }

    // Kategori kimliğini döndürür.
    public Long getId() {
        return id;
    }

    // Kategori kimliğini günceller.
    public void setId(Long id) {
        this.id = id;
    }

    // Kategori adını döndürür.
    public String getName() {
        return name;
    }

    // Kategori adını günceller.
    public void setName(String name) {
        this.name = name;
    }

    // Geriye dönük uyumluluk kodunu döndürür.
    public String getLegacyCode() {
        return legacyCode;
    }

    // Geriye dönük uyumluluk kodunu günceller.
    public void setLegacyCode(String legacyCode) {
        this.legacyCode = legacyCode;
    }

    // Sıralama indeksini döndürür.
    public Integer getDisplayOrder() {
        return displayOrder;
    }

    // Sıralama indeksini günceller.
    public void setDisplayOrder(Integer displayOrder) {
        this.displayOrder = displayOrder;
    }

    // Aktiflik durumunu döndürür.
    public Boolean getIsActive() {
        return isActive;
    }

    // Aktiflik durumunu günceller.
    public void setIsActive(Boolean active) {
        isActive = active;
    }

    // Varsayılan kategori bayrağını döndürür.
    public Boolean getIsDefault() {
        return isDefault;
    }

    // Varsayılan kategori bayrağını günceller.
    public void setIsDefault(Boolean aDefault) {
        isDefault = aDefault;
    }
}

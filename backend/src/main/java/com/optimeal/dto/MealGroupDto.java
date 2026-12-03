package com.optimeal.dto;

import java.util.ArrayList;
import java.util.List;

// Tek bir öğün kartının (Örn: Kahvaltı veya kullanıcının özel öğünü) başlığını, kategori meta verilerini, içindeki besin listesini ve toplam makro değerlerini taşıyan DTO sınıfıdır.
public class MealGroupDto {

    // Öğün kaydının (MealLog) veritabanı kimliğidir (o gün besin yoksa null olabilir).
    private Long id;
    // Bağlı olduğu dinamik öğün kategorisinin (UserMealCategory) kimliğidir.
    private Long mealCategoryId;
    // Dinamik öğün kategorisinin görünen adıdır.
    private String categoryName;
    // Öğünün günlük ekrandaki sıralama indeksidir.
    private Integer displayOrder;
    // Kategorinin halen aktif olup olmadığını belirtir (geçmiş günde kaydı olup sonradan silinen kategorilerde false olur).
    private Boolean isActive = true;
    // Geriye dönük uyumluluk için öğün kodu (KAHVALTI, OGLE, AKSAM, ARA_OGUN veya özel kategoriler için CUSTOM_<id> / kategori adı).
    private String mealType;
    // Öğünün kullanıcı arayüzünde gösterilen Türkçe başlığıdır (categoryName ile senkronize).
    private String title;
    // Öğün içerisine eklenmiş besin kalemlerinin listesidir.
    private List<MealItemDto> items = new ArrayList<>();
    // Bu öğündeki besinlerin toplam kalori (kcal) değeridir.
    private Double totalKcal = 0.0;
    // Bu öğündeki besinlerin toplam protein (g) değeridir.
    private Double totalProtein = 0.0;
    // Bu öğündeki besinlerin toplam karbonhidrat (g) değeridir.
    private Double totalCarbs = 0.0;
    // Bu öğündeki besinlerin toplam yağ (g) değeridir.
    private Double totalFat = 0.0;
    // Bu öğündeki besinlerin toplam diyet lifi (g) değeridir.
    private Double totalFiber = 0.0;

    // JSON serileştirme için parametresiz varsayılan yapıcı metottur.
    public MealGroupDto() {
    }

    // Dinamik kategori bilgileri ve geriye dönük uyumlu mealType/title ile öğün grubu DTO nesnesi oluşturan yapıcı metottur.
    public MealGroupDto(Long mealCategoryId, String categoryName, Integer displayOrder, Boolean isActive, String mealType) {
        this.mealCategoryId = mealCategoryId;
        this.categoryName = categoryName;
        this.displayOrder = displayOrder;
        this.isActive = isActive != null ? isActive : true;
        this.mealType = mealType;
        this.title = categoryName;
    }

    // Öğün günlüğü (MealLog) kimliğini döndürür.
    public Long getId() {
        return id;
    }

    // Öğün günlüğü (MealLog) kimliğini günceller.
    public void setId(Long id) {
        this.id = id;
    }

    // Dinamik öğün kategorisi kimliğini döndürür.
    public Long getMealCategoryId() {
        return mealCategoryId;
    }

    // Dinamik öğün kategorisi kimliğini günceller.
    public void setMealCategoryId(Long mealCategoryId) {
        this.mealCategoryId = mealCategoryId;
    }

    // Dinamik öğün kategorisi adını döndürür.
    public String getCategoryName() {
        return categoryName;
    }

    // Dinamik öğün kategorisi adını günceller.
    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    // Görüntüleme sırasını döndürür.
    public Integer getDisplayOrder() {
        return displayOrder;
    }

    // Görüntüleme sırasını günceller.
    public void setDisplayOrder(Integer displayOrder) {
        this.displayOrder = displayOrder;
    }

    // Kategorinin aktiflik durumunu döndürür.
    public Boolean getIsActive() {
        return isActive;
    }

    // Kategorinin aktiflik durumunu günceller.
    public void setIsActive(Boolean active) {
        isActive = active;
    }

    // Geriye dönük uyumlu öğün tipini döndürür.
    public String getMealType() {
        return mealType;
    }

    // Geriye dönük uyumlu öğün tipini günceller.
    public void setMealType(String mealType) {
        this.mealType = mealType;
    }

    // Öğün başlığını döndürür.
    public String getTitle() {
        return title;
    }

    // Öğün başlığını günceller.
    public void setTitle(String title) {
        this.title = title;
    }

    // Öğün içindeki besin kalemlerini döndürür.
    public List<MealItemDto> getItems() {
        return items;
    }

    // Öğün içindeki besin kalemlerini günceller.
    public void setItems(List<MealItemDto> items) {
        this.items = items;
    }

    // Öğünün toplam kalorisini döndürür.
    public Double getTotalKcal() {
        return totalKcal;
    }

    // Öğünün toplam kalorisini günceller.
    public void setTotalKcal(Double totalKcal) {
        this.totalKcal = totalKcal;
    }

    // Öğünün toplam proteinini döndürür.
    public Double getTotalProtein() {
        return totalProtein;
    }

    // Öğünün toplam proteinini günceller.
    public void setTotalProtein(Double totalProtein) {
        this.totalProtein = totalProtein;
    }

    // Öğünün toplam karbonhidratını döndürür.
    public Double getTotalCarbs() {
        return totalCarbs;
    }

    // Öğünün toplam karbonhidratını günceller.
    public void setTotalCarbs(Double totalCarbs) {
        this.totalCarbs = totalCarbs;
    }

    // Öğünün toplam yağını döndürür.
    public Double getTotalFat() {
        return totalFat;
    }

    // Öğünün toplam yağını günceller.
    public void setTotalFat(Double totalFat) {
        this.totalFat = totalFat;
    }

    // Öğünün toplam lifini döndürür.
    public Double getTotalFiber() {
        return totalFiber;
    }

    // Öğünün toplam lifini günceller.
    public void setTotalFiber(Double totalFiber) {
        this.totalFiber = totalFiber;
    }
}

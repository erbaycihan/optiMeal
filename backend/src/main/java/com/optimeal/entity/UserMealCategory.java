package com.optimeal.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

// Kullanıcının kendine özel olarak yönetebildiği, sıralayabildiği ve yumuşak silme (soft delete) ile arşivleyebildiği öğün kategorilerini temsil eden JPA varlığıdır.
@Entity
@Table(name = "user_meal_categories")
public class UserMealCategory {

    // Öğün kategorisinin veritabanındaki benzersiz birincil anahtar (PK) kimliğidir.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Bu öğün kategorisinin sahibi olan kullanıcı (User) referansıdır.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnore
    private User user;

    // Öğün kategorisinin kullanıcıya gösterilen adıdır (Örn: "Kahvaltı", "Öğle Yemeği", "Antrenman Sonrası").
    @Column(nullable = false)
    private String name;

    // Geriye dönük uyumluluk için varsayılan 4 öğünde "KAHVALTI", "OGLE", "AKSAM", "ARA_OGUN", özel öğünlerde "CUSTOM_<id>" değerini taşır.
    @Column(nullable = true)
    private String legacyCode;

    // Öğünlerin günlük ekranda listeleneceği sıralama indeksidir (1, 2, 3...).
    @Column(nullable = false)
    private Integer displayOrder;

    // Yumuşak silme (Soft Delete) bayrağıdır; false olduğunda aktif listelerde görünmez ancak geçmiş öğün kayıtları korunur.
    @Column(nullable = false)
    private Boolean isActive = true;

    // Sistem tarafından kullanıcıya varsayılan olarak oluşturulan ana öğün kategorisi olup olmadığını belirtir.
    @Column(nullable = false)
    private Boolean isDefault = false;

    // JPA için parametresiz varsayılan yapıcı metottur.
    public UserMealCategory() {
    }

    // Kullanıcı, kategori adı, legacy kodu, sıra numarası, aktiflik ve varsayılan bayrağı ile kategori oluşturan yapıcı metottur.
    public UserMealCategory(User user, String name, String legacyCode, Integer displayOrder, Boolean isActive, Boolean isDefault) {
        this.user = user;
        this.name = name;
        this.legacyCode = legacyCode;
        this.displayOrder = displayOrder != null ? displayOrder : 1;
        this.isActive = isActive != null ? isActive : true;
        this.isDefault = isDefault != null ? isDefault : false;
    }

    // Öğün kategorisi kimliğini döndürür.
    public Long getId() {
        return id;
    }

    // Öğün kategorisi kimliğini günceller.
    public void setId(Long id) {
        this.id = id;
    }

    // Kategorinin ait olduğu kullanıcıyı döndürür.
    public User getUser() {
        return user;
    }

    // Kategorinin ait olduğu kullanıcıyı günceller.
    public void setUser(User user) {
        this.user = user;
    }

    // Öğün kategorisi adını döndürür.
    public String getName() {
        return name;
    }

    // Öğün kategorisi adını günceller.
    public void setName(String name) {
        this.name = name;
    }

    // Geriye dönük uyumluluk kodunu (legacyCode) döndürür.
    public String getLegacyCode() {
        return legacyCode;
    }

    // Geriye dönük uyumluluk kodunu (legacyCode) günceller.
    public void setLegacyCode(String legacyCode) {
        this.legacyCode = legacyCode;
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
        isActive = active != null ? active : true;
    }

    // Kategorinin varsayılan öğün olup olmadığını döndürür.
    public Boolean getIsDefault() {
        return isDefault;
    }

    // Kategorinin varsayılan öğün olma durumunu günceller.
    public void setIsDefault(Boolean aDefault) {
        isDefault = aDefault != null ? aDefault : false;
    }
}

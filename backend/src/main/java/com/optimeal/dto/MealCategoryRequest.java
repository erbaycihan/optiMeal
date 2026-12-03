package com.optimeal.dto;

import jakarta.validation.constraints.Size;

// Yeni dinamik öğün kategorisi oluşturma veya mevcut kategorinin adını/sırasını güncelleme isteklerinde kullanılan DTO sınıfıdır.
public class MealCategoryRequest {

    // Öğün kategorisinin görünen adıdır (Örn: "Antrenman Öncesi", "Gece Öğünü").
    @Size(max = 80, message = "Öğün kategori adı en fazla 80 karakter olabilir")
    private String name;

    // Öğünün listeleneceği isteğe bağlı sıralama indeksidir.
    private Integer displayOrder;

    // JSON serileştirme için parametresiz varsayılan yapıcı metottur.
    public MealCategoryRequest() {
    }

    // Ad ve sıra numarası ile istek nesnesi oluşturan yapıcı metottur.
    public MealCategoryRequest(String name, Integer displayOrder) {
        this.name = name;
        this.displayOrder = displayOrder;
    }

    // Kategori adını döndürür.
    public String getName() {
        return name;
    }

    // Kategori adını günceller.
    public void setName(String name) {
        this.name = name;
    }

    // Görüntüleme sırasını döndürür.
    public Integer getDisplayOrder() {
        return displayOrder;
    }

    // Görüntüleme sırasını günceller.
    public void setDisplayOrder(Integer displayOrder) {
        this.displayOrder = displayOrder;
    }
}

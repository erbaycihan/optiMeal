package com.optimeal.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotEmpty;

import java.util.ArrayList;
import java.util.List;

// Kullanıcının aktif öğün kategorilerini yeni görüntüleme sırasına göre toplu güncellemek için kullandığı istek DTO sınıfıdır.
public class ReorderMealCategoriesRequest {

    // Yeni sıralamayı belirleyen öğün kategorisi kimliklerinin (ID) sıralı listesidir.
    @NotEmpty(message = "Sıralanacak öğün kategori ID listesi boş olamaz")
    @JsonAlias({"ids", "mealCategoryIds", "order"})
    private List<Long> categoryIds = new ArrayList<>();

    // JSON serileştirme için parametresiz varsayılan yapıcı metottur.
    public ReorderMealCategoriesRequest() {
    }

    // Kategori ID listesi ile istek oluşturan yapıcı metottur.
    public ReorderMealCategoriesRequest(List<Long> categoryIds) {
        this.categoryIds = categoryIds != null ? categoryIds : new ArrayList<>();
    }

    // Sıralı kategori ID listesini döndürür.
    public List<Long> getCategoryIds() {
        return categoryIds;
    }

    // Sıralı kategori ID listesini günceller.
    public void setCategoryIds(List<Long> categoryIds) {
        this.categoryIds = categoryIds != null ? categoryIds : new ArrayList<>();
    }
}

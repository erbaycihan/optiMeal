package com.optimeal.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotEmpty;

import java.util.ArrayList;
import java.util.List;

// Yöneticinin katalog havuzundaki birden fazla besini tek seferde PUBLISHED durumuna geçirmek için kullandığı istek DTO sınıfıdır.
public class BatchPublishFoodsRequest {

    // Yayına alınacak besinlerin kimlik (ID) listesidir.
    @NotEmpty(message = "Yayına alınacak besin ID listesi boş olamaz")
    @JsonAlias({"ids"})
    private List<Long> foodIds = new ArrayList<>();

    // JSON serileştirme için parametresiz varsayılan yapıcı metottur.
    public BatchPublishFoodsRequest() {
    }

    // Besin ID listesiyle istek oluşturan yapıcı metottur.
    public BatchPublishFoodsRequest(List<Long> foodIds) {
        this.foodIds = foodIds != null ? foodIds : new ArrayList<>();
    }

    // Besin ID listesini döndürür.
    public List<Long> getFoodIds() {
        return foodIds;
    }

    // Besin ID listesini günceller.
    public void setFoodIds(List<Long> foodIds) {
        this.foodIds = foodIds != null ? foodIds : new ArrayList<>();
    }
}

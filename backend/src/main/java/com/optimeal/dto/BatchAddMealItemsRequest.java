package com.optimeal.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Çoklu seçim listesine (staging) eklenen birden fazla besini tek seferde ilgili öğüne kaydetmek için kullanılan istek DTO sınıfıdır.
public class BatchAddMealItemsRequest {

    // Besinlerin ekleneceği takvim tarihidir (yyyy-MM-dd formatında).
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate date;

    // Besinlerin ekleneceği dinamik öğün kategorisi kimliğidir (opsiyonel; gönderilirse önceliklidir).
    private Long mealCategoryId;

    // Geriye dönük uyumluluk için besinlerin ekleneceği öğün kodu veya adıdır (KAHVALTI, OGLE, AKSAM, ARA_OGUN vb.).
    @Schema(description = "Eski istemci uyumluluğu için öğün kodu (KAHVALTI, OGLE, AKSAM, ARA_OGUN) veya kategori adı", example = "KAHVALTI")
    private String mealType;

    // Öğüne topluca eklenecek besinlerin ve gramajlarının listesidir.
    private List<AddMealItemRequest> items = new ArrayList<>();

    // JSON serileştirme için parametresiz varsayılan yapıcı metottur.
    public BatchAddMealItemsRequest() {
    }

    // Öğün tarihini döndürür.
    public LocalDate getDate() {
        return date;
    }

    // Öğün tarihini günceller.
    public void setDate(LocalDate date) {
        this.date = date;
    }

    // Dinamik öğün kategorisi kimliğini döndürür.
    public Long getMealCategoryId() {
        return mealCategoryId;
    }

    // Dinamik öğün kategorisi kimliğini günceller.
    public void setMealCategoryId(Long mealCategoryId) {
        this.mealCategoryId = mealCategoryId;
    }

    // Öğün tipi kodunu döndürür.
    public String getMealType() {
        return mealType;
    }

    // Öğün tipi kodunu günceller.
    public void setMealType(String mealType) {
        this.mealType = mealType;
    }

    // Eklenecek besin kalemleri listesini döndürür.
    public List<AddMealItemRequest> getItems() {
        return items;
    }

    // Eklenecek besin kalemleri listesini günceller.
    public void setItems(List<AddMealItemRequest> items) {
        this.items = items != null ? items : new ArrayList<>();
    }
}

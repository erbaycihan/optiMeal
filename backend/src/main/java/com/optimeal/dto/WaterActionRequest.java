package com.optimeal.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

// Kullanıcının su sayacını güncellerken işlem yapılacak tarihi ve eklenecek/çıkarılacak mililitre miktarını taşıyan istek DTO sınıfıdır.
public class WaterActionRequest {

    // Su miktarının güncelleneceği takvim tarihidir (Gönderilmezse bugünün tarihi varsayılan olarak kullanılır).
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate date = LocalDate.now();

    // Eklenecek veya çıkarılacak su miktarıdır (Gönderilmezse varsayılan 1 bardak = 250 ml uygulanır).
    @JsonAlias({"amount", "ml"})
    private Integer amountMl = 250;

    // JSON serileştirme için parametresiz varsayılan yapıcı metottur.
    public WaterActionRequest() {
    }

    // Belirtilen tarih ile yeni bir su işlem isteği oluşturan yapıcı metottur.
    public WaterActionRequest(LocalDate date) {
        this.date = date != null ? date : LocalDate.now();
    }

    // İşlem tarihini döndürür.
    public LocalDate getDate() {
        return date != null ? date : LocalDate.now();
    }

    // İşlem tarihini günceller (Boş gönderilirse bugünün tarihi atanır).
    public void setDate(LocalDate date) {
        this.date = date != null ? date : LocalDate.now();
    }

    // İşlem yapılacak su miktarını (ml) döndürür; geçersiz veya boş ise 250 ml varsayılan değerini verir.
    public int getAmountMl() {
        return (amountMl != null && amountMl > 0) ? amountMl : 250;
    }

    // İşlem yapılacak su miktarını (ml) günceller.
    public void setAmountMl(Integer amountMl) {
        this.amountMl = (amountMl != null && amountMl > 0) ? amountMl : 250;
    }
}

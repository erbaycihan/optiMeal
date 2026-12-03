package com.optimeal.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

// Kullanıcının yeni bir kilo ölçümü eklemek için gönderdiği istek DTO sınıfıdır.
public class WeightLogRequest {

    // Kilogram (kg) cinsinden yeni kilo ölçümüdür.
    @NotNull(message = "Kilo değeri girilmelidir")
    @Positive(message = "Kilo değeri sıfırdan büyük olmalıdır")
    @JsonAlias({"weight", "currentWeight"})
    private Double weightKg;

    // Ölçüm tarihidir (boş bırakılırsa bugünün tarihi kullanılır).
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    @JsonAlias({"date"})
    private LocalDate recordedDate;

    // Ölçüme dair isteğe bağlı kullanıcı notudur.
    @Size(max = 500, message = "Not en fazla 500 karakter olabilir")
    private String note;

    // JSON serileştirme için parametresiz varsayılan yapıcı metottur.
    public WeightLogRequest() {
    }

    // Kilo değerini (kg) döndürür.
    public Double getWeightKg() {
        return weightKg;
    }

    // Kilo değerini (kg) günceller.
    public void setWeightKg(Double weightKg) {
        this.weightKg = weightKg;
    }

    // Ölçüm tarihini döndürür.
    public LocalDate getRecordedDate() {
        return recordedDate;
    }

    // Ölçüm tarihini günceller.
    public void setRecordedDate(LocalDate recordedDate) {
        this.recordedDate = recordedDate;
    }

    // Opsiyonel notu döndürür.
    public String getNote() {
        return note;
    }

    // Opsiyonel notu günceller.
    public void setNote(String note) {
        this.note = note;
    }
}

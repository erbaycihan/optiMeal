package com.optimeal.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;

// Kullanıcının tek bir tarihe ait kilo ölçüm kaydını API yanıtında taşımak için kullanılan DTO sınıfıdır.
public class WeightLogDto {

    // Kilo kaydının benzersiz kimliğidir.
    private Long id;
    // Kilogram (kg) cinsinden ölçülen ağırlık değeridir.
    private Double weightKg;
    // Ölçümün yapıldığı takvim tarihidir (yyyy-MM-dd).
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate recordedDate;
    // Kullanıcının ölçüme eklediği opsiyonel nottur.
    private String note;

    // JSON serileştirme için parametresiz varsayılan yapıcı metottur.
    public WeightLogDto() {
    }

    // Tüm alanlarla kilo kaydı DTO'su oluşturan yapıcı metottur.
    public WeightLogDto(Long id, Double weightKg, LocalDate recordedDate, String note) {
        this.id = id;
        this.weightKg = weightKg;
        this.recordedDate = recordedDate;
        this.note = note;
    }

    // Kilo kaydı kimliğini döndürür.
    public Long getId() {
        return id;
    }

    // Kilo kaydı kimliğini günceller.
    public void setId(Long id) {
        this.id = id;
    }

    // Ölçülen kilo değerini (kg) döndürür.
    public Double getWeightKg() {
        return weightKg;
    }

    // Ölçülen kilo değerini (kg) günceller.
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

    // Ölçüm notunu döndürür.
    public String getNote() {
        return note;
    }

    // Ölçüm notunu günceller.
    public void setNote(String note) {
        this.note = note;
    }
}

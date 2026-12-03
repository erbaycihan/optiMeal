package com.optimeal.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

// Haftalık kalori telafisi (Calorie Banking) modunu açıp kapatmak için gönderilen istek DTO sınıfıdır.
public class CalorieBankingToggleRequest {

    @NotNull(message = "enabled alanı (true/false) zorunludur")
    private Boolean enabled;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate date;

    // JSON serileştirme için parametresiz varsayılan yapıcı metottur.
    public CalorieBankingToggleRequest() {
    }

    public CalorieBankingToggleRequest(Boolean enabled) {
        this.enabled = enabled;
    }

    public Boolean getEnabled() { return enabled; }
    public void setEnabled(Boolean enabled) { this.enabled = enabled; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
}

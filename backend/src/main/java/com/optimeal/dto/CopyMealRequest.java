package com.optimeal.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

// Önceki günün (veya seçilen kaynak tarihin) öğün kayıtlarını hedef tarihe kopyalamak için kullanılan istek DTO sınıfıdır.
public class CopyMealRequest {

    // Kopyalanan besinlerin aktarılacağı hedef tarihtir (boş bırakılırsa bugün alınır).
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    @JsonAlias({"date"})
    private LocalDate targetDate;

    // Besinlerin kopyalanacağı kaynak tarihtir (boş bırakılırsa targetDate - 1 gün alınır).
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate sourceDate;

    // Yalnızca belirli bir dinamik öğün kategorisini kopyalamak için opsiyonel kategori kimliğidir.
    private Long mealCategoryId;

    // Eski istemcilerle uyumluluk için opsiyonel öğün tipi kodudur (KAHVALTI, OGLE, AKSAM, ARA_OGUN).
    private String mealType;

    // Aynı gün aynı öğüne arka arkaya kopyalama yapıldığında mevcut kalemlerin tekrar eklenmesini önleyen bayraktır (varsayılan: true).
    private Boolean skipDuplicates = true;

    // JSON serileştirme için parametresiz varsayılan yapıcı metottur.
    public CopyMealRequest() {
    }

    // Hedef tarihi döndürür.
    public LocalDate getTargetDate() {
        return targetDate;
    }

    // Hedef tarihi günceller.
    public void setTargetDate(LocalDate targetDate) {
        this.targetDate = targetDate;
    }

    // Kaynak tarihi döndürür.
    public LocalDate getSourceDate() {
        return sourceDate;
    }

    // Kaynak tarihi günceller.
    public void setSourceDate(LocalDate sourceDate) {
        this.sourceDate = sourceDate;
    }

    // Opsiyonel kategori kimliğini döndürür.
    public Long getMealCategoryId() {
        return mealCategoryId;
    }

    // Opsiyonel kategori kimliğini günceller.
    public void setMealCategoryId(Long mealCategoryId) {
        this.mealCategoryId = mealCategoryId;
    }

    // Opsiyonel eski öğün tipini döndürür.
    public String getMealType() {
        return mealType;
    }

    // Opsiyonel eski öğün tipini günceller.
    public void setMealType(String mealType) {
        this.mealType = mealType;
    }

    // Mükerrer kayıt atlama bayrağını döndürür.
    public Boolean getSkipDuplicates() {
        return skipDuplicates != null ? skipDuplicates : true;
    }

    // Mükerrer kayıt atlama bayrağını günceller.
    public void setSkipDuplicates(Boolean skipDuplicates) {
        this.skipDuplicates = skipDuplicates != null ? skipDuplicates : true;
    }
}

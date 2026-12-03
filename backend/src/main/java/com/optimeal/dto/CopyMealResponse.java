package com.optimeal.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Önceki günden öğün kopyalama işleminin sonucunu, kopyalanan ve atlanan kayıt istatistikleriyle birlikte döndüren yanıt DTO sınıfıdır.
public class CopyMealResponse {

    // İşlemin hatasız tamamlanıp tamamlanmadığını belirtir.
    private boolean success;
    // İşlem sonucunu kullanıcıya açıklayan okunabilir Türkçe mesajdır.
    private String message;
    // Kayıtların alındığı kaynak tarihtir.
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate sourceDate;
    // Kayıtların aktarıldığı hedef tarihtir.
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate targetDate;
    // Hedef güne yeni olarak kopyalanan toplam besin kalemi sayısıdır.
    private int copiedCount;
    // Hedef günde halihazırda mevcut olduğu için tekrar eklenmeyen kalem sayısıdır.
    private int skippedDuplicates;
    // Kaynak günde kaydı bulunup bugün silinmiş (isActive=false) olduğu için atlanan kategori sayısıdır.
    private int skippedInactiveCategories;
    // Hedef güne yeni eklenen besin kalemlerinin DTO listesidir.
    private List<MealItemDto> copiedItems = new ArrayList<>();

    // JSON serileştirme için parametresiz varsayılan yapıcı metottur.
    public CopyMealResponse() {
    }

    // İşlem başarı durumunu döndürür.
    public boolean isSuccess() {
        return success;
    }

    // İşlem başarı durumunu günceller.
    public void setSuccess(boolean success) {
        this.success = success;
    }

    // İşlem mesajını döndürür.
    public String getMessage() {
        return message;
    }

    // İşlem mesajını günceller.
    public void setMessage(String message) {
        this.message = message;
    }

    // Kaynak tarihi döndürür.
    public LocalDate getSourceDate() {
        return sourceDate;
    }

    // Kaynak tarihi günceller.
    public void setSourceDate(LocalDate sourceDate) {
        this.sourceDate = sourceDate;
    }

    // Hedef tarihi döndürür.
    public LocalDate getTargetDate() {
        return targetDate;
    }

    // Hedef tarihi günceller.
    public void setTargetDate(LocalDate targetDate) {
        this.targetDate = targetDate;
    }

    // Yeni kopyalanan besin kalemi sayısını döndürür.
    public int getCopiedCount() {
        return copiedCount;
    }

    // Yeni kopyalanan besin kalemi sayısını günceller.
    public void setCopiedCount(int copiedCount) {
        this.copiedCount = copiedCount;
    }

    // Mükerrer olduğu için atlanan kayıt sayısını döndürür.
    public int getSkippedDuplicates() {
        return skippedDuplicates;
    }

    // Mükerrer olduğu için atlanan kayıt sayısını günceller.
    public void setSkippedDuplicates(int skippedDuplicates) {
        this.skippedDuplicates = skippedDuplicates;
    }

    // Silinmiş/pasif olduğu için atlanan kategori sayısını döndürür.
    public int getSkippedInactiveCategories() {
        return skippedInactiveCategories;
    }

    // Silinmiş/pasif olduğu için atlanan kategori sayısını günceller.
    public void setSkippedInactiveCategories(int skippedInactiveCategories) {
        this.skippedInactiveCategories = skippedInactiveCategories;
    }

    // Yeni eklenen besin kalemlerini döndürür.
    public List<MealItemDto> getCopiedItems() {
        return copiedItems;
    }

    // Yeni eklenen besin kalemlerini günceller.
    public void setCopiedItems(List<MealItemDto> copiedItems) {
        this.copiedItems = copiedItems != null ? copiedItems : new ArrayList<>();
    }
}

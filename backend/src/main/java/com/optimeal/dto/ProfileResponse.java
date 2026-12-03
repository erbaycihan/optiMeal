package com.optimeal.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.optimeal.enums.*;
import java.time.LocalDate;
import java.util.Set;

// Kullanıcının kişisel bilgilerini, hesaplanan metabolizma (BMR/TDEE) değerlerini, makro hedeflerini ve tahmini hedef tarihini döndüren yanıt DTO sınıfıdır.
public class ProfileResponse {

    // Profil kaydının veritabanı kimliğidir.
    private Long id;
    // Kullanıcının veritabanı kimliğidir.
    private Long userId;
    // Kullanıcının adıdır.
    private String name;
    // Kullanıcının soyadıdır.
    private String surname;
    // Kullanıcının e-posta adresidir.
    private String email;
    // Kullanıcının biyolojik cinsiyetidir.
    private Gender gender;
    // Kullanıcının yaşıdır.
    private Integer age;
    // Kullanıcının boy uzunluğudur (cm).
    private Double height;
    // Kullanıcının mevcut kilosudur (kg).
    private Double currentWeight;
    // Kullanıcının hedef kilosudur (kg).
    private Double targetWeight;
    // Kullanıcının temel beslenme hedefidir.
    private Goal goal;
    // Kullanıcının hedefe ulaşma hızı tercihidir.
    private Pace pace;
    // Kullanıcının haftalık egzersiz sıklığıdır.
    private ActivityFrequency activityFrequency;
    // Kullanıcının egzersiz yoğunluğudur.
    private ActivityIntensity activityIntensity;
    // Kullanıcının fiziksel kondisyon seviyesidir.
    private ConditionLevel conditionLevel;

    // Hesaplanan günlük bazal metabolizma hızı (BMR) değeridir.
    private Double bmr;
    // Hesaplanan günlük toplam enerji harcaması (TDEE) değeridir.
    private Double tdee;
    // Hesaplanan günlük hedef kalori (kcal) miktarıdır.
    private Integer targetKcal;
    // Hesaplanan günlük hedef protein (g) miktarıdır.
    private Double targetProteinGrams;
    // Hesaplanan günlük hedef karbonhidrat (g) miktarıdır.
    private Double targetCarbsGrams;
    // Hesaplanan günlük hedef yağ (g) miktarıdır.
    private Double targetFatGrams;
    // Hesaplanan günlük hedef diyet lifi (g) miktarıdır.
    private Double targetFiberGrams;
    // Hesaplanan günlük su tüketim hedefidir (ml).
    private Integer dailyWaterTargetMl;
    // Hedef kiloya ulaşılması öngörülen tahmini takvim tarihidir (yyyy-MM-dd formatında).
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate estimatedTargetDate;
    // Hedef kiloya ulaşmak için kalan tahmini gün sayısıdır.
    private Long daysToTarget;
    // Hedef durumunu özetleyen kullanıcı dostu bilgilendirme mesajıdır.
    private String targetStatusMessage;

    // Kullanıcının tanımlı besin alerjileri kümesidir.
    private Set<String> allergies;
    // Kullanıcının tanımlı kronik rahatsızlıkları kümesidir.
    private Set<String> chronicConditions;

    // Haftalık kalori telafisi (Calorie Banking) özelliğinin aktif olup olmadığını belirtir.
    private Boolean calorieBankingEnabled = false;

    // JSON serileştirme için parametresiz varsayılan yapıcı metottur.
    public ProfileResponse() {
    }

    // Profil kimliğini döndürür.
    public Long getId() {
        return id;
    }

    // Profil kimliğini günceller.
    public void setId(Long id) {
        this.id = id;
    }

    // Kullanıcı kimliğini döndürür.
    public Long getUserId() {
        return userId;
    }

    // Kullanıcı kimliğini günceller.
    public void setUserId(Long userId) {
        this.userId = userId;
    }

    // Kullanıcının adını döndürür.
    public String getName() {
        return name;
    }

    // Kullanıcının adını günceller.
    public void setName(String name) {
        this.name = name;
    }

    // Kullanıcının soyadını döndürür.
    public String getSurname() {
        return surname;
    }

    // Kullanıcının soyadını günceller.
    public void setSurname(String surname) {
        this.surname = surname;
    }

    // Kullanıcının e-posta adresini döndürür.
    public String getEmail() {
        return email;
    }

    // Kullanıcının e-posta adresini günceller.
    public void setEmail(String email) {
        this.email = email;
    }

    // Biyolojik cinsiyeti döndürür.
    public Gender getGender() {
        return gender;
    }

    // Biyolojik cinsiyeti günceller.
    public void setGender(Gender gender) {
        this.gender = gender;
    }

    // Yaş bilgisini döndürür.
    public Integer getAge() {
        return age;
    }

    // Yaş bilgisini günceller.
    public void setAge(Integer age) {
        this.age = age;
    }

    // Boy uzunluğunu (cm) döndürür.
    public Double getHeight() {
        return height;
    }

    // Boy uzunluğunu (cm) günceller.
    public void setHeight(Double height) {
        this.height = height;
    }

    // Mevcut kiloyu (kg) döndürür.
    public Double getCurrentWeight() {
        return currentWeight;
    }

    // Mevcut kiloyu (kg) günceller.
    public void setCurrentWeight(Double currentWeight) {
        this.currentWeight = currentWeight;
    }

    // Hedef kiloyu (kg) döndürür.
    public Double getTargetWeight() {
        return targetWeight;
    }

    // Hedef kiloyu (kg) günceller.
    public void setTargetWeight(Double targetWeight) {
        this.targetWeight = targetWeight;
    }

    // Beslenme hedefini döndürür.
    public Goal getGoal() {
        return goal;
    }

    // Beslenme hedefini günceller.
    public void setGoal(Goal goal) {
        this.goal = goal;
    }

    // İlerleme hızını döndürür.
    public Pace getPace() {
        return pace;
    }

    // İlerleme hızını günceller.
    public void setPace(Pace pace) {
        this.pace = pace;
    }

    // Haftalık egzersiz sıklığını döndürür.
    public ActivityFrequency getActivityFrequency() {
        return activityFrequency;
    }

    // Haftalık egzersiz sıklığını günceller.
    public void setActivityFrequency(ActivityFrequency activityFrequency) {
        this.activityFrequency = activityFrequency;
    }

    // Egzersiz yoğunluğunu döndürür.
    public ActivityIntensity getActivityIntensity() {
        return activityIntensity;
    }

    // Egzersiz yoğunluğunu günceller.
    public void setActivityIntensity(ActivityIntensity activityIntensity) {
        this.activityIntensity = activityIntensity;
    }

    // Kondisyon seviyesini döndürür.
    public ConditionLevel getConditionLevel() {
        return conditionLevel;
    }

    // Kondisyon seviyesini günceller.
    public void setConditionLevel(ConditionLevel conditionLevel) {
        this.conditionLevel = conditionLevel;
    }

    // Bazal metabolizma hızını (BMR) döndürür.
    public Double getBmr() {
        return bmr;
    }

    // Bazal metabolizma hızını (BMR) günceller.
    public void setBmr(Double bmr) {
        this.bmr = bmr;
    }

    // Toplam günlük enerji harcamasını (TDEE) döndürür.
    public Double getTdee() {
        return tdee;
    }

    // Toplam günlük enerji harcamasını (TDEE) günceller.
    public void setTdee(Double tdee) {
        this.tdee = tdee;
    }

    // Günlük hedef kaloriyi döndürür.
    public Integer getTargetKcal() {
        return targetKcal;
    }

    // Günlük hedef kaloriyi günceller.
    public void setTargetKcal(Integer targetKcal) {
        this.targetKcal = targetKcal;
    }

    // Günlük hedef proteini (g) döndürür.
    public Double getTargetProteinGrams() {
        return targetProteinGrams;
    }

    // Günlük hedef proteini (g) günceller.
    public void setTargetProteinGrams(Double targetProteinGrams) {
        this.targetProteinGrams = targetProteinGrams;
    }

    // Günlük hedef karbonhidratı (g) döndürür.
    public Double getTargetCarbsGrams() {
        return targetCarbsGrams;
    }

    // Günlük hedef karbonhidratı (g) günceller.
    public void setTargetCarbsGrams(Double targetCarbsGrams) {
        this.targetCarbsGrams = targetCarbsGrams;
    }

    // Günlük hedef yağı (g) döndürür.
    public Double getTargetFatGrams() {
        return targetFatGrams;
    }

    // Günlük hedef yağı (g) günceller.
    public void setTargetFatGrams(Double targetFatGrams) {
        this.targetFatGrams = targetFatGrams;
    }

    // Günlük hedef lifi (g) döndürür.
    public Double getTargetFiberGrams() {
        return targetFiberGrams;
    }

    // Günlük hedef lifi (g) günceller.
    public void setTargetFiberGrams(Double targetFiberGrams) {
        this.targetFiberGrams = targetFiberGrams;
    }

    // Günlük su hedefini (ml) döndürür.
    public Integer getDailyWaterTargetMl() {
        return dailyWaterTargetMl;
    }

    // Günlük su hedefini (ml) günceller.
    public void setDailyWaterTargetMl(Integer dailyWaterTargetMl) {
        this.dailyWaterTargetMl = dailyWaterTargetMl;
    }

    // Tahmini hedef tarihini döndürür.
    public LocalDate getEstimatedTargetDate() {
        return estimatedTargetDate;
    }

    // Tahmini hedef tarihini günceller.
    public void setEstimatedTargetDate(LocalDate estimatedTargetDate) {
        this.estimatedTargetDate = estimatedTargetDate;
    }

    // Hedefe kalan gün sayısını döndürür.
    public Long getDaysToTarget() {
        return daysToTarget;
    }

    // Hedefe kalan gün sayısını günceller.
    public void setDaysToTarget(Long daysToTarget) {
        this.daysToTarget = daysToTarget;
    }

    // Hedef durum mesajını döndürür.
    public String getTargetStatusMessage() {
        return targetStatusMessage;
    }

    // Hedef durum mesajını günceller.
    public void setTargetStatusMessage(String targetStatusMessage) {
        this.targetStatusMessage = targetStatusMessage;
    }

    // Alerjiler kümesini döndürür.
    public Set<String> getAllergies() {
        return allergies;
    }

    // Alerjiler kümesini günceller.
    public void setAllergies(Set<String> allergies) {
        this.allergies = allergies;
    }

    // Kronik rahatsızlıklar kümesini döndürür.
    public Set<String> getChronicConditions() {
        return chronicConditions;
    }

    // Kronik rahatsızlıklar kümesini günceller.
    public void setChronicConditions(Set<String> chronicConditions) {
        this.chronicConditions = chronicConditions;
    }

    // Haftalık kalori telafisi (Calorie Banking) durumunu döndürür.
    public Boolean getCalorieBankingEnabled() {
        return calorieBankingEnabled;
    }

    // Haftalık kalori telafisi (Calorie Banking) durumunu günceller.
    public void setCalorieBankingEnabled(Boolean calorieBankingEnabled) {
        this.calorieBankingEnabled = calorieBankingEnabled != null ? calorieBankingEnabled : false;
    }
}

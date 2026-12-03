package com.optimeal.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.optimeal.enums.*;
import jakarta.persistence.*;
import java.time.LocalDate;

// Kullanıcının fiziksel ölçülerini, aktivite düzeyini ve hesaplanan günlük kalori/makro hedeflerini "user_profiles" tablosunda tutan JPA varlığıdır.
@Entity
@Table(name = "user_profiles")
public class UserProfile {

    // Profil kaydının veritabanındaki birincil anahtar (PK) kimliğidir.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Bu profilin ait olduğu kullanıcı (User) ile bire-bir ilişki referansıdır.
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    @JsonIgnore
    private User user;

    // Kullanıcının biyolojik cinsiyetidir (MALE veya FEMALE).
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Gender gender;

    // Kullanıcının yıl cinsinden yaşıdır.
    @Column(nullable = false)
    private Integer age;

    // Kullanıcının santimetre (cm) cinsinden boy uzunluğudur.
    @Column(nullable = false)
    private Double height;

    // Kullanıcının kilogram (kg) cinsinden mevcut ağırlığıdır.
    @Column(nullable = false)
    private Double currentWeight;

    // Kullanıcının kilogram (kg) cinsinden ulaşmak istediği hedef ağırlığıdır.
    @Column(nullable = false)
    private Double targetWeight;

    // Kullanıcının temel beslenme ve vücut hedefidir.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Goal goal;

    // Kullanıcının hedefe ulaşma hızı tercihidir (SLOW, BALANCED, AGGRESSIVE).
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Pace pace;

    // Kullanıcının haftalık egzersiz yapma sıklığıdır.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ActivityFrequency activityFrequency;

    // Kullanıcının yaptığı egzersizin yoğunluk seviyesidir.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ActivityIntensity activityIntensity;

    // Kullanıcının mevcut fiziksel kondisyon seviyesidir.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ConditionLevel conditionLevel;

    // Metabolizma analizi sonucunda hesaplanan günlük hedef kalori (kcal) miktarıdır.
    private Integer targetKcal;
    // Hesaplanan günlük hedef protein miktarıdır (gram).
    private Double targetProteinGrams;
    // Hesaplanan günlük hedef karbonhidrat miktarıdır (gram).
    private Double targetCarbsGrams;
    // Hesaplanan günlük hedef yağ miktarıdır (gram).
    private Double targetFatGrams;
    // Hesaplanan günlük hedef diyet lifi miktarıdır (gram).
    private Double targetFiberGrams;
    // Hesaplanan günlük hedef su tüketim miktarıdır (mililitre).
    private Integer dailyWaterTargetMl;
    // Hedef kiloya ulaşılması öngörülen tahmini takvim tarihidir.
    private LocalDate estimatedTargetDate;

    // Haftalık kalori telafisi (Calorie Banking) özelliğinin aktif olup olmadığını tutan bayraktır.
    @Column(nullable = false, columnDefinition = "boolean default false")
    private Boolean calorieBankingEnabled = false;

    // JPA için parametresiz varsayılan yapıcı metottur.
    public UserProfile() {
    }

    // Profil kimliğini döndürür.
    public Long getId() {
        return id;
    }

    // Profil kimliğini günceller.
    public void setId(Long id) {
        this.id = id;
    }

    // Profilin ait olduğu kullanıcıyı döndürür.
    public User getUser() {
        return user;
    }

    // Profilin ait olduğu kullanıcıyı günceller.
    public void setUser(User user) {
        this.user = user;
    }

    // Kullanıcının cinsiyetini döndürür.
    public Gender getGender() {
        return gender;
    }

    // Kullanıcının cinsiyetini günceller.
    public void setGender(Gender gender) {
        this.gender = gender;
    }

    // Kullanıcının yaşını döndürür.
    public Integer getAge() {
        return age;
    }

    // Kullanıcının yaşını günceller.
    public void setAge(Integer age) {
        this.age = age;
    }

    // Kullanıcının boyunu (cm) döndürür.
    public Double getHeight() {
        return height;
    }

    // Kullanıcının boyunu (cm) günceller.
    public void setHeight(Double height) {
        this.height = height;
    }

    // Kullanıcının mevcut kilosunu (kg) döndürür.
    public Double getCurrentWeight() {
        return currentWeight;
    }

    // Kullanıcının mevcut kilosunu (kg) günceller.
    public void setCurrentWeight(Double currentWeight) {
        this.currentWeight = currentWeight;
    }

    // Kullanıcının hedef kilosunu (kg) döndürür.
    public Double getTargetWeight() {
        return targetWeight;
    }

    // Kullanıcının hedef kilosunu (kg) günceller.
    public void setTargetWeight(Double targetWeight) {
        this.targetWeight = targetWeight;
    }

    // Kullanıcının hedefini döndürür.
    public Goal getGoal() {
        return goal;
    }

    // Kullanıcının hedefini günceller.
    public void setGoal(Goal goal) {
        this.goal = goal;
    }

    // Kullanıcının ilerleme hızını döndürür.
    public Pace getPace() {
        return pace;
    }

    // Kullanıcının ilerleme hızını günceller.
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

    // Tahmini hedefe ulaşma tarihini döndürür.
    public LocalDate getEstimatedTargetDate() {
        return estimatedTargetDate;
    }

    // Tahmini hedefe ulaşma tarihini günceller.
    public void setEstimatedTargetDate(LocalDate estimatedTargetDate) {
        this.estimatedTargetDate = estimatedTargetDate;
    }

    // Haftalık kalori telafisi (Calorie Banking) durumunu döndürür.
    public Boolean getCalorieBankingEnabled() {
        return calorieBankingEnabled != null ? calorieBankingEnabled : false;
    }

    // Haftalık kalori telafisi (Calorie Banking) durumunu günceller.
    public void setCalorieBankingEnabled(Boolean calorieBankingEnabled) {
        this.calorieBankingEnabled = calorieBankingEnabled != null ? calorieBankingEnabled : false;
    }
}

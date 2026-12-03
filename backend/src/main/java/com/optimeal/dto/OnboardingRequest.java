package com.optimeal.dto;

import com.optimeal.enums.*;
import jakarta.validation.constraints.NotNull;
import java.util.HashSet;
import java.util.Set;

// Onboarding sihirbazında kullanıcının girdiği vücut ölçüleri, hedef, hız, sağlık durumu ve aktivite bilgilerini taşıyan istek DTO sınıfıdır.
public class OnboardingRequest {

    // Kullanıcının seçtiği biyolojik cinsiyettir.
    @NotNull(message = "Cinsiyet seçilmelidir")
    private Gender gender;

    // Kullanıcının girdiği yaş bilgisidir.
    @NotNull(message = "Yaş girilmelidir")
    private Integer age;

    // Kullanıcının santimetre (cm) cinsinden boy uzunluğudur.
    @NotNull(message = "Boy bilgisi girilmelidir")
    private Double height;

    // Kullanıcının kilogram (kg) cinsinden mevcut ağırlığıdır.
    @NotNull(message = "Mevcut kilo girilmelidir")
    private Double currentWeight;

    // Kullanıcının kilogram (kg) cinsinden hedef ağırlığıdır.
    @NotNull(message = "Hedef kilo girilmelidir")
    private Double targetWeight;

    // Kullanıcının seçtiği temel beslenme hedefidir.
    @NotNull(message = "Hedef seçilmelidir")
    private Goal goal;

    // Kullanıcının hedefe ulaşma hızı tercihidir (Form koruma modunda opsiyoneldir).
    private Pace pace = Pace.BALANCED;

    // Kullanıcının haftalık egzersiz yapma sıklığıdır.
    @NotNull(message = "Aktivite sıklığı seçilmelidir")
    private ActivityFrequency activityFrequency;

    // Kullanıcının yaptığı egzersizin yoğunluk düzeyidir.
    @NotNull(message = "Aktivite yoğunluğu seçilmelidir")
    private ActivityIntensity activityIntensity;

    // Kullanıcının fiziksel kondisyon seviyesidir.
    @NotNull(message = "Kondisyon seviyesi seçilmelidir")
    private ConditionLevel conditionLevel;

    // Kullanıcının seçtiği besin alerjilerinin kümesidir.
    private Set<String> allergies = new HashSet<>();
    // Kullanıcının seçtiği kronik rahatsızlıkların kümesidir.
    private Set<String> chronicConditions = new HashSet<>();

    // Haftalık kalori telafisi (Calorie Banking) özelliğinin aktif edilip edilmediğini belirtir (opsiyonel).
    private Boolean calorieBankingEnabled;

    // JSON serileştirme için parametresiz varsayılan yapıcı metottur.
    public OnboardingRequest() {
    }

    // Cinsiyet bilgisini döndürür.
    public Gender getGender() {
        return gender;
    }

    // Cinsiyet bilgisini günceller.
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

    // Boy bilgisini (cm) döndürür.
    public Double getHeight() {
        return height;
    }

    // Boy bilgisini (cm) günceller.
    public void setHeight(Double height) {
        this.height = height;
    }

    // Mevcut kilo bilgisini (kg) döndürür.
    public Double getCurrentWeight() {
        return currentWeight;
    }

    // Mevcut kilo bilgisini (kg) günceller.
    public void setCurrentWeight(Double currentWeight) {
        this.currentWeight = currentWeight;
    }

    // Hedef kilo bilgisini (kg) döndürür.
    public Double getTargetWeight() {
        return targetWeight;
    }

    // Hedef kilo bilgisini (kg) günceller.
    public void setTargetWeight(Double targetWeight) {
        this.targetWeight = targetWeight;
    }

    // Temel hedefi döndürür.
    public Goal getGoal() {
        return goal;
    }

    // Temel hedefi günceller.
    public void setGoal(Goal goal) {
        this.goal = goal;
    }

    // Hedefe ulaşma hızını döndürür.
    public Pace getPace() {
        return pace;
    }

    // Hedefe ulaşma hızını günceller (Boş gönderilirse dengeli hız atanır).
    public void setPace(Pace pace) {
        this.pace = pace != null ? pace : Pace.BALANCED;
    }

    // Haftalık aktivite sıklığını döndürür.
    public ActivityFrequency getActivityFrequency() {
        return activityFrequency;
    }

    // Haftalık aktivite sıklığını günceller.
    public void setActivityFrequency(ActivityFrequency activityFrequency) {
        this.activityFrequency = activityFrequency;
    }

    // Aktivite yoğunluğunu döndürür.
    public ActivityIntensity getActivityIntensity() {
        return activityIntensity;
    }

    // Aktivite yoğunluğunu günceller.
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

    // Haftalık kalori telafisi (Calorie Banking) bayrağını döndürür.
    public Boolean getCalorieBankingEnabled() {
        return calorieBankingEnabled;
    }

    // Haftalık kalori telafisi (Calorie Banking) bayrağını günceller.
    public void setCalorieBankingEnabled(Boolean calorieBankingEnabled) {
        this.calorieBankingEnabled = calorieBankingEnabled;
    }
}

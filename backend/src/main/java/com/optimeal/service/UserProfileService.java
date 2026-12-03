package com.optimeal.service;

import com.optimeal.dto.OnboardingRequest;
import com.optimeal.dto.ProfileResponse;
import com.optimeal.dto.WeightLogDto;
import com.optimeal.dto.WeightLogRequest;
import com.optimeal.entity.User;
import com.optimeal.entity.UserHealthProfile;
import com.optimeal.entity.UserProfile;
import com.optimeal.entity.WeightLog;
import com.optimeal.enums.*;
import com.optimeal.repository.UserHealthProfileRepository;
import com.optimeal.repository.UserProfileRepository;
import com.optimeal.repository.WeightLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

// Kullanıcının bazal metabolizma hızını (BMR), toplam enerji harcamasını (TDEE), günlük makro hedeflerini ve hedefe ulaşma tarihini hesaplayan servis sınıfıdır.
@Service
public class UserProfileService {

    // Eksik profil verilerinde hesaplamaların kırılmaması için kullanılan güvenli varsayılan yaş değeridir.
    private static final int DEFAULT_AGE = 30;
    // Eksik profil verilerinde kullanılan güvenli varsayılan boy değeridir (cm).
    private static final double DEFAULT_HEIGHT = 170.0;
    // Eksik profil verilerinde kullanılan güvenli varsayılan kilo değeridir (kg).
    private static final double DEFAULT_WEIGHT = 70.0;

    // Kullanıcının fiziksel profilini ve hedeflerini saklayan repository bağımlılığıdır.
    private final UserProfileRepository userProfileRepository;
    // Kullanıcının alerji ve kronik rahatsızlıklarını saklayan repository bağımlılığıdır.
    private final UserHealthProfileRepository userHealthProfileRepository;
    // Kullanıcının tarih bazlı kilo geçmişini saklayan repository bağımlılığıdır.
    private final WeightLogRepository weightLogRepository;

    // Profil, sağlık profili ve kilo geçmişi repository bağımlılıklarını enjekte eden yapıcı metottur.
    public UserProfileService(UserProfileRepository userProfileRepository,
                              UserHealthProfileRepository userHealthProfileRepository,
                              WeightLogRepository weightLogRepository) {
        this.userProfileRepository = userProfileRepository;
        this.userHealthProfileRepository = userHealthProfileRepository;
        this.weightLogRepository = weightLogRepository;
    }

    // Kullanıcının onboarding verilerini alarak metabolizma ve makro hesaplamalarını yapar, profili kaydeder ve bugünün kilo kaydını otomatik oluşturur/günceller.
    @Transactional
    public ProfileResponse saveOnboarding(User user, OnboardingRequest request) {
        UserProfile profile = userProfileRepository.findByUserId(user.getId())
                .orElse(new UserProfile());
        profile.setUser(user);

        applyDataAndCalculate(profile, request);
        UserProfile savedProfile = userProfileRepository.save(profile);

        // Mevcut kilo girildiğinde veya güncellendiğinde bugünün tarihine ait WeightLog kaydını otomatik oluştur/güncelle.
        if (savedProfile.getCurrentWeight() != null && savedProfile.getCurrentWeight() > 0) {
            upsertWeightLog(user, savedProfile.getCurrentWeight(), LocalDate.now(), null);
        }

        UserHealthProfile healthProfile = userHealthProfileRepository.findByUserId(user.getId())
                .orElse(new UserHealthProfile());
        healthProfile.setUser(user);
        healthProfile.setAllergies(request.getAllergies() != null ? new HashSet<>(request.getAllergies()) : new HashSet<>());
        healthProfile.setChronicConditions(request.getChronicConditions() != null ? new HashSet<>(request.getChronicConditions()) : new HashSet<>());
        UserHealthProfile savedHealth = userHealthProfileRepository.save(healthProfile);

        return mapToResponse(user, savedProfile, savedHealth);
    }

    // Oturum açmış kullanıcının kayıtlı profilini, sağlık durumunu ve güncel metabolik hedeflerini getirir.
    @Transactional(readOnly = true)
    public ProfileResponse getProfile(User user) {
        UserProfile profile = userProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Kullanıcı profili bulunamadı. Lütfen profil adımlarını tamamlayın."));

        UserHealthProfile healthProfile = userHealthProfileRepository.findByUserId(user.getId())
                .orElse(new UserHealthProfile(user, new HashSet<>(), new HashSet<>()));

        return mapToResponse(user, profile, healthProfile);
    }

    // Kullanıcının güncellediği profil bilgilerine göre tüm kalori, makro ve hedef tarih hesaplamalarını yeniden çalıştırır.
    @Transactional
    public ProfileResponse updateProfile(User user, OnboardingRequest request) {
        return saveOnboarding(user, request);
    }

    // Kullanıcının kronolojik sıradaki (eskiden yeniye) tüm kilo geçmişi kayıtlarını döndürür.
    @Transactional(readOnly = true)
    public List<WeightLogDto> getWeightHistory(User user) {
        return weightLogRepository.findByUserIdOrderByRecordedDateAsc(user.getId())
                .stream()
                .map(w -> new WeightLogDto(w.getId(), w.getWeightKg(), w.getRecordedDate(), w.getNote()))
                .collect(Collectors.toList());
    }

    // Kullanıcının yeni bir kilo ölçümü kaydetmesini sağlar; aynı güne ait kayıt varsa günceller ve profildeki güncel kiloyu da senkronize eder.
    @Transactional
    public WeightLogDto recordWeightLog(User user, WeightLogRequest request) {
        if (request == null || request.getWeightKg() == null || request.getWeightKg() <= 0 || request.getWeightKg() > 400) {
            throw new IllegalArgumentException("Geçerli bir kilo değeri (0 - 400 kg) girilmelidir");
        }

        LocalDate recordedDate = request.getRecordedDate() != null ? request.getRecordedDate() : LocalDate.now();
        String note = request.getNote() != null ? request.getNote().trim() : null;
        if (note != null && note.isEmpty()) {
            note = null;
        }

        WeightLog saved = upsertWeightLog(user, round1(request.getWeightKg()), recordedDate, note);

        // Profil mevcutsa ve girilen ölçüm en güncel tarihe (veya bugüne) aitse profildeki currentWeight ve metabolik hedefleri güncelle.
        Optional<UserProfile> profileOpt = userProfileRepository.findByUserId(user.getId());
        if (profileOpt.isPresent()) {
            Optional<WeightLog> latestOpt = weightLogRepository.findTopByUserIdOrderByRecordedDateDesc(user.getId());
            boolean isLatestOrToday = latestOpt.isEmpty() || !recordedDate.isBefore(latestOpt.get().getRecordedDate());
            if (isLatestOrToday) {
                UserProfile profile = profileOpt.get();
                profile.setCurrentWeight(saved.getWeightKg());
                recalculateTargetsFromProfile(profile);
                userProfileRepository.save(profile);
            }
        }

        return new WeightLogDto(saved.getId(), saved.getWeightKg(), saved.getRecordedDate(), saved.getNote());
    }

    // Belirtilen kullanıcı ve tarih için WeightLog kaydını oluşturur veya mevcutsa ağırlık ve not bilgisini günceller.
    private WeightLog upsertWeightLog(User user, double weightKg, LocalDate date, String note) {
        WeightLog log = weightLogRepository.findByUserIdAndRecordedDate(user.getId(), date)
                .orElseGet(() -> new WeightLog(user, weightKg, date, note));
        log.setWeightKg(round1(weightKg));
        if (note != null) {
            log.setNote(note);
        }
        return weightLogRepository.save(log);
    }

    // Kullanıcının cinsiyet, kilo (kg), boy (cm) ve yaş bilgilerine göre günlük bazal metabolizma hızını (BMR) hesaplar.
    public double calculateBmr(Gender gender, double weight, double height, int age) {
        double base = (10.0 * weight) + (6.25 * height) - (5.0 * age);
        double bmr = (gender == Gender.FEMALE) ? base - 161.0 : base + 5.0;
        return Math.max(800.0, bmr);
    }

    // Kullanıcının egzersiz sıklığı, egzersiz yoğunluğu ve kondisyon seviyesine göre aktivite çarpanını (PAL: 1.20 - 2.00) hesaplar.
    public double calculatePalMultiplier(ActivityFrequency freq, ActivityIntensity intensity, ConditionLevel cond) {
        double freqBonus = switch (freq != null ? freq : ActivityFrequency.DAYS_1_2) {
            case NEVER -> 0.00;
            case DAYS_1_2 -> 0.15;
            case DAYS_3_5 -> 0.25;
            case DAYS_6_7 -> 0.35;
        };

        double intensityBonus = switch (intensity != null ? intensity : ActivityIntensity.LIGHT_WALK) {
            case LIGHT_WALK -> 0.05;
            case MODERATE_RUN -> 0.10;
            case ADVANCED_WEIGHT -> 0.15;
            case EXPERT_HYBRID -> 0.20;
        };

        double condBonus = switch (cond != null ? cond : ConditionLevel.BEGINNER) {
            case BEGINNER -> 0.00;
            case INTERMEDIATE -> 0.05;
            case ADVANCED -> 0.10;
            case EXPERT -> 0.15;
        };

        return Math.min(2.00, Math.max(1.20, 1.15 + freqBonus + intensityBonus + condBonus));
    }

    // Seçilen hedef (Kilo Verme, Kas Yapma, Form Koruma, Kilo Alma) ve hız tercihine göre günlük kalori farkını (açık/fazla) belirler.
    public double getDailyCalorieDelta(Goal goal, Pace pace) {
        Pace effectivePace = pace != null ? pace : Pace.BALANCED;
        return switch (goal != null ? goal : Goal.MAINTAIN_HEALTHY) {
            case LOSE_WEIGHT -> switch (effectivePace) {
                case SLOW -> -250.0;
                case BALANCED -> -500.0;
                case AGGRESSIVE -> -750.0;
            };
            case BUILD_MUSCLE_LOSE_FAT -> switch (effectivePace) {
                case SLOW -> -150.0;
                case BALANCED -> -250.0;
                case AGGRESSIVE -> -300.0;
            };
            case GAIN_WEIGHT -> switch (effectivePace) {
                case SLOW -> 200.0;
                case BALANCED -> 350.0;
                case AGGRESSIVE -> 500.0;
            };
            case MAINTAIN_HEALTHY -> 0.0;
        };
    }

    // BMR, TDEE, hedef kalori, makro/lif dağılımı, günlük su ihtiyacı ve 7700 kcal/kg enerji dengesine dayalı tahmini hedef tarihini hesaplar.
    public void applyDataAndCalculate(UserProfile profile, OnboardingRequest req) {
        Goal goal = req.getGoal() != null ? req.getGoal() : Goal.MAINTAIN_HEALTHY;
        Pace effectivePace = req.getPace() != null ? req.getPace() : Pace.BALANCED;
        Gender gender = req.getGender() != null ? req.getGender() : Gender.MALE;
        int age = safeAge(req.getAge());
        double height = safePositive(req.getHeight(), DEFAULT_HEIGHT);
        double currentWeight = safePositive(req.getCurrentWeight(), DEFAULT_WEIGHT);
        double targetWeight = goal == Goal.MAINTAIN_HEALTHY
                ? currentWeight
                : safePositive(req.getTargetWeight(), currentWeight);
        ActivityFrequency frequency = req.getActivityFrequency() != null ? req.getActivityFrequency() : ActivityFrequency.DAYS_1_2;
        ActivityIntensity intensity = req.getActivityIntensity() != null ? req.getActivityIntensity() : ActivityIntensity.LIGHT_WALK;
        ConditionLevel condition = req.getConditionLevel() != null ? req.getConditionLevel() : ConditionLevel.BEGINNER;

        profile.setGender(gender);
        profile.setAge(age);
        profile.setHeight(height);
        profile.setCurrentWeight(currentWeight);
        profile.setTargetWeight(targetWeight);
        profile.setGoal(goal);
        profile.setPace(effectivePace);
        profile.setActivityFrequency(frequency);
        profile.setActivityIntensity(intensity);
        profile.setConditionLevel(condition);
        if (req.getCalorieBankingEnabled() != null) {
            profile.setCalorieBankingEnabled(req.getCalorieBankingEnabled());
        } else if (profile.getCalorieBankingEnabled() == null) {
            profile.setCalorieBankingEnabled(false);
        }

        recalculateTargetsFromProfile(profile);
    }

    // Mevcut profil ölçü ve hedeflerine göre BMR, TDEE, kalori, makro, lif, su ve tahmini hedef tarihini yeniden hesaplar.
    private void recalculateTargetsFromProfile(UserProfile profile) {
        Gender gender = profile.getGender() != null ? profile.getGender() : Gender.MALE;
        int age = safeAge(profile.getAge());
        double height = safePositive(profile.getHeight(), DEFAULT_HEIGHT);
        double currentWeight = safePositive(profile.getCurrentWeight(), DEFAULT_WEIGHT);
        Goal goal = profile.getGoal() != null ? profile.getGoal() : Goal.MAINTAIN_HEALTHY;
        double targetWeight = goal == Goal.MAINTAIN_HEALTHY
                ? currentWeight
                : safePositive(profile.getTargetWeight(), currentWeight);
        Pace effectivePace = profile.getPace() != null ? profile.getPace() : Pace.BALANCED;
        ActivityFrequency frequency = profile.getActivityFrequency() != null ? profile.getActivityFrequency() : ActivityFrequency.DAYS_1_2;
        ActivityIntensity intensity = profile.getActivityIntensity() != null ? profile.getActivityIntensity() : ActivityIntensity.LIGHT_WALK;
        ConditionLevel condition = profile.getConditionLevel() != null ? profile.getConditionLevel() : ConditionLevel.BEGINNER;

        double bmr = calculateBmr(gender, currentWeight, height, age);
        double pal = calculatePalMultiplier(frequency, intensity, condition);
        double tdee = bmr * pal;

        double calorieDelta = getDailyCalorieDelta(goal, effectivePace);
        double targetKcalCalc = tdee + calorieDelta;

        double minKcal = (gender == Gender.FEMALE) ? 1200.0 : 1500.0;
        if (targetKcalCalc < minKcal) {
            targetKcalCalc = minKcal;
        }
        int targetKcal = (int) Math.round(targetKcalCalc);
        profile.setTargetKcal(targetKcal);

        double proteinPerKg = switch (goal) {
            case LOSE_WEIGHT, BUILD_MUSCLE_LOSE_FAT -> 2.0;
            case GAIN_WEIGHT -> 1.8;
            case MAINTAIN_HEALTHY -> 1.6;
        };
        double targetProtein = round1(currentWeight * proteinPerKg);
        double proteinCalories = targetProtein * 4.0;

        double targetFat = round1((targetKcal * 0.25) / 9.0);

        double remainingCarbCalories = Math.max(80.0, targetKcal - proteinCalories - (targetFat * 9.0));
        double targetCarbs = round1(remainingCarbCalories / 4.0);

        double rawFiber = (targetKcal / 1000.0) * 14.0;
        double targetFiber = round1(Math.min(45.0, Math.max(25.0, rawFiber)));

        profile.setTargetProteinGrams(targetProtein);
        profile.setTargetFatGrams(targetFat);
        profile.setTargetCarbsGrams(targetCarbs);
        profile.setTargetFiberGrams(targetFiber);

        profile.setEstimatedTargetDate(LocalDate.now().plusDays(calculateDaysToTarget(goal, effectivePace, currentWeight, targetWeight)));

        int activityExtraWater = switch (intensity) {
            case LIGHT_WALK -> 250;
            case MODERATE_RUN -> 400;
            case ADVANCED_WEIGHT -> 550;
            case EXPERT_HYBRID -> 750;
        };
        int waterTarget = (int) Math.round((currentWeight * 35.0) + activityExtraWater);
        profile.setDailyWaterTargetMl(Math.max(1500, Math.min(5000, waterTarget)));
    }

    // Kilo farkı ve günlük enerji açığı/fazlasına göre hedefe ulaşmak için gereken tahmini gün sayısını sıfıra bölme hatası olmadan hesaplar.
    public long calculateDaysToTarget(Goal goal, Pace pace, double currentWeight, double targetWeight) {
        double weightDiff = Math.abs(currentWeight - targetWeight);
        if (goal == null || goal == Goal.MAINTAIN_HEALTHY || weightDiff < 0.1) {
            return 0L;
        }
        double absDailyDiff = Math.abs(getDailyCalorieDelta(goal, pace));
        if (absDailyDiff < 150.0) {
            absDailyDiff = 250.0;
        }
        return Math.max(1L, Math.round((weightDiff * 7700.0) / absDailyDiff));
    }

    // Kullanıcı, fiziksel profil ve sağlık profili varlıklarını birleştirerek istemciye sunulacak ProfileResponse nesnesine dönüştürür.
    public ProfileResponse mapToResponse(User user, UserProfile profile, UserHealthProfile health) {
        Gender gender = profile.getGender() != null ? profile.getGender() : Gender.MALE;
        int age = safeAge(profile.getAge());
        double height = safePositive(profile.getHeight(), DEFAULT_HEIGHT);
        double currentWeight = safePositive(profile.getCurrentWeight(), DEFAULT_WEIGHT);
        double targetWeight = safePositive(profile.getTargetWeight(), currentWeight);

        ProfileResponse res = new ProfileResponse();
        res.setId(profile.getId());
        res.setUserId(user.getId());
        res.setName(user.getName());
        res.setSurname(user.getSurname());
        res.setEmail(user.getEmail());
        res.setGender(gender);
        res.setAge(age);
        res.setHeight(height);
        res.setCurrentWeight(currentWeight);
        res.setTargetWeight(targetWeight);
        res.setGoal(profile.getGoal());
        res.setPace(profile.getPace());
        res.setActivityFrequency(profile.getActivityFrequency());
        res.setActivityIntensity(profile.getActivityIntensity());
        res.setConditionLevel(profile.getConditionLevel());

        double bmr = calculateBmr(gender, currentWeight, height, age);
        res.setBmr(round1(bmr));

        double pal = calculatePalMultiplier(profile.getActivityFrequency(), profile.getActivityIntensity(), profile.getConditionLevel());
        res.setTdee(round1(bmr * pal));

        res.setTargetKcal(profile.getTargetKcal() != null ? profile.getTargetKcal() : (int) Math.round(bmr * pal));
        res.setTargetProteinGrams(profile.getTargetProteinGrams() != null ? profile.getTargetProteinGrams() : round1(currentWeight * 1.6));
        res.setTargetCarbsGrams(profile.getTargetCarbsGrams() != null ? profile.getTargetCarbsGrams() : 220.0);
        res.setTargetFatGrams(profile.getTargetFatGrams() != null ? profile.getTargetFatGrams() : 60.0);
        res.setTargetFiberGrams(profile.getTargetFiberGrams() != null ? profile.getTargetFiberGrams() : 28.0);
        res.setDailyWaterTargetMl(profile.getDailyWaterTargetMl() != null ? profile.getDailyWaterTargetMl() : 2500);

        long dynamicDays = calculateDaysToTarget(profile.getGoal(), profile.getPace(), currentWeight, targetWeight);
        if (dynamicDays == 0L) {
            res.setDaysToTarget(0L);
            res.setEstimatedTargetDate(LocalDate.now());
            res.setTargetStatusMessage("Hedef Kilodasınız");
        } else {
            LocalDate targetDate = profile.getEstimatedTargetDate();
            if (targetDate == null || !targetDate.isAfter(LocalDate.now())) {
                targetDate = LocalDate.now().plusDays(dynamicDays);
            }
            long daysBetween = ChronoUnit.DAYS.between(LocalDate.now(), targetDate);
            if (daysBetween <= 0) {
                daysBetween = dynamicDays;
                targetDate = LocalDate.now().plusDays(dynamicDays);
            }
            res.setDaysToTarget(daysBetween);
            res.setEstimatedTargetDate(targetDate);
            res.setTargetStatusMessage(daysBetween + " gün kaldı");
        }

        res.setAllergies(health != null && health.getAllergies() != null ? health.getAllergies() : new HashSet<>());
        res.setChronicConditions(health != null && health.getChronicConditions() != null ? health.getChronicConditions() : new HashSet<>());
        res.setCalorieBankingEnabled(profile.getCalorieBankingEnabled());

        return res;
    }

    // Boş veya pozitif olmayan ondalıklı değerler için güvenli varsayılan değeri döndüren yardımcı metottur.
    private double safePositive(Double value, double fallback) {
        return (value != null && value > 0 && !value.isNaN() && !value.isInfinite()) ? value : fallback;
    }

    // Boş veya geçersiz yaş değerleri için güvenli varsayılan yaşı döndüren yardımcı metottur.
    private int safeAge(Integer age) {
        return (age != null && age > 0) ? age : DEFAULT_AGE;
    }

    // Ondalıklı sayıları virgülden sonra tek basamağa yuvarlayan yardımcı metottur.
    private double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}

package com.optimeal.service;

import com.optimeal.dto.CalorieBankingResponse;
import com.optimeal.entity.MealItem;
import com.optimeal.entity.MealLog;
import com.optimeal.entity.User;
import com.optimeal.entity.UserProfile;
import com.optimeal.enums.Gender;
import com.optimeal.repository.MealLogRepository;
import com.optimeal.repository.UserProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

// Pazartesi-Pazar haftalık kalori bütçesini, yalnızca kayıt girilmiş günlerin sapmasını, ±%25 tavanını ve BMR/1200-1500 kcal güvenlik tabanını hesaplayan servistir.
@Service
public class CalorieBankingService {

    private static final int DEFAULT_BASE_TARGET_KCAL = 2000;
    private static final double MAX_DAILY_ADJUSTMENT_RATIO = 0.25;

    private final UserProfileRepository userProfileRepository;
    private final MealLogRepository mealLogRepository;
    private final UserProfileService userProfileService;

    public CalorieBankingService(UserProfileRepository userProfileRepository,
                                 MealLogRepository mealLogRepository,
                                 UserProfileService userProfileService) {
        this.userProfileRepository = userProfileRepository;
        this.mealLogRepository = mealLogRepository;
        this.userProfileService = userProfileService;
    }

    // Seçilen tarih (varsayılan bugün) için hafta bazlı tutarlı telafi günü çözümüyle Calorie Banking hesaplamasını üretir.
    @Transactional(readOnly = true)
    public CalorieBankingResponse calculateCalorieBanking(User user, LocalDate referenceDate) {
        LocalDate rawDate = referenceDate != null ? referenceDate : LocalDate.now();
        LocalDate weekStart = rawDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekEnd = weekStart.plusDays(6); // Pazar
        LocalDate today = LocalDate.now();

        LocalDate effectiveDate;
        if (weekStart.isAfter(today)) {
            // Gelecek hafta: girilmiş son günün ertesi (yoksa Pazartesi, Pazar doluysa Pazar) tek ortak referanstır.
            effectiveDate = resolveWeekReferenceDate(user, weekStart);
        } else if (!today.isBefore(weekStart) && !today.isAfter(weekEnd)) {
            // Mevcut hafta: henüz tamamlanmamış bugünün eksik kalorisini yarınlar için tasarruf sayma.
            effectiveDate = rawDate.isAfter(today) ? today : rawDate;
        } else {
            // Geçmiş hafta: seçilen tarihin kendi kümülatif hesabı korunur.
            effectiveDate = rawDate;
        }

        return calculateCumulativeAtDay(user, effectiveDate);
    }

    // Seçilen tarih için calculateCalorieBanking çağrısının takma adıdır.
    @Transactional(readOnly = true)
    public CalorieBankingResponse calculateForDate(User user, LocalDate requestedDate) {
        return calculateCalorieBanking(user, requestedDate);
    }

    // Verilen haftanın takvim durumuna göre (geçmiş / mevcut / gelecek) ortak Calorie Banking referans tarihini belirler.
    @Transactional(readOnly = true)
    public LocalDate resolveWeekReferenceDate(User user, LocalDate anyDateInWeek) {
        LocalDate base = anyDateInWeek != null ? anyDateInWeek : LocalDate.now();
        LocalDate weekStart = base.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekEnd = weekStart.plusDays(6);
        LocalDate today = LocalDate.now();

        if (!today.isBefore(weekStart) && !today.isAfter(weekEnd)) {
            return today;
        }
        if (weekStart.isAfter(today)) {
            LocalDate lastLoggedDay = null;
            if (user != null) {
                List<MealLog> weekLogs = mealLogRepository.findByUserIdAndDateBetween(user.getId(), weekStart, weekEnd);
                for (MealLog log : weekLogs) {
                    if (log.getItems() == null || log.getItems().isEmpty() || log.getDate() == null) {
                        continue;
                    }
                    if (lastLoggedDay == null || log.getDate().isAfter(lastLoggedDay)) {
                        lastLoggedDay = log.getDate();
                    }
                }
            }
            if (lastLoggedDay == null) {
                return weekStart;
            }
            return lastLoggedDay.isBefore(weekEnd) ? lastLoggedDay.plusDays(1) : weekEnd;
        }
        return weekEnd;
    }

    // Tam olarak belirtilen günün önceki kayıtlı günlerini [Pazartesi, exactDate - 1] baz alarak kümülatif telafi hesabını döndürür.
    @Transactional(readOnly = true)
    public CalorieBankingResponse calculateCumulativeAtDay(User user, LocalDate exactDate) {
        LocalDate effectiveDate = exactDate != null ? exactDate : LocalDate.now();
        LocalDate weekStart = effectiveDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekEnd = weekStart.plusDays(6); // Pazar

        Optional<UserProfile> profileOpt = user != null ? userProfileRepository.findByUserId(user.getId()) : Optional.empty();

        int baseTargetKcal = DEFAULT_BASE_TARGET_KCAL;
        boolean enabled = false;
        Gender gender = Gender.MALE;
        double bmr = 1600.0;

        if (profileOpt.isPresent()) {
            UserProfile profile = profileOpt.get();
            baseTargetKcal = profile.getTargetKcal() != null && profile.getTargetKcal() > 0
                    ? profile.getTargetKcal()
                    : DEFAULT_BASE_TARGET_KCAL;
            enabled = Boolean.TRUE.equals(profile.getCalorieBankingEnabled());
            gender = profile.getGender() != null ? profile.getGender() : Gender.MALE;
            double weight = profile.getCurrentWeight() != null && profile.getCurrentWeight() > 0 ? profile.getCurrentWeight() : 70.0;
            double height = profile.getHeight() != null && profile.getHeight() > 0 ? profile.getHeight() : 170.0;
            int age = profile.getAge() != null && profile.getAge() > 0 ? profile.getAge() : 30;
            bmr = userProfileService.calculateBmr(gender, weight, height, age);
        }

        int genderMinKcal = (gender == Gender.FEMALE) ? 1200 : 1500;
        int safetyFloorKcal = (int) Math.max(Math.round(bmr), genderMinKcal);

        // Haftanın referans günden önceki günlerindeki kayıtları tek sorguda çek.
        Map<LocalDate, Double> consumedByDay = new HashMap<>();
        if (user != null && effectiveDate.isAfter(weekStart)) {
            LocalDate priorEnd = effectiveDate.minusDays(1);
            List<MealLog> priorLogs = mealLogRepository.findByUserIdAndDateBetween(user.getId(), weekStart, priorEnd);
            for (MealLog log : priorLogs) {
                if (log.getItems() == null || log.getItems().isEmpty()) {
                    continue;
                }
                double logKcal = 0.0;
                for (MealItem item : log.getItems()) {
                    logKcal += item.getCalculatedKcal() != null ? item.getCalculatedKcal() : 0.0;
                }
                // Yalnızca gerçek besin kalemi girilmiş günleri dahil et; hiç kayıt girilmeyen boş günler asla 0 kcal açık olarak sayılmaz.
                consumedByDay.merge(log.getDate(), logKcal, Double::sum);
            }
        }

        int loggedDaysCount = consumedByDay.size();
        double accumulatedDeltaKcal = 0.0;
        for (Double dayKcal : consumedByDay.values()) {
            accumulatedDeltaKcal += (dayKcal - baseTargetKcal);
        }
        accumulatedDeltaKcal = round1(accumulatedDeltaKcal);

        int remainingDaysIncludingToday = (int) ChronoUnit.DAYS.between(effectiveDate, weekEnd) + 1;
        remainingDaysIncludingToday = Math.max(1, Math.min(7, remainingDaysIncludingToday));

        double rawAdjustmentKcal = loggedDaysCount > 0
                ? round1(-accumulatedDeltaKcal / remainingDaysIncludingToday)
                : 0.0;

        // Günlük düzeltme tavanı: ±%25 * baseTargetKcal
        double maxDailyDelta = baseTargetKcal * MAX_DAILY_ADJUSTMENT_RATIO;
        double clampedAdjustment = Math.max(-maxDailyDelta, Math.min(maxDailyDelta, rawAdjustmentKcal));
        int candidateDailyTarget = (int) Math.round(baseTargetKcal + clampedAdjustment);

        boolean safetyFloorApplied = false;
        int adjustedDailyTargetKcal = candidateDailyTarget;
        if (adjustedDailyTargetKcal < safetyFloorKcal) {
            adjustedDailyTargetKcal = safetyFloorKcal;
            safetyFloorApplied = true;
        }

        int appliedAdjustmentKcal = adjustedDailyTargetKcal - baseTargetKcal;
        int effectiveTargetKcal = enabled ? adjustedDailyTargetKcal : baseTargetKcal;

        CalorieBankingResponse response = new CalorieBankingResponse();
        response.setDate(effectiveDate);
        response.setWeekStart(weekStart);
        response.setWeekEnd(weekEnd);
        response.setEnabled(enabled);
        response.setBaseTargetKcal(baseTargetKcal);
        response.setWeeklyBudgetKcal(baseTargetKcal * 7);
        response.setLoggedDaysCount(loggedDaysCount);
        response.setAccumulatedDeltaKcal(accumulatedDeltaKcal);
        response.setRemainingDaysIncludingToday(remainingDaysIncludingToday);
        response.setRawAdjustmentKcal(rawAdjustmentKcal);
        response.setAppliedAdjustmentKcal(appliedAdjustmentKcal);
        response.setAdjustedDailyTargetKcal(adjustedDailyTargetKcal);
        response.setEffectiveTargetKcal(effectiveTargetKcal);
        response.setSafetyFloorKcal(safetyFloorKcal);
        response.setSafetyFloorApplied(safetyFloorApplied);
        response.setPreviewMessage(buildPreviewMessage(
                enabled, loggedDaysCount, accumulatedDeltaKcal, remainingDaysIncludingToday,
                appliedAdjustmentKcal, adjustedDailyTargetKcal, baseTargetKcal, safetyFloorApplied, safetyFloorKcal
        ));

        return response;
    }

    // Kullanıcının haftalık kalori telafisi (calorieBankingEnabled) tercihini günceller ve haftanın ortak referans tarihine göre bütçe hesaplamasını döndürür.
    @Transactional
    public CalorieBankingResponse toggleCalorieBanking(User user, boolean enabled, LocalDate date) {
        UserProfile profile = userProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Profil bulunamadı. Telafi modunu açmadan önce profil adımlarını tamamlayın."
                ));
        profile.setCalorieBankingEnabled(enabled);
        userProfileRepository.save(profile);
        LocalDate refDate = resolveWeekReferenceDate(user, date);
        return calculateCumulativeAtDay(user, refDate);
    }

    private String buildPreviewMessage(boolean enabled,
                                       int loggedDaysCount,
                                       double accumulatedDeltaKcal,
                                       int remainingDays,
                                       int appliedAdjustment,
                                       int adjustedTarget,
                                       int baseTarget,
                                       boolean safetyFloorApplied,
                                       int safetyFloor) {
        if (loggedDaysCount == 0 || Math.abs(accumulatedDeltaKcal) < 15.0) {
            if (enabled) {
                return "Haftalık telafi modu aktif. Önceki günlerde anlamlı kalori sapması bulunmadığı için günlük hedefiniz "
                        + baseTarget + " kcal olarak devam ediyor.";
            }
            return "Haftanın önceki günlerinde dengelenecek belirgin bir kalori sapması yok. Günlük baz hedefiniz " + baseTarget + " kcal.";
        }

        long absDelta = Math.round(Math.abs(accumulatedDeltaKcal));
        String deltaText = accumulatedDeltaKcal > 0
                ? "+" + absDelta + " kcal fazlanız"
                : "-" + absDelta + " kcal tasarrufunuz";
        String adjSign = appliedAdjustment >= 0 ? "+" : "";

        StringBuilder sb = new StringBuilder();
        sb.append("Haftanın kayıtlı önceki ").append(loggedDaysCount).append(" gününde toplam ")
                .append(deltaText).append(" bulunuyor. ");

        if (enabled) {
            sb.append("Telafi modu kalan ").append(remainingDays).append(" gün için günlük hedefinizi ")
                    .append(adjSign).append(appliedAdjustment).append(" kcal dengeleyerek ")
                    .append(adjustedTarget).append(" kcal olarak ayarlıyor.");
        } else {
            sb.append("Telafi modunu açarsanız kalan ").append(remainingDays).append(" gün için günlük hedefiniz ")
                    .append(adjSign).append(appliedAdjustment).append(" kcal dengelenerek ")
                    .append(adjustedTarget).append(" kcal olarak önerilir.");
        }

        if (safetyFloorApplied) {
            sb.append(" (Sağlıklı alt sınır olan ").append(safetyFloor).append(" kcal güvenlik tabanı korundu.)");
        }
        return sb.toString();
    }

    private double round1(double val) {
        return Math.round(val * 10.0) / 10.0;
    }
}

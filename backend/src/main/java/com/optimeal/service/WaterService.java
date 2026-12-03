package com.optimeal.service;

import com.optimeal.dto.WaterStatusDto;
import com.optimeal.entity.User;
import com.optimeal.entity.WaterLog;
import com.optimeal.repository.WaterLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

// Kullanıcının günlük su tüketimini bardak bazında (1 bardak = 250 ml) artırma, azaltma ve hedef yüzdesini hesaplama işlemlerini yürüten servistir.
@Service
public class WaterService {

    // Su tüketim kayıtlarını veritabanında sorgulayan ve güncelleyen repository bağımlılığıdır.
    private final WaterLogRepository waterLogRepository;

    // Su kayıtları repository bağımlılığını enjekte eden yapıcı metottur.
    public WaterService(WaterLogRepository waterLogRepository) {
        this.waterLogRepository = waterLogRepository;
    }

    // Kullanıcının seçilen tarihteki su tüketimine 1 bardak (+250 ml) ekler ve güncel su durumunu döndürür.
    @Transactional
    public WaterStatusDto addGlass(User user, LocalDate date, int targetMl) {
        return addWater(user, date, 250, targetMl);
    }

    // Kullanıcının seçilen tarihteki su tüketimine belirtilen mililitre kadar su ekler ve güncel su durumunu döndürür.
    @Transactional
    public WaterStatusDto addWater(User user, LocalDate date, int amountMl, int targetMl) {
        LocalDate effectiveDate = date != null ? date : LocalDate.now();
        int stepMl = amountMl > 0 ? amountMl : 250;
        WaterLog waterLog = waterLogRepository.findByUserIdAndDate(user.getId(), effectiveDate)
                .orElseGet(() -> new WaterLog(user, effectiveDate, 0));

        waterLog.setCurrentMl(waterLog.getCurrentMl() + stepMl);
        WaterLog saved = waterLogRepository.save(waterLog);

        return mapToDto(saved, targetMl);
    }

    // Kullanıcının seçilen tarihteki su tüketiminden sıfırın altına düşmeyecek şekilde 1 bardak (-250 ml) çıkarır ve güncel durumu döndürür.
    @Transactional
    public WaterStatusDto removeGlass(User user, LocalDate date, int targetMl) {
        return removeWater(user, date, 250, targetMl);
    }

    // Kullanıcının seçilen tarihteki su tüketiminden sıfırın altına düşmeyecek şekilde belirtilen mililitre kadar su çıkarır ve güncel durumu döndürür.
    @Transactional
    public WaterStatusDto removeWater(User user, LocalDate date, int amountMl, int targetMl) {
        LocalDate effectiveDate = date != null ? date : LocalDate.now();
        int stepMl = amountMl > 0 ? amountMl : 250;
        WaterLog waterLog = waterLogRepository.findByUserIdAndDate(user.getId(), effectiveDate)
                .orElseGet(() -> new WaterLog(user, effectiveDate, 0));

        waterLog.setCurrentMl(Math.max(0, waterLog.getCurrentMl() - stepMl));
        WaterLog saved = waterLogRepository.save(waterLog);

        return mapToDto(saved, targetMl);
    }

    // Kullanıcının seçilen tarihteki mevcut su tüketim miktarını ve hedef karşılama yüzdesini getirir.
    @Transactional(readOnly = true)
    public WaterStatusDto getWaterStatus(User user, LocalDate date, int targetMl) {
        LocalDate effectiveDate = date != null ? date : LocalDate.now();
        WaterLog waterLog = waterLogRepository.findByUserIdAndDate(user.getId(), effectiveDate)
                .orElse(new WaterLog(user, effectiveDate, 0));

        return mapToDto(waterLog, targetMl);
    }

    // WaterLog veritabanı varlığını mililitre ve hedef tamamlanma yüzdesini hesaplayarak WaterStatusDto nesnesine dönüştürür.
    private WaterStatusDto mapToDto(WaterLog log, int targetMl) {
        int currentMl = log.getCurrentMl();
        double pct = targetMl > 0 ? (currentMl * 100.0) / targetMl : 0.0;
        return new WaterStatusDto(
                log.getGlassCount(),
                currentMl,
                targetMl,
                Math.round(pct * 10.0) / 10.0
        );
    }
}

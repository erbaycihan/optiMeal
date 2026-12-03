package com.optimeal.repository;

import com.optimeal.entity.WaterLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

// Kullanıcının günlük su tüketim kayıtlarını (WaterLog) veritabanında sorgulayan JPA repository arayüzüdür.
@Repository
public interface WaterLogRepository extends JpaRepository<WaterLog, Long> {

    // Kullanıcının belirli bir tarihteki su tüketim kaydını veritabanından getirir.
    Optional<WaterLog> findByUserIdAndDate(Long userId, LocalDate date);

    // Kullanıcının iki tarih arasındaki (başlangıç ve bitiş dahil) tüm su tüketim kayıtlarını getirir.
    List<WaterLog> findByUserIdAndDateBetween(Long userId, LocalDate startDate, LocalDate endDate);
}

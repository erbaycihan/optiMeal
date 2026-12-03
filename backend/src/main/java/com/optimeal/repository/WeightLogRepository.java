package com.optimeal.repository;

import com.optimeal.entity.WeightLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

// Kullanıcının tarih bazlı kilo geçmişini (WeightLog) sorgulayan JPA repository arayüzüdür.
@Repository
public interface WeightLogRepository extends JpaRepository<WeightLog, Long> {

    // Kullanıcının tüm kilo kayıtlarını kronolojik sırayla (eskiden yeniye) döndürür.
    List<WeightLog> findByUserIdOrderByRecordedDateAsc(Long userId);

    // Kullanıcının belirli bir tarihteki kilo kaydını bulur.
    Optional<WeightLog> findByUserIdAndRecordedDate(Long userId, LocalDate recordedDate);

    // Kullanıcının en güncel tarihli kilo kaydını döndürür.
    Optional<WeightLog> findTopByUserIdOrderByRecordedDateDesc(Long userId);
}

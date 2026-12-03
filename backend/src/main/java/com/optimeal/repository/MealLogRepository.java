package com.optimeal.repository;

import com.optimeal.entity.MealLog;
import com.optimeal.enums.MealType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

// Kullanıcının günlük öğün kayıtlarını (MealLog) tarih, öğün tipi ve dinamik kategori kimliğine göre sorgulayan JPA repository arayüzüdür.
@Repository
public interface MealLogRepository extends JpaRepository<MealLog, Long> {

    // Belirli bir kullanıcının seçilen tarihteki tüm öğün kayıtlarını döndürür.
    List<MealLog> findByUserIdAndDate(Long userId, LocalDate date);

    // Belirli bir kullanıcının iki tarih arasındaki (başlangıç ve bitiş dahil) tüm öğün kayıtlarını döndürür.
    List<MealLog> findByUserIdAndDateBetween(Long userId, LocalDate startDate, LocalDate endDate);

    // Belirli bir kullanıcının seçilen tarih ve dinamik öğün kategorisindeki tekil öğün kaydını bulur.
    Optional<MealLog> findByUserIdAndDateAndMealCategoryId(Long userId, LocalDate date, Long mealCategoryId);

    // Belirli bir kullanıcının seçilen tarih ve eski öğün tipindeki (Örn: KAHVALTI) tekil öğün kaydını bulur.
    Optional<MealLog> findByUserIdAndDateAndMealType(Long userId, LocalDate date, MealType mealType);

    // Henüz dinamik bir öğün kategorisine bağlanmamış eski öğün kayıtlarını bulur (geçiş/migration desteği).
    List<MealLog> findByMealCategoryIsNull();
}

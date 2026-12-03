package com.optimeal.repository;

import com.optimeal.entity.MealItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

// Öğün içerisine eklenen besin kalemlerinin (MealItem) veritabanı CRUD işlemlerini yöneten JPA repository arayüzüdür.
@Repository
public interface MealItemRepository extends JpaRepository<MealItem, Long> {

    // Belirli bir öğün günlüğüne (mealLogId) ait tüm besin kalemlerini listeler.
    List<MealItem> findByMealLogId(Long mealLogId);
}

package com.optimeal.repository;

import com.optimeal.entity.Food;
import com.optimeal.enums.FoodStatus;
import com.optimeal.enums.MealType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

// Besin (Food) tablosu üzerinde PUBLISHED/CATALOG ayrımıyla arama, kategori filtreleme ve öğün bazlı öneri sorgularını yürüten JPA veri erişim arayüzüdür.
@Repository
public interface FoodRepository extends JpaRepository<Food, Long> {

    // Besin adı veya kategori adında büyük/küçük harf duyarsız metin araması yapan özel JPQL sorgusudur (tüm durumlar).
    @Query("SELECT f FROM Food f WHERE LOWER(f.name) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(f.category) LIKE LOWER(CONCAT('%', :query, '%')) ORDER BY f.id ASC")
    List<Food> searchByNameOrCategory(@Param("query") String query);

    // Belirli yayın durumundaki (Örn: PUBLISHED) besinler arasında isim veya kategori araması yapar.
    @Query("SELECT f FROM Food f WHERE f.status = :status AND (LOWER(f.name) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(f.category) LIKE LOWER(CONCAT('%', :query, '%'))) ORDER BY f.id ASC")
    List<Food> searchByStatusAndNameOrCategory(@Param("status") FoodStatus status, @Param("query") String query);

    // Belirli yayın durumundaki tüm besinleri kimlik sırasına göre getirir.
    List<Food> findByStatusOrderByIdAsc(FoodStatus status);

    // Belirli yayın durumundaki ilk 20 besini kimlik sırasına göre getirir.
    List<Food> findTop20ByStatusOrderByIdAsc(FoodStatus status);

    // Belirli yayın durumundaki ilk 50 besini kimlik sırasına göre getirir.
    List<Food> findTop50ByStatusOrderByIdAsc(FoodStatus status);

    // Belirli kimlik ve yayın durumuna sahip tekil besini bulur.
    Optional<Food> findByIdAndStatus(Long id, FoodStatus status);

    // Belirli yayın durumundaki ve seçilen öğün tipine uygun besinleri döndürür.
    @Query("SELECT DISTINCT f FROM Food f JOIN f.recommendedMeals rm WHERE f.status = :status AND rm = :mealType ORDER BY f.id ASC")
    List<Food> findByStatusAndRecommendedMealType(@Param("status") FoodStatus status, @Param("mealType") MealType mealType);

    // Yönetici ekranı için durum, kategori ve arama metnine göre sayfalı filtreleme yapan sorgudur.
    @Query("SELECT f FROM Food f WHERE " +
            "(:status IS NULL OR f.status = :status) AND " +
            "(:category IS NULL OR LOWER(f.category) LIKE LOWER(CONCAT('%', :category, '%'))) AND " +
            "(:query IS NULL OR LOWER(f.name) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(f.category) LIKE LOWER(CONCAT('%', :query, '%'))) " +
            "ORDER BY f.id ASC")
    Page<Food> searchAdminFoods(
            @Param("status") FoodStatus status,
            @Param("category") String category,
            @Param("query") String query,
            Pageable pageable
    );

    // Belirli yayın durumundaki toplam besin sayısını döndürür.
    long countByStatus(FoodStatus status);

    // Veritabanındaki tüm besin isimlerini mükerrer kontrolü için tek sorguda getirir.
    @Query("SELECT f.name FROM Food f")
    List<String> findAllFoodNames();

    // Veritabanındaki benzersiz besin kategorilerini alfabetik sırayla döndürür.
    @Query("SELECT DISTINCT f.category FROM Food f WHERE f.category IS NOT NULL ORDER BY f.category ASC")
    List<String> findDistinctCategories();

    // Besinlerin hazır/kompozit ev yemeği olup olmamasına göre filtreleme yapan sorgudur.
    List<Food> findByIsComposite(Boolean isComposite);

    // Veritabanındaki ilk 20 besini kimlik sırasına göre getiren sorgudur.
    List<Food> findTop20ByOrderByIdAsc();

    // Veritabanındaki ilk 50 besini kimlik sırasına göre getiren sorgudur.
    List<Food> findTop50ByOrderByIdAsc();

    // Belirtilen öğün tipine (Kahvaltı, Öğle, Akşam, Ara Öğün) uygun olarak işaretlenmiş besinleri döndüren JPQL sorgusudur.
    @Query("SELECT DISTINCT f FROM Food f JOIN f.recommendedMeals rm WHERE rm = :mealType")
    List<Food> findByRecommendedMealType(@Param("mealType") MealType mealType);
}

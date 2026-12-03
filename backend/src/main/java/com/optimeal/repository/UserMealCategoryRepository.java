package com.optimeal.repository;

import com.optimeal.entity.UserMealCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

// Kullanıcıya özel dinamik öğün kategorilerini (UserMealCategory) sorgulayan ve yöneten JPA repository arayüzüdür.
@Repository
public interface UserMealCategoryRepository extends JpaRepository<UserMealCategory, Long> {

    // Kullanıcının aktif öğün kategorilerini görüntüleme sırasına (displayOrder) göre listeler.
    List<UserMealCategory> findByUserIdAndIsActiveTrueOrderByDisplayOrderAsc(Long userId);

    // Kullanıcının aktif öğün kategorilerini görüntüleme sırasına ve kimliğe göre kararlı biçimde listeler.
    List<UserMealCategory> findByUserIdAndIsActiveTrueOrderByDisplayOrderAscIdAsc(Long userId);

    // Kullanıcının aktif veya pasif tüm öğün kategorilerini görüntüleme sırasına göre listeler.
    List<UserMealCategory> findByUserIdOrderByDisplayOrderAsc(Long userId);

    // Kullanıcının belirtilen legacy koduna (Örn: KAHVALTI, OGLE, AKSAM, ARA_OGUN) sahip öğün kategorisini bulur.
    Optional<UserMealCategory> findByUserIdAndLegacyCode(Long userId, String legacyCode);

    // Kullanıcının belirtilen legacy koduna büyük/küçük harf duyarsız olarak eşleşen öğün kategorisini bulur.
    Optional<UserMealCategory> findByUserIdAndLegacyCodeIgnoreCase(Long userId, String legacyCode);

    // Kullanıcının belirtilen isme sahip aktif öğün kategorisini bulur.
    Optional<UserMealCategory> findByUserIdAndNameIgnoreCaseAndIsActiveTrue(Long userId, String name);

    // Belirtilen kullanıcı için herhangi bir öğün kategorisi kaydı olup olmadığını kontrol eder (lazy migration).
    boolean existsByUserId(Long userId);

    // Kullanıcının belirtilen isimde aktif bir öğün kategorisine zaten sahip olup olmadığını kontrol eder.
    boolean existsByUserIdAndNameIgnoreCaseAndIsActiveTrue(Long userId, String name);

    // Güncelleme sırasında başka bir aktif öğün kategorisinin aynı ismi taşıyıp taşımadığını kontrol eder.
    boolean existsByUserIdAndNameIgnoreCaseAndIsActiveTrueAndIdNot(Long userId, String name, Long id);

    // Kullanıcının toplam aktif öğün kategorisi sayısını döndürür.
    long countByUserIdAndIsActiveTrue(Long userId);

    // Belirtilen kimlik ve kullanıcıya ait öğün kategorisini bulur.
    Optional<UserMealCategory> findByIdAndUserId(Long id, Long userId);
}

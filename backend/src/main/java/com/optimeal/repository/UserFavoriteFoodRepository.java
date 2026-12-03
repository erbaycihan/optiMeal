package com.optimeal.repository;

import com.optimeal.entity.UserFavoriteFood;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

// Kullanıcının favori besin kayıtlarını (UserFavoriteFood) veritabanında sorgulayan ve yöneten JPA repository arayüzüdür.
@Repository
public interface UserFavoriteFoodRepository extends JpaRepository<UserFavoriteFood, Long> {

    // Kullanıcının favorilediği tüm besinleri en son eklenenden başlayarak sıralı olarak getirir.
    List<UserFavoriteFood> findByUserIdOrderByIdDesc(Long userId);

    // Kullanıcı ve besin kimliğine göre ilgili favori kaydını bulur.
    Optional<UserFavoriteFood> findByUserIdAndFoodId(Long userId, Long foodId);

    // Belirli bir besinin kullanıcı tarafından daha önce favorilenip favorilenmediğini kontrol eder.
    boolean existsByUserIdAndFoodId(Long userId, Long foodId);

    // Kullanıcının favorilerinden belirtilen besini siler.
    void deleteByUserIdAndFoodId(Long userId, Long foodId);
}

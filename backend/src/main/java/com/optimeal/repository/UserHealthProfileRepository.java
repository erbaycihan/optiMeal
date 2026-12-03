package com.optimeal.repository;

import com.optimeal.entity.UserHealthProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

// Kullanıcının alerji ve kronik rahatsızlık bilgilerini içeren sağlık profilini (UserHealthProfile) sorgulayan JPA repository arayüzüdür.
@Repository
public interface UserHealthProfileRepository extends JpaRepository<UserHealthProfile, Long> {

    // Kullanıcı kimliğine (userId) göre sağlık profili kaydını veritabanından getirir.
    Optional<UserHealthProfile> findByUserId(Long userId);
}

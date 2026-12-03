package com.optimeal.repository;

import com.optimeal.entity.UserProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

// Kullanıcının fiziksel ölçü ve hedef profilini (UserProfile) veritabanında sorgulayan JPA repository arayüzüdür.
@Repository
public interface UserProfileRepository extends JpaRepository<UserProfile, Long> {

    // Kullanıcı kimliğine (userId) göre fiziksel profil ve makro hedefleri kaydını getirir.
    Optional<UserProfile> findByUserId(Long userId);
}

package com.optimeal.repository;

import com.optimeal.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

// Kullanıcı (User) hesaplarının veritabanı kayıt ve sorgulama işlemlerini yürüten JPA repository arayüzüdür.
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // Verilen e-posta adresine sahip kullanıcıyı veritabanından bulur.
    Optional<User> findByEmail(String email);

    // Verilen e-posta adresinin sistemde daha önce kayıtlı olup olmadığını kontrol eder.
    boolean existsByEmail(String email);
}

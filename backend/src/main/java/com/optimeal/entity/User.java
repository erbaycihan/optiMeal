package com.optimeal.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.optimeal.enums.Role;
import jakarta.persistence.*;
import java.time.LocalDateTime;

// Sistemdeki kayıtlı kullanıcıların temel kimlik, iletişim, şifre ve rol bilgilerini "users" tablosunda tutan JPA varlığıdır.
@Entity
@Table(name = "users")
public class User {

    // Kullanıcının veritabanındaki birincil anahtar (PK) kimliğidir.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Kullanıcının adıdır.
    @Column(nullable = false)
    private String name;

    // Kullanıcının soyadıdır.
    @Column(nullable = false)
    private String surname;

    // Kullanıcının sisteme giriş yaparken kullandığı benzersiz e-posta adresidir.
    @Column(nullable = false, unique = true)
    private String email;

    // Kullanıcının BCrypt ile şifrelenmiş parolasıdır ve JSON çıktılarından gizlenir.
    @JsonIgnore
    @Column(nullable = false)
    private String password;

    // Kullanıcının sistem içindeki yetki rolüdür (USER veya ADMIN).
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role = Role.USER;

    // Kullanıcı hesabının oluşturulma tarih ve saat bilgisidir.
    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    // JPA için parametresiz varsayılan yapıcı metottur.
    public User() {
    }

    // Ad, soyad, e-posta, şifre ve rol bilgileriyle yeni bir kullanıcı oluşturan yapıcı metottur.
    public User(String name, String surname, String email, String password, Role role) {
        this.name = name;
        this.surname = surname;
        this.email = email;
        this.password = password;
        this.role = role;
        this.createdAt = LocalDateTime.now();
    }

    // Kullanıcının kimlik numarasını döndürür.
    public Long getId() {
        return id;
    }

    // Kullanıcının kimlik numarasını günceller.
    public void setId(Long id) {
        this.id = id;
    }

    // Kullanıcının adını döndürür.
    public String getName() {
        return name;
    }

    // Kullanıcının adını günceller.
    public void setName(String name) {
        this.name = name;
    }

    // Kullanıcının soyadını döndürür.
    public String getSurname() {
        return surname;
    }

    // Kullanıcının soyadını günceller.
    public void setSurname(String surname) {
        this.surname = surname;
    }

    // Kullanıcının e-posta adresini döndürür.
    public String getEmail() {
        return email;
    }

    // Kullanıcının e-posta adresini günceller.
    public void setEmail(String email) {
        this.email = email;
    }

    // Kullanıcının şifrelenmiş parolasını döndürür.
    public String getPassword() {
        return password;
    }

    // Kullanıcının şifrelenmiş parolasını günceller.
    public void setPassword(String password) {
        this.password = password;
    }

    // Kullanıcının rolünü döndürür.
    public Role getRole() {
        return role;
    }

    // Kullanıcının rolünü günceller.
    public void setRole(Role role) {
        this.role = role;
    }

    // Hesap oluşturulma zamanını döndürür.
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    // Hesap oluşturulma zamanını günceller.
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

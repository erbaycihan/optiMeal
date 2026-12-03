package com.optimeal.dto;

// Başarılı giriş veya kayıt işlemi sonrasında istemciye JWT anahtarı ve kullanıcı özet bilgilerini döndüren yanıt DTO sınıfıdır.
public class AuthResponse {

    // Kimlik doğrulaması için üretilen imzalı JWT erişim anahtarıdır.
    private String token;
    // HTTP Authorization başlığında kullanılan kimlik doğrulama şeması tipidir (Bearer).
    private String type = "Bearer";
    // Kullanıcının veritabanındaki benzersiz kimlik numarasıdır.
    private Long id;
    // Kullanıcının adıdır.
    private String name;
    // Kullanıcının soyadıdır.
    private String surname;
    // Kullanıcının e-posta adresidir.
    private String email;
    // Kullanıcının sistemdeki yetki rolüdür (USER veya ADMIN).
    private String role;
    // Kullanıcının onboarding hedef profilini tamamlayıp tamamlamadığını belirten bayraktır.
    private boolean hasProfile;

    // JSON serileştirme için parametresiz varsayılan yapıcı metottur.
    public AuthResponse() {
    }

    // JWT anahtarı ve kullanıcı bilgileriyle yeni bir kimlik doğrulama yanıtı oluşturan yapıcı metottur.
    public AuthResponse(String token, Long id, String name, String surname, String email, String role, boolean hasProfile) {
        this.token = token;
        this.id = id;
        this.name = name;
        this.surname = surname;
        this.email = email;
        this.role = role;
        this.hasProfile = hasProfile;
    }

    // JWT erişim anahtarını döndürür.
    public String getToken() {
        return token;
    }

    // JWT erişim anahtarını günceller.
    public void setToken(String token) {
        this.token = token;
    }

    // Token tipini (Bearer) döndürür.
    public String getType() {
        return type;
    }

    // Token tipini günceller.
    public void setType(String type) {
        this.type = type;
    }

    // Kullanıcı kimliğini döndürür.
    public Long getId() {
        return id;
    }

    // Kullanıcı kimliğini günceller.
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

    // Kullanıcının rolünü döndürür.
    public String getRole() {
        return role;
    }

    // Kullanıcının rolünü günceller.
    public void setRole(String role) {
        this.role = role;
    }

    // Kullanıcının profil kaydı olup olmadığını döndürür.
    public boolean isHasProfile() {
        return hasProfile;
    }

    // Kullanıcının profil kaydı olma durumunu günceller.
    public void setHasProfile(boolean hasProfile) {
        this.hasProfile = hasProfile;
    }
}

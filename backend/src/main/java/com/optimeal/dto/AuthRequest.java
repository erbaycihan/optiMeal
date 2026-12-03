package com.optimeal.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

// Kullanıcının sisteme giriş (login) yaparken gönderdiği e-posta ve parola bilgilerini taşıyan istek DTO sınıfıdır.
public class AuthRequest {

    // Kullanıcının giriş yapmak için girdiği e-posta adresidir.
    @NotBlank(message = "E-posta adresi boş bırakılamaz")
    @Email(message = "Geçerli bir e-posta adresi giriniz")
    private String email;

    // Kullanıcının giriş yapmak için girdiği düz metin parolasıdır.
    @NotBlank(message = "Parola boş bırakılamaz")
    private String password;

    // JSON serileştirme için parametresiz varsayılan yapıcı metottur.
    public AuthRequest() {
    }

    // E-posta ve parola bilgileriyle yeni bir giriş isteği nesnesi oluşturan yapıcı metottur.
    public AuthRequest(String email, String password) {
        this.email = email;
        this.password = password;
    }

    // E-posta adresini döndürür.
    public String getEmail() {
        return email;
    }

    // E-posta adresini günceller.
    public void setEmail(String email) {
        this.email = email;
    }

    // Parolayı döndürür.
    public String getPassword() {
        return password;
    }

    // Parolayı günceller.
    public void setPassword(String password) {
        this.password = password;
    }
}

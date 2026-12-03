package com.optimeal.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Yeni bir kullanıcının sisteme kayıt (register) olurken gönderdiği ad, soyad, e-posta ve parola bilgilerini taşıyan istek DTO sınıfıdır.
public class RegisterRequest {

    // Kullanıcının adıdır.
    @NotBlank(message = "Ad alanı boş bırakılamaz")
    private String name;

    // Kullanıcının soyadıdır.
    @NotBlank(message = "Soyad alanı boş bırakılamaz")
    private String surname;

    // Kullanıcının kayıt olacağı benzersiz e-posta adresidir.
    @NotBlank(message = "E-posta alanı boş bırakılamaz")
    @Email(message = "Geçerli bir e-posta adresi giriniz")
    private String email;

    // Kullanıcının belirlediği en az 6 karakterli parolasıdır.
    @NotBlank(message = "Parola alanı boş bırakılamaz")
    @Size(min = 6, message = "Parola en az 6 karakter olmalıdır")
    private String password;

    // JSON serileştirme için parametresiz varsayılan yapıcı metottur.
    public RegisterRequest() {
    }

    // Ad, soyad, e-posta ve parola ile yeni bir kayıt isteği oluşturan yapıcı metottur.
    public RegisterRequest(String name, String surname, String email, String password) {
        this.name = name;
        this.surname = surname;
        this.email = email;
        this.password = password;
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

    // Kullanıcının parolasını döndürür.
    public String getPassword() {
        return password;
    }

    // Kullanıcının parolasını günceller.
    public void setPassword(String password) {
        this.password = password;
    }
}

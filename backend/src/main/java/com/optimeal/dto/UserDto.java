package com.optimeal.dto;

// Oturum açmış kullanıcının parola hariç temel kimlik ve profil durumu bilgilerini taşıyan güvenli veri transfer (DTO) sınıfıdır.
public class UserDto {

    // Kullanıcının veritabanındaki benzersiz kimlik numarasıdır.
    private Long id;
    // Kullanıcının adıdır.
    private String name;
    // Kullanıcının soyadıdır.
    private String surname;
    // Kullanıcının e-posta adresidir.
    private String email;
    // Kullanıcının yetki rolüdür (USER veya ADMIN).
    private String role;
    // Kullanıcının onboarding profil kaydının bulunup bulunmadığını belirtir.
    private boolean hasProfile;

    // JSON serileştirme için parametresiz varsayılan yapıcı metottur.
    public UserDto() {
    }

    // Kullanıcı bilgileriyle yeni bir UserDto nesnesi oluşturan yapıcı metottur.
    public UserDto(Long id, String name, String surname, String email, String role, boolean hasProfile) {
        this.id = id;
        this.name = name;
        this.surname = surname;
        this.email = email;
        this.role = role;
        this.hasProfile = hasProfile;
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

    // Profil kaydı bulunup bulunmadığını döndürür.
    public boolean isHasProfile() {
        return hasProfile;
    }

    // Profil kaydı bulunma durumunu günceller.
    public void setHasProfile(boolean hasProfile) {
        this.hasProfile = hasProfile;
    }
}

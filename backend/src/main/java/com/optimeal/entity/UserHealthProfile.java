package com.optimeal.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;

// Kullanıcının besin alerjilerini ve kronik sağlık durumlarını "user_health_profiles" tablosunda saklayan JPA varlığıdır.
@Entity
@Table(name = "user_health_profiles")
public class UserHealthProfile {

    // Sağlık profili kaydının veritabanındaki birincil anahtar (PK) kimliğidir.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Bu sağlık profilinin bağlı olduğu kullanıcı (User) referansıdır.
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    @JsonIgnore
    private User user;

    // Kullanıcının tanımladığı besin alerjilerini (GLUTEN, LAKTOZ vb.) ilişkili tabloda tutar.
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_allergies", joinColumns = @JoinColumn(name = "health_profile_id"))
    @Column(name = "allergy")
    private Set<String> allergies = new HashSet<>();

    // Kullanıcının tanımladığı kronik rahatsızlıkları (DIYABET, YUKSEK_TANSIYON vb.) ilişkili tabloda tutar.
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_chronic_conditions", joinColumns = @JoinColumn(name = "health_profile_id"))
    @Column(name = "chronic_condition")
    private Set<String> chronicConditions = new HashSet<>();

    // JPA için parametresiz varsayılan yapıcı metottur.
    public UserHealthProfile() {
    }

    // Kullanıcı, alerjiler ve kronik rahatsızlıklarla yeni bir sağlık profili oluşturan yapıcı metottur.
    public UserHealthProfile(User user, Set<String> allergies, Set<String> chronicConditions) {
        this.user = user;
        this.allergies = allergies != null ? allergies : new HashSet<>();
        this.chronicConditions = chronicConditions != null ? chronicConditions : new HashSet<>();
    }

    // Sağlık profili kimliğini döndürür.
    public Long getId() {
        return id;
    }

    // Sağlık profili kimliğini günceller.
    public void setId(Long id) {
        this.id = id;
    }

    // İlgili kullanıcıyı döndürür.
    public User getUser() {
        return user;
    }

    // İlgili kullanıcıyı günceller.
    public void setUser(User user) {
        this.user = user;
    }

    // Kullanıcının alerji kümesini döndürür.
    public Set<String> getAllergies() {
        return allergies;
    }

    // Kullanıcının alerji kümesini günceller.
    public void setAllergies(Set<String> allergies) {
        this.allergies = allergies;
    }

    // Kullanıcının kronik rahatsızlıklar kümesini döndürür.
    public Set<String> getChronicConditions() {
        return chronicConditions;
    }

    // Kullanıcının kronik rahatsızlıklar kümesini günceller.
    public void setChronicConditions(Set<String> chronicConditions) {
        this.chronicConditions = chronicConditions;
    }
}

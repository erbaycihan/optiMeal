package com.optimeal.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDate;

// Kullanıcının belirli bir tarihte tükettiği su miktarını (bardak sayısı olarak) "water_logs" tablosunda tutan JPA varlığıdır.
@Entity
@Table(name = "water_logs", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"user_id", "date"})
})
public class WaterLog {

    // Su kaydının veritabanındaki birincil anahtar (PK) kimliğidir.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Su kaydının ait olduğu kullanıcı (User) referansıdır.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnore
    private User user;

    // Su tüketiminin kaydedildiği takvim tarihidir.
    @Column(nullable = false)
    private LocalDate date;

    // Gün içinde içilen toplam bardak sayısıdır (Her 1 bardak 250 ml suya karşılık gelir).
    @Column(nullable = false)
    private Integer glassCount = 0;

    // Gün içinde içilen toplam su miktarının mililitre (ml) cinsinden hassas değeridir.
    @Column
    private Integer currentMl = 0;

    // JPA için parametresiz varsayılan yapıcı metottur.
    public WaterLog() {
    }

    // Kullanıcı, tarih ve bardak sayısı ile yeni bir su kaydı oluşturan yapıcı metottur.
    public WaterLog(User user, LocalDate date, Integer glassCount) {
        this.user = user;
        this.date = date;
        this.glassCount = glassCount != null ? glassCount : 0;
        this.currentMl = this.glassCount * 250;
    }

    // Su kaydı kimliğini döndürür.
    public Long getId() {
        return id;
    }

    // Su kaydı kimliğini günceller.
    public void setId(Long id) {
        this.id = id;
    }

    // Kaydın ait olduğu kullanıcıyı döndürür.
    public User getUser() {
        return user;
    }

    // Kaydın ait olduğu kullanıcıyı günceller.
    public void setUser(User user) {
        this.user = user;
    }

    // Kaydın tarihini döndürür.
    public LocalDate getDate() {
        return date;
    }

    // Kaydın tarihini günceller.
    public void setDate(LocalDate date) {
        this.date = date;
    }

    // İçilen bardak sayısını döndürür.
    public Integer getGlassCount() {
        return glassCount != null ? glassCount : 0;
    }

    // İçilen bardak sayısını günceller.
    public void setGlassCount(Integer glassCount) {
        this.glassCount = Math.max(0, glassCount != null ? glassCount : 0);
    }

    // İçilen su miktarını mililitre (ml) cinsinden döndürür; eski kayıtlarda null ise bardak sayısından hesaplar.
    public Integer getCurrentMl() {
        if (currentMl != null && currentMl > 0) {
            return currentMl;
        }
        return getGlassCount() * 250;
    }

    // İçilen su miktarını mililitre (ml) cinsinden günceller ve bardak sayısını senkronize eder.
    public void setCurrentMl(Integer currentMl) {
        int safeMl = Math.max(0, currentMl != null ? currentMl : 0);
        this.currentMl = safeMl;
        this.glassCount = (int) Math.round(safeMl / 250.0);
    }

    // Toplam su tüketimini mililitre (ml) cinsinden döndürür.
    public Integer getTotalMl() {
        return getCurrentMl();
    }
}

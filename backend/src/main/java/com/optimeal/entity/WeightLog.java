package com.optimeal.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDate;

// Kullanıcının zamana bağlı kilo değişimini takip etmek için tarih bazlı kilo ölçümlerini "weight_logs" tablosunda tutan JPA varlığıdır.
@Entity
@Table(
    name = "weight_logs",
    uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "recorded_date"})
)
public class WeightLog {

    // Kilo kaydının veritabanındaki benzersiz birincil anahtar (PK) kimliğidir.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Kilo kaydının ait olduğu kullanıcı (User) referansıdır.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnore
    private User user;

    // Kilogram (kg) cinsinden ölçülen vücut ağırlığıdır.
    @Column(nullable = false)
    private Double weightKg;

    // Ölçümün yapıldığı takvim tarihidir.
    @Column(name = "recorded_date", nullable = false)
    private LocalDate recordedDate;

    // Kullanıcının ölçümle ilgili isteğe bağlı notudur (Örn: "Sabah aç karnına").
    @Column(length = 500)
    private String note;

    // JPA için parametresiz varsayılan yapıcı metottur.
    public WeightLog() {
    }

    // Kullanıcı, ağırlık, tarih ve opsiyonel not ile yeni bir kilo kaydı oluşturan yapıcı metottur.
    public WeightLog(User user, Double weightKg, LocalDate recordedDate, String note) {
        this.user = user;
        this.weightKg = weightKg;
        this.recordedDate = recordedDate != null ? recordedDate : LocalDate.now();
        this.note = note;
    }

    // Kilo kaydı kimliğini döndürür.
    public Long getId() {
        return id;
    }

    // Kilo kaydı kimliğini günceller.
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

    // Ölçülen kilo değerini (kg) döndürür.
    public Double getWeightKg() {
        return weightKg;
    }

    // Ölçülen kilo değerini (kg) günceller.
    public void setWeightKg(Double weightKg) {
        this.weightKg = weightKg;
    }

    // Ölçüm tarihini döndürür.
    public LocalDate getRecordedDate() {
        return recordedDate;
    }

    // Ölçüm tarihini günceller.
    public void setRecordedDate(LocalDate recordedDate) {
        this.recordedDate = recordedDate;
    }

    // Ölçüme ait opsiyonel notu döndürür.
    public String getNote() {
        return note;
    }

    // Ölçüme ait opsiyonel notu günceller.
    public void setNote(String note) {
        this.note = note;
    }
}

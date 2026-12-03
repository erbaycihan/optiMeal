package com.optimeal.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.optimeal.enums.MealType;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Kullanıcının belirli bir tarihteki belirli bir öğününü (Kahvaltı, Öğle, Akşam, Ara Öğün) ve içindeki besin listesini temsil eden JPA varlığıdır.
@Entity
@Table(name = "meal_logs")
public class MealLog {

    // Öğün günlüğü kaydının veritabanındaki birincil anahtar (PK) kimliğidir.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Bu öğün kaydının sahibi olan kullanıcı (User) referansıdır.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnore
    private User user;

    // Öğünün kaydedildiği takvim tarihidir.
    @Column(nullable = false)
    private LocalDate date;

    // Öğünün kategorisini (KAHVALTI, OGLE, AKSAM, ARA_OGUN) belirtir; özel öğün kategorilerinde null olabilir.
    @Enumerated(EnumType.STRING)
    @Column(nullable = true)
    private MealType mealType;

    // Bu öğün kaydının bağlı olduğu kullanıcıya özel dinamik öğün kategorisi (UserMealCategory) referansıdır.
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "meal_category_id", nullable = true)
    private UserMealCategory mealCategory;

    // Bu öğün içerisine eklenmiş tüm besin kalemlerinin (MealItem) listesidir.
    @OneToMany(mappedBy = "mealLog", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JsonManagedReference
    private List<MealItem> items = new ArrayList<>();

    // JPA için parametresiz varsayılan yapıcı metottur.
    public MealLog() {
    }

    // Kullanıcı, tarih ve öğün tipiyle yeni bir MealLog nesnesi oluşturan yapıcı metottur.
    public MealLog(User user, LocalDate date, MealType mealType) {
        this.user = user;
        this.date = date;
        this.mealType = mealType;
    }

    // Kullanıcı, tarih ve dinamik öğün kategorisiyle yeni bir MealLog nesnesi oluşturan yapıcı metottur.
    public MealLog(User user, LocalDate date, UserMealCategory mealCategory) {
        this.user = user;
        this.date = date;
        this.mealCategory = mealCategory;
        this.mealType = resolveLegacyMealType(mealCategory);
    }

    // Dinamik kategorinin legacyCode değerinden eski MealType enum karşılığını çözer; özel öğünse null döndürür.
    public static MealType resolveLegacyMealType(UserMealCategory category) {
        if (category == null || category.getLegacyCode() == null || category.getLegacyCode().isBlank()) {
            return null;
        }
        try {
            return MealType.valueOf(category.getLegacyCode().trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    // Öğün günlüğü kimliğini döndürür.
    public Long getId() {
        return id;
    }

    // Öğün günlüğü kimliğini günceller.
    public void setId(Long id) {
        this.id = id;
    }

    // Öğünün ait olduğu kullanıcıyı döndürür.
    public User getUser() {
        return user;
    }

    // Öğünün ait olduğu kullanıcıyı günceller.
    public void setUser(User user) {
        this.user = user;
    }

    // Öğünün tarihini döndürür.
    public LocalDate getDate() {
        return date;
    }

    // Öğünün tarihini günceller.
    public void setDate(LocalDate date) {
        this.date = date;
    }

    // Öğün tipini döndürür.
    public MealType getMealType() {
        return mealType;
    }

    // Öğün tipini günceller.
    public void setMealType(MealType mealType) {
        this.mealType = mealType;
    }

    // Öğünün bağlı olduğu dinamik kategoriyi döndürür.
    public UserMealCategory getMealCategory() {
        return mealCategory;
    }

    // Öğünün bağlı olduğu dinamik kategoriyi günceller ve legacy MealType alanını senkronize eder.
    public void setMealCategory(UserMealCategory mealCategory) {
        this.mealCategory = mealCategory;
        MealType synced = resolveLegacyMealType(mealCategory);
        if (synced != null) {
            this.mealType = synced;
        }
    }

    // Öğündeki besin kalemleri listesini döndürür.
    public List<MealItem> getItems() {
        return items;
    }

    // Öğündeki besin kalemleri listesini günceller.
    public void setItems(List<MealItem> items) {
        this.items = items;
    }

    // Öğün listesine yeni bir besin kalemi ekler ve çift yönlü ilişkiyi kurar.
    public void addItem(MealItem item) {
        items.add(item);
        item.setMealLog(this);
    }

    // Öğün listesinden bir besin kalemini çıkarır ve ilişkisini koparır.
    public void removeItem(MealItem item) {
        items.remove(item);
        item.setMealLog(null);
    }
}

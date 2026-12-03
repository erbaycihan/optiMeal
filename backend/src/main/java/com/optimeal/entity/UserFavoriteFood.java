package com.optimeal.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

// Kullanıcının favorilerine eklediği besinleri "user_favorite_foods" tablosunda eşleştiren JPA varlığıdır.
@Entity
@Table(
    name = "user_favorite_foods",
    uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "food_id"})
)
public class UserFavoriteFood {

    // Favori kaydının veritabanındaki birincil anahtar (PK) kimliğidir.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Favoriyi ekleyen kullanıcı (User) referansıdır.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnore
    private User user;

    // Favorilere eklenen besin (Food) referansıdır.
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "food_id", nullable = false)
    private Food food;

    // JPA için parametresiz varsayılan yapıcı metottur.
    public UserFavoriteFood() {
    }

    // Kullanıcı ve besin nesnelerini eşleştirerek yeni bir favori kaydı oluşturan yapıcı metottur.
    public UserFavoriteFood(User user, Food food) {
        this.user = user;
        this.food = food;
    }

    // Favori kaydı kimliğini döndürür.
    public Long getId() {
        return id;
    }

    // Favori kaydı kimliğini günceller.
    public void setId(Long id) {
        this.id = id;
    }

    // Favoriyi ekleyen kullanıcıyı döndürür.
    public User getUser() {
        return user;
    }

    // Favoriyi ekleyen kullanıcıyı günceller.
    public void setUser(User user) {
        this.user = user;
    }

    // Favorilenen besini döndürür.
    public Food getFood() {
        return food;
    }

    // Favorilenen besini günceller.
    public void setFood(Food food) {
        this.food = food;
    }
}

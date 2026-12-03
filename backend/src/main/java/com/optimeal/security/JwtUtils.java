package com.optimeal.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;

// JWT (JSON Web Token) oluşturma, imzalama, e-posta okuma ve geçerlilik doğrulama işlemlerini gerçekleştiren yardımcı sınıftır.
@Component
public class JwtUtils {

    // Uygulama yapılandırma dosyasından alınan Base64 formatındaki gizli imzalama anahtarıdır.
    @Value("${app.jwt.secret}")
    private String jwtSecret;

    // Üretilen JWT'nin milisaniye cinsinden geçerlilik süresidir.
    @Value("${app.jwt.expiration-ms}")
    private long jwtExpirationMs;

    // Yapılandırmadaki Base64 gizli anahtarını çözerek HMAC-SHA kriptografik imzalama anahtarına dönüştürür.
    private SecretKey getSigningKey() {
        byte[] keyBytes = Decoders.BASE64.decode(jwtSecret);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    // Kullanıcının e-posta adresi ve rol bilgisini içeren imzalı yeni bir JWT üretir.
    public String generateJwtToken(String email, String role) {
        return Jwts.builder()
                .subject(email)
                .claim("role", role)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + jwtExpirationMs))
                .signWith(getSigningKey())
                .compact();
    }

    // Verilen JWT'nin imzasını doğrulayarak içerisindeki kullanıcı e-posta adresini (subject) döndürür.
    public String getEmailFromJwtToken(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }

    // Verilen JWT'nin imzasının geçerli olup olmadığını ve süresinin dolup dolmadığını kontrol eder.
    public boolean validateJwtToken(String authToken) {
        try {
            Jwts.parser().verifyWith(getSigningKey()).build().parseSignedClaims(authToken);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            System.err.println("Geçersiz JWT: " + e.getMessage());
        }
        return false;
    }
}

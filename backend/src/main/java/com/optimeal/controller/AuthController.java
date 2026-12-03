package com.optimeal.controller;

import com.optimeal.dto.AuthRequest;
import com.optimeal.dto.AuthResponse;
import com.optimeal.dto.RegisterRequest;
import com.optimeal.dto.UserDto;
import com.optimeal.entity.User;
import com.optimeal.repository.UserProfileRepository;
import com.optimeal.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

// Kullanıcı kaydı (register), sisteme giriş (login) ve oturum açmış kullanıcı bilgilerini sorgulama HTTP uç noktalarını sunan REST denetleyicisidir.
@Tag(name = "6. Kimlik Doğrulama (auth-controller)", description = "Kullanıcı kayıt olma (register), giriş yapma (login) ve JWT token alma işlemlerini yönetir")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    // Kayıt ve kimlik doğrulama iş mantığını yürüten servis bağımlılığıdır.
    private final AuthService authService;
    // Kullanıcının profil kaydı olup olmadığını kontrol eden repository bağımlılığıdır.
    private final UserProfileRepository userProfileRepository;

    // Kimlik doğrulama denetleyicisine gerekli servis ve repository bağımlılıklarını enjekte eden yapıcı metottur.
    public AuthController(AuthService authService, UserProfileRepository userProfileRepository) {
        this.authService = authService;
        this.userProfileRepository = userProfileRepository;
    }

    // İstemciden gelen kayıt bilgilerini doğrulayarak yeni kullanıcı oluşturur ve JWT erişim anahtarı döndürür.
    @Operation(summary = "[POST - Veri Kaydetme] Sisteme yeni bir kullanıcı kaydeder")
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.ok(authService.register(request));
    }

    // İstemciden gelen e-posta ve parolayı doğrulayarak JWT erişim anahtarı ve kullanıcı özetini döndürür.
    @Operation(summary = "[POST - Giriş İşlemi] E-posta ve şifre ile giriş yapar, yetkilendirme için JWT Token üretir")
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody AuthRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    // Geçerli JWT ile oturum açmış kullanıcının kimlik bilgilerini ve onboarding profil durumunu döndürür.
    @Operation(summary = "[GET - Veri Çekme] Şu an oturumu açık olan kullanıcının hesap bilgilerini getirir")
    @GetMapping("/me")
    public ResponseEntity<UserDto> getCurrentUser() {
        User user = authService.getCurrentAuthenticatedUser();
        boolean hasProfile = userProfileRepository.findByUserId(user.getId()).isPresent();
        return ResponseEntity.ok(new UserDto(
                user.getId(),
                user.getName(),
                user.getSurname(),
                user.getEmail(),
                user.getRole().name(),
                hasProfile
        ));
    }
}

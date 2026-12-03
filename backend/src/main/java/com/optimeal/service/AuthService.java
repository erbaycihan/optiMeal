package com.optimeal.service;

import com.optimeal.dto.AuthRequest;
import com.optimeal.dto.AuthResponse;
import com.optimeal.dto.RegisterRequest;
import com.optimeal.entity.User;
import com.optimeal.enums.Role;
import com.optimeal.repository.UserProfileRepository;
import com.optimeal.repository.UserRepository;
import com.optimeal.security.JwtUtils;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

// Kullanıcı kaydı, kimlik doğrulama (giriş), JWT üretimi ve aktif oturum kullanıcısını bulma işlemlerini yürüten iş mantığı servisidir.
@Service
public class AuthService {

    // Kullanıcı veritabanı işlemlerini yürüten repository bağımlılığıdır.
    private final UserRepository userRepository;
    // Kullanıcının onboarding profili olup olmadığını kontrol eden repository bağımlılığıdır.
    private final UserProfileRepository userProfileRepository;
    // Parolaları BCrypt algoritmasıyla güvenli şekilde şifreleyen bileşendir.
    private final PasswordEncoder passwordEncoder;
    // Spring Security kimlik doğrulama yöneticisidir.
    private final AuthenticationManager authenticationManager;
    // İmzalı JWT erişim anahtarı üreten yardımcı bileşendir.
    private final JwtUtils jwtUtils;
    // Yeni kullanıcılar için varsayılan öğün kategorilerini oluşturan servis bağımlılığıdır.
    private final MealCategoryService mealCategoryService;

    // Kimlik doğrulama servisi için gerekli tüm bağımlılıkları enjekte eden yapıcı metottur.
    public AuthService(UserRepository userRepository,
                       UserProfileRepository userProfileRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtUtils jwtUtils,
                       MealCategoryService mealCategoryService) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtUtils = jwtUtils;
        this.mealCategoryService = mealCategoryService;
    }

    // Yeni bir kullanıcıyı parolasını BCrypt ile şifreleyerek veritabanına kaydeder ve otomatik giriş için JWT anahtarı döndürür.
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Bu e-posta adresi zaten kullanımda: " + request.getEmail());
        }

        User user = new User(
                request.getName(),
                request.getSurname(),
                request.getEmail().toLowerCase().trim(),
                passwordEncoder.encode(request.getPassword()),
                Role.USER
        );

        User savedUser = userRepository.save(user);
        mealCategoryService.ensureDefaultCategoriesForUser(savedUser);
        String token = jwtUtils.generateJwtToken(savedUser.getEmail(), savedUser.getRole().name());

        return new AuthResponse(
                token,
                savedUser.getId(),
                savedUser.getName(),
                savedUser.getSurname(),
                savedUser.getEmail(),
                savedUser.getRole().name(),
                false
        );
    }

    // Kullanıcının e-posta ve parolasını doğrulayarak geçerli bir JWT erişim anahtarı ve profil durumu bilgisini döndürür.
    public AuthResponse login(AuthRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail().toLowerCase().trim(), request.getPassword())
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);

        User user = userRepository.findByEmail(request.getEmail().toLowerCase().trim())
                .orElseThrow(() -> new IllegalArgumentException("Kullanıcı bulunamadı"));

        mealCategoryService.ensureDefaultCategoriesForUser(user);
        String token = jwtUtils.generateJwtToken(user.getEmail(), user.getRole().name());
        boolean hasProfile = userProfileRepository.findByUserId(user.getId()).isPresent();

        return new AuthResponse(
                token,
                user.getId(),
                user.getName(),
                user.getSurname(),
                user.getEmail(),
                user.getRole().name(),
                hasProfile
        );
    }

    // Aktif güvenlik bağlamındaki (SecurityContext) JWT üzerinden oturum açmış kullanıcı nesnesini veritabanından getirir.
    public User getCurrentAuthenticatedUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new org.springframework.security.authentication.InsufficientAuthenticationException("Geçersiz veya süresi dolmuş token");
        }
        String email = authentication.getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new org.springframework.security.authentication.InsufficientAuthenticationException("Geçersiz veya süresi dolmuş token"));
    }

    // Açık (permitAll) uç noktalarda istekte geçerli JWT varsa oturum açmış kullanıcıyı, yoksa Optional.empty() döndürür.
    public Optional<User> getCurrentAuthenticatedUserOptional() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
            return Optional.empty();
        }
        String email = authentication.getName();
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        return userRepository.findByEmail(email);
    }
}

package com.optimeal.security;

import com.optimeal.entity.User;
import com.optimeal.repository.UserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collections;

// Spring Security kimlik doğrulama sürecinde kullanıcı bilgilerini veritabanından yükleyen servis sınıfıdır.
@Service
public class CustomUserDetailsService implements UserDetailsService {

    // Kullanıcı veritabanı işlemlerini gerçekleştiren repository bağımlılığıdır.
    private final UserRepository userRepository;

    // Kullanıcı repository bağımlılığını enjekte eden yapıcı metottur.
    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // Verilen e-posta adresine göre kullanıcıyı veritabanından bulur ve yetki rolleriyle birlikte Spring Security UserDetails nesnesine dönüştürür.
    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Kullanıcı bulunamadı: " + email));

        return new org.springframework.security.core.userdetails.User(
                user.getEmail(),
                user.getPassword(),
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()))
        );
    }
}

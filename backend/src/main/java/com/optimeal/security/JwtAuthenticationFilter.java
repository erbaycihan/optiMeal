package com.optimeal.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

// Gelen her HTTP isteğindeki Authorization başlığını kontrol ederek JWT tabanlı kimlik doğrulaması yapan güvenlik filtresidir.
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    // JWT üretimi, ayrıştırma ve doğrulama işlemlerini yürüten yardımcı bileşendir.
    private final JwtUtils jwtUtils;
    // E-posta adresine göre kullanıcı detaylarını yükleyen servis bileşenidir.
    private final CustomUserDetailsService userDetailsService;

    // Filtre için gerekli JWT ve kullanıcı detay servislerini enjekte eden yapıcı metottur.
    public JwtAuthenticationFilter(JwtUtils jwtUtils, CustomUserDetailsService userDetailsService) {
        this.jwtUtils = jwtUtils;
        this.userDetailsService = userDetailsService;
    }

    // İstek başlığındaki JWT'yi güvenli try-catch bloğu içinde doğrular ve geçerli ise kullanıcı kimliğini Spring SecurityContext içerisine kaydeder.
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            String jwt = parseJwt(request);
            if (jwt != null) {
                if (jwtUtils.validateJwtToken(jwt)) {
                    String email = jwtUtils.getEmailFromJwtToken(jwt);

                    UserDetails userDetails = userDetailsService.loadUserByUsername(email);
                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
                    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                    SecurityContextHolder.getContext().setAuthentication(authentication);
                } else {
                    SecurityContextHolder.clearContext();
                    request.setAttribute("jwt_error", "Geçersiz veya süresi dolmuş token");
                }
            }
        } catch (JwtException | UsernameNotFoundException | IllegalArgumentException e) {
            SecurityContextHolder.clearContext();
            request.setAttribute("jwt_error", "Geçersiz veya süresi dolmuş token");
            logger.warn("JWT doğrulama hatası: " + e.getMessage());
        } catch (Exception e) {
            SecurityContextHolder.clearContext();
            request.setAttribute("jwt_error", "Kimlik doğrulama işlemi sırasında hata oluştu");
            logger.error("Kullanıcı kimliği doğrulanamadı", e);
        }

        filterChain.doFilter(request, response);
    }

    // HTTP isteğinin Authorization başlığından "Bearer " önekini kaldırarak saf JWT dizgesini güvenli şekilde ayıklar.
    private String parseJwt(HttpServletRequest request) {
        String headerAuth = request.getHeader("Authorization");

        if (StringUtils.hasText(headerAuth) && headerAuth.regionMatches(true, 0, "Bearer ", 0, 7)) {
            String token = headerAuth.substring(7).trim();
            return token.isEmpty() ? null : token;
        }

        return null;
    }
}

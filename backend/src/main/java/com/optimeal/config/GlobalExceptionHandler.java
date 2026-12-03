package com.optimeal.config;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

// Uygulama genelinde fırlatılan istisnaları yakalayıp hangi alanın neden geçersiz olduğunu detaylıca açıklayan standart JSON hata yanıtlarına dönüştüren merkezi hata yönetim sınıfıdır.
@RestControllerAdvice
public class GlobalExceptionHandler {

    // İstek gövdesindeki (@Valid) alan doğrulama hatalarını yakalar ve hatalı alanların detaylı listesini 400 Bad Request olarak döndürür.
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationExceptions(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errors.put(error.getField(), error.getDefaultMessage());
        }

        String detailedSummary = errors.entrySet().stream()
                .map(e -> e.getKey() + ": " + e.getValue())
                .collect(Collectors.joining(", "));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", HttpStatus.BAD_REQUEST.value());
        body.put("error", "Doğrulama Hatası");
        body.put("message", detailedSummary.isEmpty() ? "Girilen bilgilerde geçersiz alanlar bulundu" : detailedSummary);
        body.put("errors", errors);

        return ResponseEntity.badRequest().body(body);
    }

    // Bozuk JSON, hatalı tarih formatı veya geçersiz Enum sabitlerini yakalayıp hangi alanın neden reddedildiğini detaylıca gösteren 400 Bad Request yanıtı döndürür.
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleMessageNotReadable(HttpMessageNotReadableException ex) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        String detailedMessage = "Gönderilen JSON verisi geçersiz veya eksik.";

        Throwable cause = ex.getCause();
        if (cause instanceof InvalidFormatException ife) {
            String fieldPath = ife.getPath().stream()
                    .map(JsonMappingException.Reference::getFieldName)
                    .filter(name -> name != null && !name.isBlank())
                    .collect(Collectors.joining("."));
            if (fieldPath.isEmpty()) {
                fieldPath = "requestBody";
            }

            Class<?> targetType = ife.getTargetType();
            Object invalidValue = ife.getValue();

            if (targetType != null && targetType.isEnum()) {
                String allowedValues = Arrays.stream(targetType.getEnumConstants())
                        .map(Object::toString)
                        .collect(Collectors.joining(", "));
                detailedMessage = String.format(
                        "'%s' alanı için gönderilen '%s' değeri geçersizdir. Kabul edilen değerler: [%s]",
                        fieldPath, invalidValue, allowedValues
                );
            } else if (targetType != null && LocalDate.class.isAssignableFrom(targetType)) {
                detailedMessage = String.format(
                        "'%s' alanı için gönderilen '%s' tarihi geçersizdir. Beklenen format: yyyy-MM-dd (Örn: 2026-10-14)",
                        fieldPath, invalidValue
                );
            } else {
                detailedMessage = String.format(
                        "'%s' alanı için gönderilen '%s' değeri beklenen veri tipiyle (%s) uyuşmuyor.",
                        fieldPath, invalidValue, targetType != null ? targetType.getSimpleName() : "Bilinmeyen"
                );
            }
            fieldErrors.put(fieldPath, detailedMessage);
        } else if (cause instanceof MismatchedInputException mie) {
            String fieldPath = mie.getPath().stream()
                    .map(JsonMappingException.Reference::getFieldName)
                    .filter(name -> name != null && !name.isBlank())
                    .collect(Collectors.joining("."));
            if (!fieldPath.isEmpty()) {
                detailedMessage = String.format("'%s' alanının veri tipi veya yapısı geçersiz.", fieldPath);
                fieldErrors.put(fieldPath, detailedMessage);
            }
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", HttpStatus.BAD_REQUEST.value());
        body.put("error", "Geçersiz İstek Gövdesi");
        body.put("message", detailedMessage);
        if (!fieldErrors.isEmpty()) {
            body.put("errors", fieldErrors);
        }

        return ResponseEntity.badRequest().body(body);
    }

    // URL sorgu veya yol parametrelerindeki (Query/Path param) tip, tarih veya Enum uyuşmazlıklarını yakalar ve 400 Bad Request döndürür.
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String paramName = ex.getName();
        Class<?> requiredType = ex.getRequiredType();
        Object value = ex.getValue();

        String detail;
        if (requiredType != null && requiredType.isEnum()) {
            String allowed = Arrays.stream(requiredType.getEnumConstants())
                    .map(Object::toString)
                    .collect(Collectors.joining(", "));
            detail = String.format("'%s' parametresi için '%s' geçersizdir. Kabul edilen değerler: [%s]", paramName, value, allowed);
        } else if (requiredType != null && LocalDate.class.isAssignableFrom(requiredType)) {
            detail = String.format("'%s' tarih parametresi ('%s') geçersizdir. Beklenen format: yyyy-MM-dd", paramName, value);
        } else {
            detail = String.format("'%s' parametresi için geçersiz değer: '%s'", paramName, value);
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", HttpStatus.BAD_REQUEST.value());
        body.put("error", "Parametre Tipi Uyuşmazlığı");
        body.put("message", detail);
        return ResponseEntity.badRequest().body(body);
    }

    // Hatalı e-posta veya şifre ile yapılan giriş denemelerini yakalar ve 401 Unauthorized yanıtı döndürür.
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<Map<String, Object>> handleBadCredentials(BadCredentialsException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", HttpStatus.UNAUTHORIZED.value());
        body.put("error", "Unauthorized");
        body.put("message", "E-posta veya parola hatalı");
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
    }

    // Eksik, geçersiz veya süresi dolmuş kimlik doğrulama hatalarını yakalar ve standart 401 Unauthorized JSON yanıtı döndürür.
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Map<String, Object>> handleAuthenticationException(AuthenticationException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", HttpStatus.UNAUTHORIZED.value());
        body.put("error", "Unauthorized");
        body.put("message", "Geçersiz veya süresi dolmuş token");
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
    }

    // Yetkisiz rol erişimlerini yakalar ve 403 Forbidden yanıtı döndürür.
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> handleAccessDenied(AccessDeniedException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", HttpStatus.FORBIDDEN.value());
        body.put("error", "Forbidden");
        body.put("message", "Bu işlem için yetkiniz bulunmamaktadır");
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(body);
    }

    // Açık HTTP durum koduna sahip iş mantığı istisnalarını (404 Not Found, 403 Forbidden vb.) ilgili durum koduyla JSON olarak döndürür.
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> handleResponseStatusException(ResponseStatusException ex) {
        int statusCode = ex.getStatusCode().value();
        HttpStatus resolved = HttpStatus.resolve(statusCode);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", statusCode);
        body.put("error", resolved != null ? resolved.getReasonPhrase() : "İstek Hatası");
        body.put("message", ex.getReason() != null ? ex.getReason() : ex.getMessage());
        return ResponseEntity.status(ex.getStatusCode()).body(body);
    }

    // İş mantığı sırasında fırlatılan geçersiz parametre hatalarını yakalar ve mesajını 400 Bad Request olarak döndürür.
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgument(IllegalArgumentException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", HttpStatus.BAD_REQUEST.value());
        body.put("error", "Geçersiz İstek");
        body.put("message", ex.getMessage());
        return ResponseEntity.badRequest().body(body);
    }

    // Beklenmeyen diğer tüm sunucu hatalarını yakalar ve 500 Internal Server Error yanıtı döndürür.
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleAllOtherExceptions(Exception ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", HttpStatus.INTERNAL_SERVER_ERROR.value());
        body.put("error", "Sunucu Hatası");
        body.put("message", ex.getMessage());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
    }
}

package com.optimeal.service;

import com.optimeal.dto.MealCategoryDto;
import com.optimeal.dto.MealCategoryRequest;
import com.optimeal.dto.ReorderMealCategoriesRequest;
import com.optimeal.entity.User;
import com.optimeal.entity.UserMealCategory;
import com.optimeal.repository.UserMealCategoryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

// Kullanıcıya özel dinamik öğün kategorilerinin oluşturulması, güncellenmesi, sıralanması, soft-delete ile arşivlenmesi ve varsayılan öğünlerin tanımlanmasından sorumlu servistir.
@Service
public class MealCategoryService {

    // Öğün kategorisi veritabanı işlemlerini yürüten repository bağımlılığıdır.
    private final UserMealCategoryRepository userMealCategoryRepository;

    // Öğün kategorisi servisi için repository bağımlılığını enjekte eden yapıcı metottur.
    public MealCategoryService(UserMealCategoryRepository userMealCategoryRepository) {
        this.userMealCategoryRepository = userMealCategoryRepository;
    }

    // Kullanıcının hiç öğün kategorisi kaydı yoksa 4 varsayılan aktif öğünü (Kahvaltı, Öğle Yemeği, Akşam Yemeği, Ara Öğün) otomatik oluşturur (lazy migration).
    @Transactional
    public void ensureDefaultCategoriesForUser(User user) {
        if (user == null || user.getId() == null) {
            return;
        }
        if (userMealCategoryRepository.existsByUserId(user.getId())) {
            return;
        }

        List<UserMealCategory> defaults = List.of(
                new UserMealCategory(user, "Kahvaltı", "KAHVALTI", 1, true, true),
                new UserMealCategory(user, "Öğle Yemeği", "OGLE", 2, true, true),
                new UserMealCategory(user, "Akşam Yemeği", "AKSAM", 3, true, true),
                new UserMealCategory(user, "Ara Öğün", "ARA_OGUN", 4, true, true)
        );
        userMealCategoryRepository.saveAll(defaults);
    }

    // Kullanıcının aktif öğün kategorilerini displayOrder sırasına göre DTO listesi olarak döndürür.
    @Transactional
    public List<MealCategoryDto> getActiveCategories(User user) {
        ensureDefaultCategoriesForUser(user);
        return userMealCategoryRepository.findByUserIdAndIsActiveTrueOrderByDisplayOrderAscIdAsc(user.getId())
                .stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    // Kullanıcının aktif öğün kategorilerini entity listesi olarak döndürür.
    @Transactional
    public List<UserMealCategory> getActiveCategoryEntities(User user) {
        ensureDefaultCategoriesForUser(user);
        return userMealCategoryRepository.findByUserIdAndIsActiveTrueOrderByDisplayOrderAscIdAsc(user.getId());
    }

    // Kullanıcı için yeni bir aktif öğün kategorisi oluşturur; aynı isimde aktif kategori varsa 400 Bad Request fırlatır.
    @Transactional
    public MealCategoryDto createCategory(User user, MealCategoryRequest request) {
        ensureDefaultCategoriesForUser(user);

        String trimmedName = request != null && request.getName() != null ? request.getName().trim() : "";
        if (trimmedName.isEmpty()) {
            throw new IllegalArgumentException("Öğün kategori adı boş bırakılamaz");
        }

        if (userMealCategoryRepository.existsByUserIdAndNameIgnoreCaseAndIsActiveTrue(user.getId(), trimmedName)) {
            throw new IllegalArgumentException("Bu isimde aktif bir öğün kategorisi zaten mevcut: " + trimmedName);
        }

        int displayOrder;
        if (request.getDisplayOrder() != null && request.getDisplayOrder() > 0) {
            displayOrder = request.getDisplayOrder();
        } else {
            List<UserMealCategory> active = userMealCategoryRepository.findByUserIdAndIsActiveTrueOrderByDisplayOrderAscIdAsc(user.getId());
            displayOrder = active.stream()
                    .mapToInt(c -> c.getDisplayOrder() != null ? c.getDisplayOrder() : 0)
                    .max()
                    .orElse(0) + 1;
        }

        UserMealCategory category = new UserMealCategory(user, trimmedName, null, displayOrder, true, false);
        UserMealCategory saved = userMealCategoryRepository.save(category);
        saved.setLegacyCode("CUSTOM_" + saved.getId());
        saved = userMealCategoryRepository.save(saved);

        return toDto(saved);
    }

    // Kullanıcının mevcut bir öğün kategorisinin adını ve/veya sırasını günceller; başka kullanıcıya aitse 403, bulunamazsa 404 döndürür.
    @Transactional
    public MealCategoryDto updateCategory(User user, Long categoryId, MealCategoryRequest request) {
        ensureDefaultCategoriesForUser(user);

        UserMealCategory category = userMealCategoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Öğün kategorisi bulunamadı: ID " + categoryId));

        if (!category.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("Bu öğün kategorisini düzenleme yetkiniz yok");
        }

        if (!Boolean.TRUE.equals(category.getIsActive())) {
            throw new IllegalArgumentException("Silinmiş (arşivlenmiş) bir öğün kategorisi güncellenemez");
        }

        if (request == null) {
            throw new IllegalArgumentException("Güncelleme verisi boş olamaz");
        }

        boolean changed = false;

        if (request.getName() != null) {
            String trimmedName = request.getName().trim();
            if (trimmedName.isEmpty()) {
                throw new IllegalArgumentException("Öğün kategori adı boş bırakılamaz");
            }
            if (userMealCategoryRepository.existsByUserIdAndNameIgnoreCaseAndIsActiveTrueAndIdNot(user.getId(), trimmedName, categoryId)) {
                throw new IllegalArgumentException("Bu isimde başka bir aktif öğün kategorisi zaten mevcut: " + trimmedName);
            }
            category.setName(trimmedName);
            changed = true;
        }

        if (request.getDisplayOrder() != null) {
            if (request.getDisplayOrder() < 1) {
                throw new IllegalArgumentException("Görüntüleme sırası 1 veya daha büyük olmalıdır");
            }
            category.setDisplayOrder(request.getDisplayOrder());
            changed = true;
        }

        if (!changed) {
            throw new IllegalArgumentException("Güncellenecek geçerli bir alan (name veya displayOrder) gönderilmelidir");
        }

        return toDto(userMealCategoryRepository.save(category));
    }

    // Verilen kategori ID listesine göre kullanıcının aktif öğün kategorilerinin displayOrder değerlerini topluca yeniden sıralar.
    @Transactional
    public List<MealCategoryDto> reorderCategories(User user, ReorderMealCategoriesRequest request) {
        ensureDefaultCategoriesForUser(user);

        if (request == null || request.getCategoryIds() == null || request.getCategoryIds().isEmpty()) {
            throw new IllegalArgumentException("Sıralanacak öğün kategori ID listesi boş olamaz");
        }

        List<UserMealCategory> activeCategories = userMealCategoryRepository.findByUserIdAndIsActiveTrueOrderByDisplayOrderAscIdAsc(user.getId());
        Map<Long, UserMealCategory> activeMap = new LinkedHashMap<>();
        for (UserMealCategory cat : activeCategories) {
            activeMap.put(cat.getId(), cat);
        }

        List<UserMealCategory> reordered = new ArrayList<>();
        Set<Long> seen = new HashSet<>();

        for (Long id : request.getCategoryIds()) {
            if (id == null || !seen.add(id)) {
                continue;
            }
            UserMealCategory cat = activeMap.get(id);
            if (cat == null) {
                UserMealCategory existing = userMealCategoryRepository.findById(id)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Öğün kategorisi bulunamadı: ID " + id));
                if (!existing.getUser().getId().equals(user.getId())) {
                    throw new AccessDeniedException("Başka bir kullanıcıya ait öğün kategorisini sıralayamazsınız");
                }
                throw new IllegalArgumentException("Pasif (silinmiş) öğün kategorisi sıralanamaz: ID " + id);
            }
            reordered.add(cat);
        }

        // İstek listesinde yer almayan aktif kategoriler varsa mevcut göreli sırasıyla sona eklenir.
        for (UserMealCategory cat : activeCategories) {
            if (!seen.contains(cat.getId())) {
                reordered.add(cat);
            }
        }

        int order = 1;
        for (UserMealCategory cat : reordered) {
            cat.setDisplayOrder(order++);
        }

        List<UserMealCategory> saved = userMealCategoryRepository.saveAll(reordered);
        saved.sort(Comparator.comparingInt(c -> c.getDisplayOrder() != null ? c.getDisplayOrder() : Integer.MAX_VALUE));
        return saved.stream().map(this::toDto).collect(Collectors.toList());
    }

    // Seçilen öğün kategorisine Soft Delete (isActive = false) uygular; geçmiş kayıtları korur ve son aktif kategorinin silinmesini engeller.
    @Transactional
    public void deleteCategory(User user, Long categoryId) {
        ensureDefaultCategoriesForUser(user);

        UserMealCategory category = userMealCategoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Öğün kategorisi bulunamadı: ID " + categoryId));

        if (!category.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("Bu öğün kategorisini silme yetkiniz yok");
        }

        if (!Boolean.TRUE.equals(category.getIsActive())) {
            throw new IllegalArgumentException("Bu öğün kategorisi zaten silinmiş durumda");
        }

        long activeCount = userMealCategoryRepository.countByUserIdAndIsActiveTrue(user.getId());
        if (activeCount <= 1) {
            throw new IllegalArgumentException("En az bir aktif öğün kategorisi bulunmalıdır. Son aktif kategori silinemez.");
        }

        category.setIsActive(false);
        userMealCategoryRepository.save(category);
    }

    // Besin ekleme veya kopyalama isteğindeki mealCategoryId veya geriye dönük uyumlu mealType değerini kullanıcının aktif öğün kategorisine çözümler.
    @Transactional
    public UserMealCategory resolveActiveCategory(User user, Long mealCategoryId, String mealTypeOrName) {
        ensureDefaultCategoriesForUser(user);

        if (mealCategoryId != null) {
            UserMealCategory cat = userMealCategoryRepository.findById(mealCategoryId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Öğün kategorisi bulunamadı: ID " + mealCategoryId));
            if (!cat.getUser().getId().equals(user.getId())) {
                throw new AccessDeniedException("Başka bir kullanıcıya ait öğün kategorisine işlem yapamazsınız");
            }
            if (!Boolean.TRUE.equals(cat.getIsActive())) {
                throw new IllegalArgumentException("Silinmiş (pasif) bir öğün kategorisine yeni besin eklenemez");
            }
            return cat;
        }

        if (mealTypeOrName != null && !mealTypeOrName.isBlank()) {
            String key = mealTypeOrName.trim();
            Optional<UserMealCategory> byLegacy = userMealCategoryRepository.findByUserIdAndLegacyCodeIgnoreCase(user.getId(), key);
            if (byLegacy.isPresent()) {
                UserMealCategory cat = byLegacy.get();
                if (!Boolean.TRUE.equals(cat.getIsActive())) {
                    throw new IllegalArgumentException("Seçilen öğün kategorisi artık aktif değil: " + cat.getName());
                }
                return cat;
            }

            Optional<UserMealCategory> byName = userMealCategoryRepository.findByUserIdAndNameIgnoreCaseAndIsActiveTrue(user.getId(), key);
            if (byName.isPresent()) {
                return byName.get();
            }

            throw new IllegalArgumentException("Geçersiz veya aktif olmayan öğün kategorisi: " + key);
        }

        // Ne mealCategoryId ne de mealType gönderilmişse varsayılan KAHVALTI veya ilk aktif kategoriyi döndür.
        return userMealCategoryRepository.findByUserIdAndLegacyCode(user.getId(), "KAHVALTI")
                .filter(c -> Boolean.TRUE.equals(c.getIsActive()))
                .orElseGet(() -> userMealCategoryRepository.findByUserIdAndIsActiveTrueOrderByDisplayOrderAscIdAsc(user.getId())
                        .stream()
                        .findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("Kullanıcıya ait aktif öğün kategorisi bulunamadı")));
    }

    // Bir UserMealCategory varlığının eski frontend için dolu döndürülecek mealType metnini hesaplar.
    public String resolveDtoMealType(UserMealCategory category) {
        if (category == null) {
            return "ARA_OGUN";
        }
        if (category.getLegacyCode() != null && !category.getLegacyCode().isBlank()) {
            return category.getLegacyCode();
        }
        if (category.getName() != null && !category.getName().isBlank()) {
            return category.getName();
        }
        return "CUSTOM_" + category.getId();
    }

    // UserMealCategory varlığını MealCategoryDto veri transfer nesnesine dönüştürür.
    public MealCategoryDto toDto(UserMealCategory category) {
        return new MealCategoryDto(
                category.getId(),
                category.getName(),
                category.getLegacyCode(),
                category.getDisplayOrder(),
                category.getIsActive(),
                category.getIsDefault()
        );
    }
}

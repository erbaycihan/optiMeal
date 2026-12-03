package com.optimeal.service;

import com.optimeal.dto.AdminFoodListResponse;
import com.optimeal.dto.CreateFoodRequest;
import com.optimeal.dto.PublishFoodRequest;
import com.optimeal.entity.Food;
import com.optimeal.entity.PortionOption;
import com.optimeal.entity.User;
import com.optimeal.entity.UserFavoriteFood;
import com.optimeal.enums.FoodStatus;
import com.optimeal.enums.MealType;
import com.optimeal.enums.QualityRating;
import com.optimeal.repository.FoodRepository;
import com.optimeal.repository.UserFavoriteFoodRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

// Besin arama (Türkçe alaka sıralamalı), öğüne özel öneri getirme, favori besin yönetimi ve yönetici PUBLISHED/CATALOG katalog işlemlerini yürüten iş mantığı servisidir.
@Service
public class FoodService {

    private final FoodRepository foodRepository;
    private final UserFavoriteFoodRepository userFavoriteFoodRepository;
    private final FoodSearchRanker foodSearchRanker;

    public FoodService(FoodRepository foodRepository,
                       UserFavoriteFoodRepository userFavoriteFoodRepository,
                       FoodSearchRanker foodSearchRanker) {
        this.foodRepository = foodRepository;
        this.userFavoriteFoodRepository = userFavoriteFoodRepository;
        this.foodSearchRanker = foodSearchRanker;
    }

    // Yalnızca yayındaki (PUBLISHED) besinler arasında 5 katmanlı alaka sıralamasıyla arama yapar; sorgu boşsa ilk 50 yayındaki besini döndürür.
    @Transactional(readOnly = true)
    public List<Food> searchFoods(String query) {
        if (query == null || query.trim().isEmpty()) {
            return foodRepository.findTop50ByStatusOrderByIdAsc(FoodStatus.PUBLISHED);
        }
        List<Food> published = foodRepository.findByStatusOrderByIdAsc(FoodStatus.PUBLISHED);
        return foodSearchRanker.rankFoods(published, query.trim());
    }

    // Seçilen öğün tipine (Kahvaltı, Öğle, Akşam, Ara Öğün) uygun ve yayında (PUBLISHED) olan önerilen besinleri döndürür.
    @Transactional(readOnly = true)
    public List<Food> getRecommendedFoods(MealType mealType) {
        if (mealType != null) {
            List<Food> mealSpecific = foodRepository.findByStatusAndRecommendedMealType(FoodStatus.PUBLISHED, mealType);
            if (!mealSpecific.isEmpty()) {
                return mealSpecific;
            }
        }
        return foodRepository.findTop50ByStatusOrderByIdAsc(FoodStatus.PUBLISHED);
    }

    // Normal kullanıcılar için yalnızca yayında (PUBLISHED) olan besinlerin listesini döndürür.
    @Transactional(readOnly = true)
    public List<Food> getAllFoods() {
        return foodRepository.findByStatusOrderByIdAsc(FoodStatus.PUBLISHED);
    }

    // Normal kullanıcılar için yalnızca yayında (PUBLISHED) olan tekil besini kimliğine göre getirir; bulunamaz veya CATALOG ise 404 döndürür.
    @Transactional(readOnly = true)
    public Food getFoodById(Long id) {
        return foodRepository.findByIdAndStatus(id, FoodStatus.PUBLISHED)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Besin bulunamadı veya yayında değil: ID " + id));
    }

    // Yönetici işlemleri veya geçmiş öğün referansları için durum gözetmeksizin (PUBLISHED veya CATALOG) tekil besini kimliğine göre getirir.
    @Transactional(readOnly = true)
    public Food getFoodByIdForAdmin(Long id) {
        return foodRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Besin bulunamadı: ID " + id));
    }

    // Kullanıcının favorilerine eklediği ve halen yayında (PUBLISHED) olan besinleri en son eklenenden başlayarak listeler.
    @Transactional(readOnly = true)
    public List<Food> getFavoriteFoods(User user) {
        return userFavoriteFoodRepository.findByUserIdOrderByIdDesc(user.getId())
                .stream()
                .map(UserFavoriteFood::getFood)
                .filter(food -> food != null && food.getStatus() == FoodStatus.PUBLISHED)
                .collect(Collectors.toList());
    }

    // Yayındaki (PUBLISHED) belirtilen besini kullanıcının favori besinler listesine kaydeder.
    @Transactional
    public void addFavorite(User user, Long foodId) {
        Food food = getFoodById(foodId);
        if (!userFavoriteFoodRepository.existsByUserIdAndFoodId(user.getId(), foodId)) {
            userFavoriteFoodRepository.save(new UserFavoriteFood(user, food));
        }
    }

    // Belirtilen besini kullanıcının favori besinler listesinden çıkarır.
    @Transactional
    public void removeFavorite(User user, Long foodId) {
        userFavoriteFoodRepository.deleteByUserIdAndFoodId(user.getId(), foodId);
    }

    // Yönetici için durum (ALL/PUBLISHED/CATALOG), kategori ve alaka sıralamalı arama sorgusuna göre sayfalı besin listesi ve durum sayaçlarını döndürür.
    @Transactional(readOnly = true)
    public AdminFoodListResponse getAdminFoods(String statusParam, String category, String query, int page, int size) {
        FoodStatus parsedStatus = parseAdminStatusFilter(statusParam);
        String normCategory = (category != null && !category.isBlank()) ? category.trim() : null;
        String normQuery = (query != null && !query.isBlank()) ? query.trim() : null;

        int safePage = Math.max(0, page);
        int safeSize = Math.min(500, Math.max(1, size));

        AdminFoodListResponse response = new AdminFoodListResponse();

        if (normQuery != null) {
            List<Food> pool = parsedStatus == null
                    ? foodRepository.findAll()
                    : foodRepository.findByStatusOrderByIdAsc(parsedStatus);
            if (normCategory != null) {
                String foldedCatFilter = foodSearchRanker.foldAscii(normCategory);
                pool = pool.stream()
                        .filter(f -> foodSearchRanker.foldAscii(f.getCategory()).contains(foldedCatFilter))
                        .collect(Collectors.toList());
            }
            List<Food> ranked = foodSearchRanker.rankFoods(pool, normQuery);
            int total = ranked.size();
            int totalPages = total == 0 ? 0 : (int) Math.ceil((double) total / safeSize);
            int fromIdx = Math.min(safePage * safeSize, total);
            int toIdx = Math.min(fromIdx + safeSize, total);

            response.setItems(ranked.subList(fromIdx, toIdx));
            response.setTotalElements(total);
            response.setTotalPages(totalPages);
            response.setPage(safePage);
            response.setSize(safeSize);
        } else {
            Page<Food> resultPage = foodRepository.searchAdminFoods(
                    parsedStatus,
                    normCategory,
                    null,
                    PageRequest.of(safePage, safeSize)
            );
            response.setItems(resultPage.getContent());
            response.setTotalElements(resultPage.getTotalElements());
            response.setTotalPages(resultPage.getTotalPages());
            response.setPage(resultPage.getNumber());
            response.setSize(resultPage.getSize());
        }

        response.setPublishedCount(foodRepository.countByStatus(FoodStatus.PUBLISHED));
        response.setCatalogCount(foodRepository.countByStatus(FoodStatus.CATALOG));
        response.setCategories(foodRepository.findDistinctCategories());
        return response;
    }

    // Yönetici için yalnızca henüz yayına alınmamış (CATALOG) besin havuzunu kategori ve metin sorgusuyla listeler.
    @Transactional(readOnly = true)
    public AdminFoodListResponse getAdminCatalogFoods(String category, String query, int page, int size) {
        return getAdminFoods(FoodStatus.CATALOG.name(), category, query, page, size);
    }

    // Katalog havuzundaki bir besini isteğe bağlı olarak güncelleyip yayına (PUBLISHED) alır.
    @Transactional
    public Food publishFood(Long id, PublishFoodRequest req) {
        Food food = getFoodByIdForAdmin(id);

        if (req != null) {
            if (req.getName() != null && !req.getName().isBlank()) {
                food.setName(req.getName().trim());
            }
            if (req.getIsComposite() != null) {
                food.setIsComposite(req.getIsComposite());
            }
            if (req.getBaseUnit() != null) {
                food.setBaseUnit(req.getBaseUnit());
            }
            if (req.getServingSizeUnit() != null && !req.getServingSizeUnit().isBlank()) {
                food.setServingSizeUnit(req.getServingSizeUnit().trim());
            }
            if (req.getKcal() != null) {
                food.setKcal(req.getKcal());
            }
            if (req.getProtein() != null) {
                food.setProtein(req.getProtein());
            }
            if (req.getCarbs() != null) {
                food.setCarbs(req.getCarbs());
            }
            if (req.getFat() != null) {
                food.setFat(req.getFat());
            }
            if (req.getFiber() != null) {
                food.setFiber(req.getFiber());
            }
            if (req.getVitaminA() != null) {
                food.setVitaminA(req.getVitaminA());
            }
            if (req.getVitaminC() != null) {
                food.setVitaminC(req.getVitaminC());
            }
            if (req.getVitaminD() != null) {
                food.setVitaminD(req.getVitaminD());
            }
            if (req.getVitaminE() != null) {
                food.setVitaminE(req.getVitaminE());
            }
            if (req.getVitaminB12() != null) {
                food.setVitaminB12(req.getVitaminB12());
            }
            if (req.getFolate() != null) {
                food.setFolate(req.getFolate());
            }
            if (req.getCalcium() != null) {
                food.setCalcium(req.getCalcium());
            }
            if (req.getIron() != null) {
                food.setIron(req.getIron());
            }
            if (req.getMagnesium() != null) {
                food.setMagnesium(req.getMagnesium());
            }
            if (req.getPotassium() != null) {
                food.setPotassium(req.getPotassium());
            }
            if (req.getZinc() != null) {
                food.setZinc(req.getZinc());
            }
            if (req.getSodium() != null) {
                food.setSodium(req.getSodium());
            }
            if (req.getCategory() != null && !req.getCategory().isBlank()) {
                food.setCategory(req.getCategory().trim());
            }
            if (req.getImageUrl() != null) {
                food.setImageUrl(req.getImageUrl().isBlank() ? null : req.getImageUrl().trim());
            }
            if (req.getQualityRating() != null) {
                food.setQualityRating(req.getQualityRating());
            }
            if (req.getAllergens() != null) {
                food.setAllergens(new HashSet<>(req.getAllergens()));
            }
            if (req.getRecommendedMeals() != null && !req.getRecommendedMeals().isEmpty()) {
                food.setRecommendedMeals(new HashSet<>(req.getRecommendedMeals()));
            }
            if (req.getPortionOptions() != null && !req.getPortionOptions().isEmpty()) {
                food.setPortionOptions(new ArrayList<>(req.getPortionOptions()));
            }
        }

        food.setStatus(FoodStatus.PUBLISHED);
        return foodRepository.save(food);
    }

    // Yayındaki bir besini veritabanından silmeden (geçmiş öğün kayıtlarını bozmadan) tekrar CATALOG havuzuna çeker.
    @Transactional
    public Food unpublishFood(Long id) {
        Food food = getFoodByIdForAdmin(id);
        food.setStatus(FoodStatus.CATALOG);
        return foodRepository.save(food);
    }

    // Katalog havuzundaki birden fazla besini tek işlemde PUBLISHED durumuna geçirir ve özet rapor döndürür.
    @Transactional
    public Map<String, Object> publishFoodsBatch(List<Long> foodIds) {
        if (foodIds == null || foodIds.isEmpty()) {
            throw new IllegalArgumentException("Yayına alınacak besin ID listesi boş olamaz");
        }

        LinkedHashSet<Long> uniqueIds = new LinkedHashSet<>();
        for (Long id : foodIds) {
            if (id != null) {
                uniqueIds.add(id);
            }
        }
        if (uniqueIds.isEmpty()) {
            throw new IllegalArgumentException("Geçerli en az bir besin ID gönderilmelidir");
        }

        List<Food> foundFoods = foodRepository.findAllById(uniqueIds);
        Map<Long, Food> foundMap = new HashMap<>();
        for (Food f : foundFoods) {
            foundMap.put(f.getId(), f);
        }

        List<Long> notFoundIds = new ArrayList<>();
        List<Food> toSave = new ArrayList<>();
        int newlyPublished = 0;
        int alreadyPublished = 0;

        for (Long id : uniqueIds) {
            Food food = foundMap.get(id);
            if (food == null) {
                notFoundIds.add(id);
                continue;
            }
            if (food.getStatus() == FoodStatus.PUBLISHED) {
                alreadyPublished++;
            } else {
                food.setStatus(FoodStatus.PUBLISHED);
                toSave.add(food);
                newlyPublished++;
            }
        }

        List<Food> saved = toSave.isEmpty() ? List.of() : foodRepository.saveAll(toSave);

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("success", true);
        summary.put("requestedCount", uniqueIds.size());
        summary.put("publishedCount", newlyPublished);
        summary.put("alreadyPublishedCount", alreadyPublished);
        summary.put("notFoundIds", notFoundIds);
        summary.put("publishedFoods", saved);
        return summary;
    }

    // Yönetici tarafından gönderilen besin bilgilerini ve 12 mikro besin + porsiyon seçeneklerini varsayılan PUBLISHED durumunda kaydeder.
    @Transactional
    public Food createFood(CreateFoodRequest req) {
        List<PortionOption> portions = req.getPortionOptions() != null && !req.getPortionOptions().isEmpty()
                ? req.getPortionOptions()
                : List.of(
                        new PortionOption("Küçük Porsiyon (100g)", 100.0),
                        new PortionOption("Orta Porsiyon (150g)", 150.0),
                        new PortionOption("Büyük Porsiyon (250g)", 250.0)
                );

        Set<MealType> recMeals = req.getRecommendedMeals() != null && !req.getRecommendedMeals().isEmpty()
                ? req.getRecommendedMeals()
                : Set.of(MealType.OGLE, MealType.AKSAM);

        Food food = new Food(
                req.getName().trim(),
                req.getIsComposite() != null ? req.getIsComposite() : false,
                req.getBaseUnit(),
                req.getServingSizeUnit(),
                req.getKcal(),
                req.getProtein(),
                req.getCarbs(),
                req.getFat(),
                req.getFiber(),
                safeZero(req.getVitaminA()),
                safeZero(req.getVitaminC()),
                safeZero(req.getCalcium()),
                safeZero(req.getIron()),
                req.getCategory(),
                req.getAllergens(),
                (req.getImageUrl() != null && !req.getImageUrl().isBlank()) ? req.getImageUrl() : null,
                req.getQualityRating() != null ? req.getQualityRating() : QualityRating.IYI,
                new HashSet<>(recMeals),
                new ArrayList<>(portions)
        );
        food.setVitaminD(safeZero(req.getVitaminD()));
        food.setVitaminE(safeZero(req.getVitaminE()));
        food.setVitaminB12(safeZero(req.getVitaminB12()));
        food.setFolate(safeZero(req.getFolate()));
        food.setMagnesium(safeZero(req.getMagnesium()));
        food.setPotassium(safeZero(req.getPotassium()));
        food.setZinc(safeZero(req.getZinc()));
        food.setSodium(safeZero(req.getSodium()));
        food.setStatus(req.getStatus() != null ? req.getStatus() : FoodStatus.PUBLISHED);
        return foodRepository.save(food);
    }

    // Mevcut bir besinin (PUBLISHED veya CATALOG) makro, 12 mikro, kategori, kalite derecesi ve porsiyon bilgilerini günceller.
    @Transactional
    public Food updateFood(Long id, CreateFoodRequest req) {
        Food food = getFoodByIdForAdmin(id);
        food.setName(req.getName().trim());
        food.setIsComposite(req.getIsComposite());
        food.setBaseUnit(req.getBaseUnit());
        food.setServingSizeUnit(req.getServingSizeUnit());
        food.setKcal(req.getKcal());
        food.setProtein(req.getProtein());
        food.setCarbs(req.getCarbs());
        food.setFat(req.getFat());
        food.setFiber(req.getFiber());
        food.setVitaminA(safeZero(req.getVitaminA()));
        food.setVitaminC(safeZero(req.getVitaminC()));
        food.setVitaminD(safeZero(req.getVitaminD()));
        food.setVitaminE(safeZero(req.getVitaminE()));
        food.setVitaminB12(safeZero(req.getVitaminB12()));
        food.setFolate(safeZero(req.getFolate()));
        food.setCalcium(safeZero(req.getCalcium()));
        food.setIron(safeZero(req.getIron()));
        food.setMagnesium(safeZero(req.getMagnesium()));
        food.setPotassium(safeZero(req.getPotassium()));
        food.setZinc(safeZero(req.getZinc()));
        food.setSodium(safeZero(req.getSodium()));
        food.setCategory(req.getCategory());
        food.setAllergens(req.getAllergens());
        if (req.getImageUrl() != null) {
            food.setImageUrl(req.getImageUrl());
        }
        if (req.getQualityRating() != null) {
            food.setQualityRating(req.getQualityRating());
        }
        if (req.getRecommendedMeals() != null && !req.getRecommendedMeals().isEmpty()) {
            food.setRecommendedMeals(req.getRecommendedMeals());
        }
        if (req.getPortionOptions() != null && !req.getPortionOptions().isEmpty()) {
            food.setPortionOptions(req.getPortionOptions());
        }
        if (req.getStatus() != null) {
            food.setStatus(req.getStatus());
        }
        return foodRepository.save(food);
    }

    // Verilen kimlik numarasına sahip besini veritabanından kalıcı olarak siler.
    @Transactional
    public void deleteFood(Long id) {
        if (!foodRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Besin bulunamadı: ID " + id);
        }
        foodRepository.deleteById(id);
    }

    private double safeZero(Double v) {
        return v != null ? v : 0.0;
    }

    private FoodStatus parseAdminStatusFilter(String statusParam) {
        if (statusParam == null || statusParam.isBlank() || "ALL".equalsIgnoreCase(statusParam.trim())) {
            return null;
        }
        try {
            return FoodStatus.valueOf(statusParam.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                    "Geçersiz status parametresi: '" + statusParam + "'. Kabul edilen değerler: [ALL, PUBLISHED, CATALOG]"
            );
        }
    }
}

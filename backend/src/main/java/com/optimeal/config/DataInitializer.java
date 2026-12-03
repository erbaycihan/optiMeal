package com.optimeal.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.optimeal.dto.FoodSeedDto;
import com.optimeal.dto.OnboardingRequest;
import com.optimeal.entity.*;
import com.optimeal.enums.*;
import com.optimeal.repository.*;
import com.optimeal.service.CalorieBankingService;
import com.optimeal.service.MealCategoryService;
import com.optimeal.service.UserProfileService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.io.InputStream;
import java.sql.Connection;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

// Uygulama başlatıldığında örnek kullanıcıları, varsayılan dinamik öğün kategorilerini, resources/data/foods/*.json altındaki 1000+ besin kataloğunu ve demo hesapların sunuma hazır 7 günlük verisini idempotent biçimde veritabanına yükleyen başlangıç bileşenidir.
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(DataInitializer.class);
    private static final Locale TR_LOCALE = Locale.forLanguageTag("tr-TR");
    private static final int BATCH_SIZE = 100;

    private final UserRepository userRepository;
    private final FoodRepository foodRepository;
    private final UserFavoriteFoodRepository userFavoriteFoodRepository;
    private final MealLogRepository mealLogRepository;
    private final UserMealCategoryRepository userMealCategoryRepository;
    private final UserProfileRepository userProfileRepository;
    private final WaterLogRepository waterLogRepository;
    private final WeightLogRepository weightLogRepository;
    private final CalorieBankingService calorieBankingService;
    private final PasswordEncoder passwordEncoder;
    private final UserProfileService userProfileService;
    private final MealCategoryService mealCategoryService;
    private final ObjectMapper objectMapper;
    private final JdbcTemplate jdbcTemplate;
    private final DataSource dataSource;

    public DataInitializer(UserRepository userRepository,
                           FoodRepository foodRepository,
                           UserFavoriteFoodRepository userFavoriteFoodRepository,
                           MealLogRepository mealLogRepository,
                           UserMealCategoryRepository userMealCategoryRepository,
                           UserProfileRepository userProfileRepository,
                           WaterLogRepository waterLogRepository,
                           WeightLogRepository weightLogRepository,
                           CalorieBankingService calorieBankingService,
                           PasswordEncoder passwordEncoder,
                           UserProfileService userProfileService,
                           MealCategoryService mealCategoryService,
                           ObjectMapper objectMapper,
                           JdbcTemplate jdbcTemplate,
                           DataSource dataSource) {
        this.userRepository = userRepository;
        this.foodRepository = foodRepository;
        this.userFavoriteFoodRepository = userFavoriteFoodRepository;
        this.mealLogRepository = mealLogRepository;
        this.userMealCategoryRepository = userMealCategoryRepository;
        this.userProfileRepository = userProfileRepository;
        this.waterLogRepository = waterLogRepository;
        this.weightLogRepository = weightLogRepository;
        this.calorieBankingService = calorieBankingService;
        this.passwordEncoder = passwordEncoder;
        this.userProfileService = userProfileService;
        this.mealCategoryService = mealCategoryService;
        this.objectMapper = objectMapper;
        this.jdbcTemplate = jdbcTemplate;
        this.dataSource = dataSource;
    }

    @Override
    public void run(String... args) {
        applySafeLegacyMigrations();
        seedUsersAndMealCategories();
        seedPresentationProfiles();
        migrateLegacyMealLogs();
        seedFoodsFromCatalogJson();
        // Sunum verisi PUBLISHED besinlere ihtiyaç duyduğu için katalog yüklendikten sonra çalışır.
        seedPresentationWeekData();
    }

    private void applySafeLegacyMigrations() {
        String dbProduct = "";
        try (Connection conn = dataSource.getConnection()) {
            dbProduct = conn.getMetaData().getDatabaseProductName().toLowerCase(Locale.ROOT);
        } catch (Exception ex) {
            logger.debug("Veritabanı tipi algılanamadı: {}", ex.getMessage());
        }

        try {
            if (dbProduct.contains("postgres")) {
                jdbcTemplate.execute("ALTER TABLE meal_logs ALTER COLUMN meal_type DROP NOT NULL");
            } else {
                jdbcTemplate.execute("ALTER TABLE meal_logs ALTER COLUMN meal_type SET NULL");
            }
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.update("UPDATE foods SET status = 'PUBLISHED' WHERE status IS NULL");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.update("UPDATE user_profiles SET calorie_banking_enabled = FALSE WHERE calorie_banking_enabled IS NULL");
        } catch (Exception ignored) {
        }
    }

    private void seedUsersAndMealCategories() {
        if (!userRepository.existsByEmail("admin@optimeal.com")) {
            User admin = new User(
                    "Sistem",
                    "Yöneticisi",
                    "admin@optimeal.com",
                    passwordEncoder.encode("admin123"),
                    Role.ADMIN
            );
            userRepository.save(admin);
        }

        seedStandardUserIfMissing("demo@optimeal.com", "demo123", "Demo", "Kullanıcı");
        seedStandardUserIfMissing("user@optimeal.com", "user123", "Demo", "Kullanıcı");

        for (User existingUser : userRepository.findAll()) {
            mealCategoryService.ensureDefaultCategoriesForUser(existingUser);
        }
    }

    private void seedStandardUserIfMissing(String email, String rawPassword, String firstName, String lastName) {
        if (!userRepository.existsByEmail(email)) {
            User demoUser = new User(
                    firstName,
                    lastName,
                    email,
                    passwordEncoder.encode(rawPassword),
                    Role.USER
            );
            User savedDemo = userRepository.save(demoUser);
            mealCategoryService.ensureDefaultCategoriesForUser(savedDemo);
            // Fiziksel profil ve hedefler seedPresentationProfiles() adımında (yalnızca eksikse) oluşturulur.
        }
    }

    private void migrateLegacyMealLogs() {
        List<MealLog> unlinkedLogs = mealLogRepository.findByMealCategoryIsNull();
        if (unlinkedLogs.isEmpty()) {
            return;
        }
        int migrated = 0;
        for (MealLog log : unlinkedLogs) {
            if (log.getUser() == null || log.getMealType() == null) {
                continue;
            }
            mealCategoryService.ensureDefaultCategoriesForUser(log.getUser());
            Optional<UserMealCategory> cat = userMealCategoryRepository
                    .findByUserIdAndLegacyCode(log.getUser().getId(), log.getMealType().name());
            if (cat.isPresent()) {
                log.setMealCategory(cat.get());
                mealLogRepository.save(log);
                migrated++;
            }
        }
        if (migrated > 0) {
            logger.info("[DataInitializer] {} adet eski öğün kaydı dinamik öğün kategorilerine bağlandı.", migrated);
        }
    }

    // classpath*:data/foods/*.json dosyalarını okur; eksik besinleri toplu ekler ve mevcut besinlerin boş mikro besin kolonlarını kimliğini/durumunu bozmadan günceller.
    private void seedFoodsFromCatalogJson() {
        Map<String, Food> existingByName = new HashMap<>();
        for (Food existing : foodRepository.findAll()) {
            String normalized = normalizeFoodName(existing.getName());
            if (!normalized.isEmpty()) {
                existingByName.putIfAbsent(normalized, existing);
            }
        }

        List<Food> newFoodsToInsert = new ArrayList<>();
        List<Food> foodsToUpdateMicros = new ArrayList<>();
        Set<String> seenInRun = new HashSet<>();

        try {
            PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
            Resource[] resources = resolver.getResources("classpath*:data/foods/*.json");
            Arrays.sort(resources, Comparator.comparing(r -> r.getFilename() != null ? r.getFilename() : ""));

            for (Resource resource : resources) {
                try (InputStream is = resource.getInputStream()) {
                    List<FoodSeedDto> entries = objectMapper.readValue(is, new TypeReference<List<FoodSeedDto>>() {});
                    if (entries == null) {
                        continue;
                    }
                    for (FoodSeedDto dto : entries) {
                        if (dto == null || dto.getName() == null || dto.getName().isBlank()) {
                            continue;
                        }
                        String normalized = normalizeFoodName(dto.getName());
                        if (normalized.isEmpty() || !seenInRun.add(normalized)) {
                            continue;
                        }

                        Food existing = existingByName.get(normalized);
                        if (existing == null) {
                            newFoodsToInsert.add(mapSeedToEntity(dto));
                        } else if (needsMicronutrientBackfill(existing, dto)) {
                            applySeedMicronutrients(existing, dto);
                            foodsToUpdateMicros.add(existing);
                        }
                    }
                } catch (Exception fileEx) {
                    logger.error("[DataInitializer] JSON kataloğu okunamadı ({}): {}", resource.getFilename(), fileEx.getMessage());
                }
            }
        } catch (Exception ex) {
            logger.error("[DataInitializer] Besin kataloğu dosyaları taranamadı: {}", ex.getMessage());
        }

        if (!newFoodsToInsert.isEmpty()) {
            for (int i = 0; i < newFoodsToInsert.size(); i += BATCH_SIZE) {
                int end = Math.min(i + BATCH_SIZE, newFoodsToInsert.size());
                foodRepository.saveAll(newFoodsToInsert.subList(i, end));
            }
        }

        if (!foodsToUpdateMicros.isEmpty()) {
            for (int i = 0; i < foodsToUpdateMicros.size(); i += BATCH_SIZE) {
                int end = Math.min(i + BATCH_SIZE, foodsToUpdateMicros.size());
                foodRepository.saveAll(foodsToUpdateMicros.subList(i, end));
            }
            logger.info("[DataInitializer] {} mevcut besinin 12 mikro besin profili güncellendi.", foodsToUpdateMicros.size());
        }

        long totalCount = foodRepository.count();
        long publishedCount = foodRepository.countByStatus(FoodStatus.PUBLISHED);
        long catalogCount = foodRepository.countByStatus(FoodStatus.CATALOG);

        String summaryMsg = String.format(
                "[DataInitializer] Besin Kataloğu Hazır -> Toplam: %d | Yayında (PUBLISHED): %d | Admin Havuzu (CATALOG): %d",
                totalCount, publishedCount, catalogCount
        );
        logger.info(summaryMsg);
        System.out.println(summaryMsg);
    }

    private boolean needsMicronutrientBackfill(Food existing, FoodSeedDto dto) {
        boolean allNewZero = safeZero(existing.getVitaminD()) == 0.0
                && safeZero(existing.getVitaminE()) == 0.0
                && safeZero(existing.getVitaminB12()) == 0.0
                && safeZero(existing.getFolate()) == 0.0
                && safeZero(existing.getMagnesium()) == 0.0
                && safeZero(existing.getPotassium()) == 0.0
                && safeZero(existing.getZinc()) == 0.0
                && safeZero(existing.getSodium()) == 0.0;

        boolean dtoHasNewValues = safeZero(dto.getVitaminD()) > 0.0
                || safeZero(dto.getVitaminE()) > 0.0
                || safeZero(dto.getVitaminB12()) > 0.0
                || safeZero(dto.getFolate()) > 0.0
                || safeZero(dto.getMagnesium()) > 0.0
                || safeZero(dto.getPotassium()) > 0.0
                || safeZero(dto.getZinc()) > 0.0
                || safeZero(dto.getSodium()) > 0.0;

        return allNewZero && dtoHasNewValues;
    }

    private void applySeedMicronutrients(Food food, FoodSeedDto dto) {
        food.setVitaminA(safeZero(dto.getVitaminA()));
        food.setVitaminC(safeZero(dto.getVitaminC()));
        food.setVitaminD(safeZero(dto.getVitaminD()));
        food.setVitaminE(safeZero(dto.getVitaminE()));
        food.setVitaminB12(safeZero(dto.getVitaminB12()));
        food.setFolate(safeZero(dto.getFolate()));
        food.setCalcium(safeZero(dto.getCalcium()));
        food.setIron(safeZero(dto.getIron()));
        food.setMagnesium(safeZero(dto.getMagnesium()));
        food.setPotassium(safeZero(dto.getPotassium()));
        food.setZinc(safeZero(dto.getZinc()));
        food.setSodium(safeZero(dto.getSodium()));
    }

    private Food mapSeedToEntity(FoodSeedDto dto) {
        List<PortionOption> portions = (dto.getPortionOptions() != null && !dto.getPortionOptions().isEmpty())
                ? new ArrayList<>(dto.getPortionOptions())
                : new ArrayList<>(List.of(
                        new PortionOption("1 Porsiyon (100g)", 100.0),
                        new PortionOption("1 Büyük Porsiyon (200g)", 200.0)
                ));

        Set<MealType> recMeals = (dto.getRecommendedMeals() != null && !dto.getRecommendedMeals().isEmpty())
                ? new HashSet<>(dto.getRecommendedMeals())
                : new HashSet<>(Set.of(MealType.OGLE, MealType.AKSAM));

        Food food = new Food(
                dto.getName().trim(),
                dto.getIsComposite() != null ? dto.getIsComposite() : false,
                dto.getBaseUnit() != null ? dto.getBaseUnit() : BaseUnit.GRAM_100,
                dto.getServingSizeUnit() != null && !dto.getServingSizeUnit().isBlank() ? dto.getServingSizeUnit().trim() : "gram",
                safeZero(dto.getKcal()),
                safeZero(dto.getProtein()),
                safeZero(dto.getCarbs()),
                safeZero(dto.getFat()),
                safeZero(dto.getFiber()),
                safeZero(dto.getVitaminA()),
                safeZero(dto.getVitaminC()),
                safeZero(dto.getCalcium()),
                safeZero(dto.getIron()),
                dto.getCategory() != null && !dto.getCategory().isBlank() ? dto.getCategory().trim() : "Genel",
                dto.getAllergens() != null ? new HashSet<>(dto.getAllergens()) : new HashSet<>(),
                (dto.getImageUrl() != null && !dto.getImageUrl().isBlank()) ? dto.getImageUrl().trim() : null,
                dto.getQualityRating() != null ? dto.getQualityRating() : QualityRating.IYI,
                recMeals,
                portions
        );
        applySeedMicronutrients(food, dto);
        food.setStatus(dto.getStatus() != null ? dto.getStatus() : FoodStatus.CATALOG);
        return food;
    }

    // =====================================================================================
    // SUNUM (DEMO) VERİSİ: Demo Kullanıcı (Yağ Yakımı) & Demo Yönetici (Hacim Kazanma)
    // =====================================================================================

    private static final String DEMO_EMAIL = "demo@optimeal.com";
    private static final String QUICK_LOGIN_USER_EMAIL = "user@optimeal.com";
    private static final String ADMIN_EMAIL = "admin@optimeal.com";
    private static final String POST_WORKOUT_CATEGORY_NAME = "Antrenman Sonrası";

    private static final String CAT_KAHVALTI = "KAHVALTI";
    private static final String CAT_OGLE = "OGLE";
    private static final String CAT_AKSAM = "AKSAM";
    private static final String CAT_ARA = "ARA_OGUN";
    private static final String CAT_ANTRENMAN = "ANTRENMAN";

    private static final char ROLE_FIXED = ' ';
    private static final char ROLE_CARB_FLEX = 'C';
    private static final char ROLE_PROTEIN_FLEX = 'P';

    // Menü şablonundaki tek bir besin kalemi: öğün anahtarı, PUBLISHED besin adı, başlangıç gramajı ve kalibrasyon rolü.
    private record SeedItem(String categoryKey, String foodName, double grams, char role) {}

    // Kalibrasyon sırasında veritabanındaki gerçek PUBLISHED besine bağlanmış, gramajı ayarlanabilir kalem.
    private static final class ResolvedItem {
        final String categoryKey;
        final Food food;
        double grams;
        final char role;

        ResolvedItem(String categoryKey, Food food, double grams, char role) {
            this.categoryKey = categoryKey;
            this.food = food;
            this.grams = grams;
            this.role = role;
        }
    }

    // Bir sunum profilinin 7 günlük menü, su, kilo ve favori planını tutan değişmez yapı.
    private record PresentationPlan(
            String label,
            boolean lactoseFree,
            List<List<SeedItem>> weekMenus,
            List<SeedItem> todayMenu,
            int[] dailyKcalDeltas,
            Integer pastSurplusKcal,
            int todayRemainingKcal,
            Double todayRemainingProtein,
            int[] weekWaterMl,
            int todayWaterMl,
            int[] weightDayOffsets,
            double[] weightKgs,
            String[] weightNotes,
            List<String> favoriteFoodNames
    ) {}

    private static SeedItem item(String categoryKey, String foodName, double grams) {
        return new SeedItem(categoryKey, foodName, grams, ROLE_FIXED);
    }

    private static SeedItem carbFlex(String categoryKey, String foodName, double grams) {
        return new SeedItem(categoryKey, foodName, grams, ROLE_CARB_FLEX);
    }

    private static SeedItem proteinFlex(String categoryKey, String foodName, double grams) {
        return new SeedItem(categoryKey, foodName, grams, ROLE_PROTEIN_FLEX);
    }

    private static final List<List<SeedItem>> FAT_LOSS_WEEK_MENUS = List.of(
            // Pazartesi
            List.of(
                item(CAT_KAHVALTI, "Menemen (Domatesli Biberli)", 300),
                item(CAT_KAHVALTI, "Tam Buğday Ekmeği", 80),
                item(CAT_KAHVALTI, "Domates (Taze)", 100),
                item(CAT_KAHVALTI, "Salatalık (Çiğ)", 100),
                item(CAT_KAHVALTI, "Demleme Siyah Çay (Şekersiz)", 200),
                item(CAT_OGLE, "Tavuk Göğsü (Izgara / Yağsız)", 160),
                carbFlex(CAT_OGLE, "Haşlanmış Esmer (Kepekli) Pirinç", 180),
                item(CAT_OGLE, "Mevsim Yeşillikleri Salatası (Zeytinyağlı)", 150),
                item(CAT_ARA, "Kırmızı Elma", 180),
                item(CAT_ARA, "Çiğ Badem", 25),
                item(CAT_AKSAM, "Kıymalı Mercimek Yemeği (Yeşil Mercimek)", 350),
                item(CAT_AKSAM, "Domatesli Bulgur Pilavı", 150),
                item(CAT_AKSAM, "Zeytinyağlı Çoban Salata", 150)
            ),
            // Salı
            List.of(
                carbFlex(CAT_KAHVALTI, "Yulaf Ezmesi (Kuru)", 70),
                item(CAT_KAHVALTI, "Laktozsuz Yarım Yağlı Süt", 250),
                item(CAT_KAHVALTI, "Yerli Muz (Anamur)", 120),
                item(CAT_KAHVALTI, "Ceviz İçi", 15),
                item(CAT_KAHVALTI, "Haşlanmış Yumurta (Tam)", 100),
                item(CAT_OGLE, "Ton Balıklı Akdeniz Salatası", 300),
                item(CAT_OGLE, "Tam Buğday Ekmeği", 70),
                item(CAT_ARA, "Humus (Tahinli Nohut Ezmesi)", 80),
                item(CAT_ARA, "Taze Havuç", 100),
                item(CAT_AKSAM, "Fırında Patatesli Tavuk Baget", 400),
                item(CAT_AKSAM, "Zeytinyağlı Çoban Salata", 200)
            ),
            // Çarşamba
            List.of(
                item(CAT_KAHVALTI, "Sebzeli Omlet (Biber, Domates, Maydanoz)", 250),
                item(CAT_KAHVALTI, "Çavdar Ekmeği", 70),
                item(CAT_KAHVALTI, "Siyah Zeytin (Orta Yağlı)", 30),
                item(CAT_KAHVALTI, "Domates (Taze)", 100),
                item(CAT_KAHVALTI, "Demleme Yeşil Çay (Şekersiz)", 200),
                item(CAT_OGLE, "Etli Kuru Fasulye Yemeği", 300),
                carbFlex(CAT_OGLE, "Haşlanmış Basmati Pirinç", 150),
                item(CAT_OGLE, "Zeytinyağlı Çoban Salata", 150),
                item(CAT_ARA, "Portakal", 200),
                item(CAT_ARA, "Çiğ Fındık İçi", 20),
                item(CAT_AKSAM, "Levrek (Izgara)", 220),
                item(CAT_AKSAM, "Haşlanmış Patates (Kabuksuz)", 200),
                item(CAT_AKSAM, "Taze Roka", 80),
                item(CAT_AKSAM, "Natürel Sızma Zeytinyağı", 10)
            ),
            // Perşembe
            List.of(
                item(CAT_KAHVALTI, "Haşlanmış Yumurta (Tam)", 120),
                item(CAT_KAHVALTI, "Taze Avokado", 70),
                item(CAT_KAHVALTI, "Ekşi Mayalı Köy Ekmeği", 80),
                item(CAT_KAHVALTI, "Domates (Taze)", 100),
                item(CAT_KAHVALTI, "Salatalık (Çiğ)", 80),
                item(CAT_OGLE, "Tavuk Şiş (Izgara)", 180),
                carbFlex(CAT_OGLE, "Haşlanmış Pilavlık Bulgur (Sade)", 200),
                item(CAT_OGLE, "Acılı Ezme (Antep Usulü)", 80),
                item(CAT_ARA, "Kivi", 150),
                item(CAT_ARA, "Kabak Çekirdeği İçi (Çiğ)", 20),
                item(CAT_AKSAM, "Etli Nohut Yemeği", 350),
                item(CAT_AKSAM, "Haşlanmış Esmer (Kepekli) Pirinç", 150),
                item(CAT_AKSAM, "Mevsim Yeşillikleri Salatası (Zeytinyağlı)", 150)
            ),
            // Cuma
            List.of(
                carbFlex(CAT_KAHVALTI, "Yulaf Ezmesi (Kuru)", 60),
                item(CAT_KAHVALTI, "Şekersiz Badem Sütü", 250),
                item(CAT_KAHVALTI, "Taze Çilek", 150),
                item(CAT_KAHVALTI, "Chia Tohumu", 15),
                item(CAT_KAHVALTI, "Yumurta Akı (Haşlanmış)", 120),
                item(CAT_KAHVALTI, "Haşlanmış Yumurta (Tam)", 50),
                item(CAT_OGLE, "Izgara Tavuklu Yeşil Salata", 350),
                item(CAT_OGLE, "Tam Buğday Lavaş", 60),
                item(CAT_ARA, "Yerli Muz (Anamur)", 120),
                item(CAT_ARA, "%100 Şekersiz Doğal Fıstık Ezmesi", 20),
                item(CAT_AKSAM, "Somon Fileto (Izgara / Fırın)", 170),
                item(CAT_AKSAM, "Fırında Baharatlı Patates (Az Yağlı)", 200),
                item(CAT_AKSAM, "Buharda Haşlanmış Brokoli", 150)
            ),
            // Cumartesi
            List.of(
                item(CAT_KAHVALTI, "Sahanda Yumurta (Az Yağlı)", 120),
                item(CAT_KAHVALTI, "Bazlama (Ev Tipi)", 80),
                item(CAT_KAHVALTI, "Domates (Taze)", 100),
                item(CAT_KAHVALTI, "Yeşil Sivri Biber (Taze)", 50),
                item(CAT_KAHVALTI, "Siyah Zeytin (Orta Yağlı)", 25),
                item(CAT_KAHVALTI, "Sade Türk Kahvesi (Şekersiz)", 100),
                item(CAT_OGLE, "Et Döner Dürüm (Lavaşta)", 250),
                item(CAT_OGLE, "Zeytinyağlı Çoban Salata", 150),
                item(CAT_ARA, "Mandalina", 200),
                item(CAT_ARA, "Çiğ Kaju Fıstığı", 20),
                item(CAT_AKSAM, "Hindi Göğsü (Izgara)", 180),
                carbFlex(CAT_AKSAM, "Haşlanmış Kinoa", 150),
                item(CAT_AKSAM, "Kabak (Izgara / Sote)", 150)
            ),
            // Pazar
            List.of(
                item(CAT_KAHVALTI, "Menemen (Domatesli Biberli)", 250),
                item(CAT_KAHVALTI, "Ekşi Mayalı Köy Ekmeği", 70),
                item(CAT_KAHVALTI, "Taze Avokado", 50),
                item(CAT_KAHVALTI, "Salatalık (Çiğ)", 100),
                item(CAT_KAHVALTI, "Demleme Siyah Çay (Şekersiz)", 200),
                item(CAT_OGLE, "Izgara Dana Köfte (Ev Yapımı)", 180),
                carbFlex(CAT_OGLE, "Haşlanmış Pilavlık Bulgur (Sade)", 150),
                item(CAT_OGLE, "Közlenmiş Patlıcan (Sade)", 100),
                item(CAT_OGLE, "Mevsim Yeşillikleri Salatası (Zeytinyağlı)", 100),
                item(CAT_ARA, "Armut (Deveci / Ankara)", 180),
                item(CAT_ARA, "Ceviz İçi", 15),
                item(CAT_AKSAM, "Kırmızı Mercimek Çorbası", 300),
                item(CAT_AKSAM, "Tavuk Sote (Sebzeli)", 280),
                item(CAT_AKSAM, "Kepekli Ekmek", 40)
            )
    );

    // Bugün: yalnızca Kahvaltı + Öğle + hafif Ara Öğün (Akşam Yemeği boş bırakılır).
    private static final List<SeedItem> FAT_LOSS_TODAY_MENU = List.of(
            item(CAT_KAHVALTI, "Haşlanmış Yumurta (Tam)", 120),
            item(CAT_KAHVALTI, "Yumurta Akı (Haşlanmış)", 90),
            item(CAT_KAHVALTI, "Tam Buğday Ekmeği", 100),
            item(CAT_KAHVALTI, "Taze Avokado", 50),
            item(CAT_KAHVALTI, "Domates (Taze)", 100),
            item(CAT_KAHVALTI, "Salatalık (Çiğ)", 100),
            item(CAT_KAHVALTI, "Demleme Siyah Çay (Şekersiz)", 200),
            proteinFlex(CAT_OGLE, "Tavuk Göğsü (Izgara / Yağsız)", 180),
            carbFlex(CAT_OGLE, "Haşlanmış Basmati Pirinç", 200),
            item(CAT_OGLE, "Zeytinyağlı Çoban Salata", 200),
            item(CAT_ARA, "Yerli Muz (Anamur)", 150),
            item(CAT_ARA, "Çiğ Badem", 20)
    );

    private static final List<List<SeedItem>> BULK_WEEK_MENUS = List.of(
            // Pazartesi
            List.of(
                item(CAT_KAHVALTI, "Yulaf Ezmesi (Kuru)", 100),
                item(CAT_KAHVALTI, "Tam Yağlı İnek Sütü", 300),
                item(CAT_KAHVALTI, "Yerli Muz (Anamur)", 150),
                item(CAT_KAHVALTI, "%100 Şekersiz Doğal Fıstık Ezmesi", 30),
                item(CAT_KAHVALTI, "Doğal Çiçek Balı", 20),
                item(CAT_OGLE, "Tavuk Göğsü (Izgara / Yağsız)", 120),
                carbFlex(CAT_OGLE, "Haşlanmış Beyaz Pirinç (Sade)", 350),
                item(CAT_OGLE, "Mevsim Yeşillikleri Salatası (Zeytinyağlı)", 150),
                item(CAT_ANTRENMAN, "Whey Protein Konsantre Tozu (Çikolata / Vanilya)", 30),
                item(CAT_ANTRENMAN, "Yerli Muz (Anamur)", 120),
                item(CAT_ANTRENMAN, "Medine Hurması", 40),
                item(CAT_ARA, "Çiğ Badem", 40),
                item(CAT_ARA, "Kuru Kayısı (Gün Kurusu)", 50),
                item(CAT_AKSAM, "Dana Bonfile (Izgara)", 110),
                item(CAT_AKSAM, "Fırında Baharatlı Patates (Az Yağlı)", 350),
                item(CAT_AKSAM, "Buharda Haşlanmış Brokoli", 150),
                item(CAT_AKSAM, "Natürel Sızma Zeytinyağı", 10)
            ),
            // Salı
            List.of(
                item(CAT_KAHVALTI, "Sade İki Yumurtalı Omlet", 100),
                item(CAT_KAHVALTI, "Bazlama (Ev Tipi)", 120),
                item(CAT_KAHVALTI, "Tam Yağlı İnek Sütü", 250),
                item(CAT_KAHVALTI, "Doğal Çiçek Balı", 25),
                item(CAT_KAHVALTI, "Ceviz İçi", 20),
                item(CAT_OGLE, "Kıymalı Bolonez Soslu Makarna", 350),
                item(CAT_OGLE, "Ev Yapımı Cacık", 150),
                item(CAT_ANTRENMAN, "Whey Protein İzolatı (İzole Toz)", 25),
                item(CAT_ANTRENMAN, "Pirinç Patlağı (Sade Tuzsuz)", 40),
                item(CAT_ANTRENMAN, "Yerli Muz (Anamur)", 120),
                item(CAT_ARA, "Kuru İncir", 60),
                item(CAT_ARA, "Kavrulmuş Antep Fıstığı (İç)", 30),
                item(CAT_AKSAM, "Somon Fileto (Izgara / Fırın)", 130),
                carbFlex(CAT_AKSAM, "Haşlanmış Basmati Pirinç", 300),
                item(CAT_AKSAM, "Taze Roka", 80)
            ),
            // Çarşamba
            List.of(
                item(CAT_KAHVALTI, "Menemen (Domatesli Biberli)", 250),
                item(CAT_KAHVALTI, "Ekşi Mayalı Köy Ekmeği", 150),
                item(CAT_KAHVALTI, "Tam Yağlı İnek Sütü", 250),
                item(CAT_KAHVALTI, "Doğal Çiçek Balı", 20),
                item(CAT_OGLE, "Tavuk Şiş (Izgara)", 120),
                carbFlex(CAT_OGLE, "Domatesli Bulgur Pilavı", 350),
                item(CAT_OGLE, "Zeytinyağlı Çoban Salata", 200),
                item(CAT_OGLE, "Yayık Ayran (Köpüklü)", 300),
                item(CAT_ANTRENMAN, "Whey Protein Konsantre Tozu (Çikolata / Vanilya)", 30),
                item(CAT_ANTRENMAN, "Yulaf Ezmesi (Kuru)", 50),
                item(CAT_ANTRENMAN, "Yerli Muz (Anamur)", 150),
                item(CAT_ARA, "Çiğ Kaju Fıstığı", 40),
                item(CAT_ARA, "Medine Hurması", 40),
                item(CAT_AKSAM, "Etli Kuru Fasulye Yemeği", 300),
                item(CAT_AKSAM, "Haşlanmış Beyaz Pirinç (Sade)", 250)
            ),
            // Perşembe
            List.of(
                item(CAT_KAHVALTI, "Yulaf Ezmesi (Kuru)", 100),
                item(CAT_KAHVALTI, "Sade Doğal Kefir", 200),
                item(CAT_KAHVALTI, "Taze Çilek", 150),
                item(CAT_KAHVALTI, "Chia Tohumu", 10),
                item(CAT_KAHVALTI, "Doğal Çiçek Balı", 20),
                item(CAT_OGLE, "Dana Kıyma (Az Yağlı %5 - Pişmiş)", 100),
                carbFlex(CAT_OGLE, "Haşlanmış Tam Buğday Makarna", 300),
                item(CAT_OGLE, "Sade Domates Salçası (Ev Tipi)", 20),
                item(CAT_OGLE, "Mevsim Yeşillikleri Salatası (Zeytinyağlı)", 150),
                item(CAT_OGLE, "Natürel Sızma Zeytinyağı", 10),
                item(CAT_ANTRENMAN, "Whey Protein İzolatı (İzole Toz)", 25),
                item(CAT_ANTRENMAN, "Yerli Muz (Anamur)", 150),
                item(CAT_ANTRENMAN, "Pirinç Patlağı (Sade Tuzsuz)", 40),
                item(CAT_ARA, "Medine Hurması", 40),
                item(CAT_ARA, "Kuru İncir", 60),
                item(CAT_ARA, "Ceviz İçi", 25),
                item(CAT_AKSAM, "Tavuk But (Derisiz Fırın)", 120),
                item(CAT_AKSAM, "Haşlanmış Beyaz Pirinç (Sade)", 250),
                item(CAT_AKSAM, "Kabak (Izgara / Sote)", 150),
                item(CAT_AKSAM, "Natürel Sızma Zeytinyağı", 10)
            ),
            // Cuma
            List.of(
                item(CAT_KAHVALTI, "Sahanda Yumurta (Az Yağlı)", 120),
                item(CAT_KAHVALTI, "Ezine Tam Yağlı Beyaz Peynir", 40),
                item(CAT_KAHVALTI, "Tam Buğday Ekmeği", 150),
                item(CAT_KAHVALTI, "Domates (Taze)", 150),
                item(CAT_KAHVALTI, "Tam Yağlı İnek Sütü", 250),
                item(CAT_KAHVALTI, "Doğal Çiçek Balı", 25),
                item(CAT_OGLE, "Etli Nohut Yemeği", 300),
                carbFlex(CAT_OGLE, "Haşlanmış Beyaz Pirinç (Sade)", 300),
                item(CAT_OGLE, "Ev Yapımı Cacık", 200),
                item(CAT_ANTRENMAN, "Whey Protein Konsantre Tozu (Çikolata / Vanilya)", 30),
                item(CAT_ANTRENMAN, "Medine Hurması", 50),
                item(CAT_ANTRENMAN, "Yerli Muz (Anamur)", 120),
                item(CAT_ARA, "Kuru Kayısı (Gün Kurusu)", 50),
                item(CAT_ARA, "Şekersiz Granola (Yulaflı Kuruyemişli)", 60),
                item(CAT_AKSAM, "Palamut (Fırında / Izgara)", 150),
                item(CAT_AKSAM, "Haşlanmış Patates (Kabuksuz)", 350),
                item(CAT_AKSAM, "Taze Roka", 80)
            ),
            // Cumartesi
            List.of(
                item(CAT_KAHVALTI, "Yulaf Ezmesi (Kuru)", 100),
                item(CAT_KAHVALTI, "Tam Yağlı İnek Sütü", 300),
                item(CAT_KAHVALTI, "Yerli Muz (Anamur)", 120),
                item(CAT_KAHVALTI, "%100 Şekersiz Doğal Fıstık Ezmesi", 30),
                item(CAT_OGLE, "Adana Kebap (Porsiyon - Pide & Garnitürsüz Et)", 140),
                item(CAT_OGLE, "Lavaş Ekmeği (İnce Buğday)", 120),
                item(CAT_OGLE, "Zeytinyağlı Çoban Salata", 200),
                item(CAT_OGLE, "Yayık Ayran (Köpüklü)", 250),
                item(CAT_ANTRENMAN, "Whey Protein İzolatı (İzole Toz)", 25),
                item(CAT_ANTRENMAN, "Yerli Muz (Anamur)", 120),
                item(CAT_ANTRENMAN, "Pirinç Patlağı (Sade Tuzsuz)", 40),
                item(CAT_ARA, "Çiğ Badem", 40),
                item(CAT_ARA, "Kuru Üzüm (Çekirdeksiz)", 50),
                item(CAT_AKSAM, "Hindi Göğsü (Izgara)", 100),
                carbFlex(CAT_AKSAM, "Haşlanmış Basmati Pirinç", 350),
                item(CAT_AKSAM, "Buharda Haşlanmış Brokoli", 150)
            ),
            // Pazar
            List.of(
                item(CAT_KAHVALTI, "Sade İki Yumurtalı Omlet", 120),
                item(CAT_KAHVALTI, "Ekşi Mayalı Köy Ekmeği", 150),
                item(CAT_KAHVALTI, "Domates (Taze)", 150),
                item(CAT_KAHVALTI, "Tam Yağlı İnek Sütü", 250),
                item(CAT_KAHVALTI, "Üzüm Pekmezi", 25),
                item(CAT_OGLE, "Dana Kuşbaşı (Haşlama / Yağsız)", 110),
                carbFlex(CAT_OGLE, "Haşlanmış Beyaz Pirinç (Sade)", 350),
                item(CAT_OGLE, "Zeytinyağlı Taze Fasulye", 200),
                item(CAT_ANTRENMAN, "Whey Protein Konsantre Tozu (Çikolata / Vanilya)", 30),
                item(CAT_ANTRENMAN, "Yulaf Ezmesi (Kuru)", 50),
                item(CAT_ANTRENMAN, "Yerli Muz (Anamur)", 150),
                item(CAT_ANTRENMAN, "Doğal Çiçek Balı", 20),
                item(CAT_ARA, "Ceviz İçi", 30),
                item(CAT_ARA, "Kuru Kayısı (Gün Kurusu)", 50),
                item(CAT_AKSAM, "Izgara Dana Köfte (Ev Yapımı)", 130),
                item(CAT_AKSAM, "Haşlanmış Pilavlık Bulgur (Sade)", 300),
                item(CAT_AKSAM, "Mevsim Yeşillikleri Salatası (Zeytinyağlı)", 150)
            )
    );

    // Bugün: Kahvaltı + Öğle + Antrenman Sonrası (Akşam Yemeği boş bırakılır).
    private static final List<SeedItem> BULK_TODAY_MENU = List.of(
            item(CAT_KAHVALTI, "Yulaf Ezmesi (Kuru)", 120),
            item(CAT_KAHVALTI, "Tam Yağlı İnek Sütü", 300),
            item(CAT_KAHVALTI, "Yerli Muz (Anamur)", 150),
            item(CAT_KAHVALTI, "%100 Şekersiz Doğal Fıstık Ezmesi", 35),
            item(CAT_KAHVALTI, "Doğal Çiçek Balı", 25),
            item(CAT_KAHVALTI, "Ceviz İçi", 20),
            item(CAT_OGLE, "Tavuk Göğsü (Izgara / Yağsız)", 100),
            carbFlex(CAT_OGLE, "Haşlanmış Basmati Pirinç", 350),
            item(CAT_OGLE, "Mevsim Yeşillikleri Salatası (Zeytinyağlı)", 150),
            item(CAT_OGLE, "Natürel Sızma Zeytinyağı", 10),
            item(CAT_ANTRENMAN, "Whey Protein Konsantre Tozu (Çikolata / Vanilya)", 25),
            item(CAT_ANTRENMAN, "Yerli Muz (Anamur)", 120),
            item(CAT_ANTRENMAN, "Medine Hurması", 50),
            item(CAT_ANTRENMAN, "Pirinç Patlağı (Sade Tuzsuz)", 30),
            item(CAT_ANTRENMAN, "Kuru Üzüm (Çekirdeksiz)", 40)
    );

    // Yağ yakımı profilinde bugünden önceki günlere dağıtılan ham sapma kalıbı (toplam fazla daha sonra +320 kcal'e normalize edilir).
    private static final int[] FAT_LOSS_PAST_PATTERN = {180, -90, 140, -60, 110, 40, 0};
    // Yağ yakımı profilinde bugünden sonraki günler için hedef etrafındaki küçük doğal sapmalar.
    private static final int[] FAT_LOSS_FUTURE_DELTAS = {-60, 50, -30, 80, -45, 25, -20};
    // Hacim profilinde (Calorie Banking kapalı) her gün için hedef etrafındaki doğal sapmalar.
    private static final int[] BULK_DAILY_DELTAS = {-110, 70, -40, 130, -80, 55, 15};
    private static final int FAT_LOSS_PAST_SURPLUS_KCAL = 320;

    private PresentationPlan fatLossPlan() {
        return new PresentationPlan(
                "Yağ Yakımı & Dengeli Beslenme",
                true,
                FAT_LOSS_WEEK_MENUS,
                FAT_LOSS_TODAY_MENU,
                FAT_LOSS_FUTURE_DELTAS,
                FAT_LOSS_PAST_SURPLUS_KCAL,
                620,
                47.0,
                new int[]{2400, 2850, 2250, 3100, 2650, 2200, 2750},
                1500,
                new int[]{-28, -22, -16, -11, -5, 0},
                new double[]{80.8, 80.2, 79.7, 79.2, 78.8, 78.4},
                new String[]{
                        "Programın ilk tartısı – sabah aç karnına",
                        "İlk hafta: ödem atıldı, su tüketimi arttı",
                        "Haftada 4 gün kardiyo + yürüyüş rutini",
                        "Laktozsuz kahvaltı düzenine tam uyum",
                        "Akşam karbonhidratı azaltıldı, enerji yerinde",
                        "Güncel ölçüm – hedefe 7.4 kg kaldı"
                },
                List.of(
                        "Haşlanmış Yumurta (Tam)",
                        "Tavuk Göğsü (Izgara / Yağsız)",
                        "Yulaf Ezmesi (Kuru)",
                        "Şekersiz Badem Sütü",
                        "Taze Avokado"
                )
        );
    }

    private PresentationPlan bulkPlan() {
        return new PresentationPlan(
                "Kas Yapımı & Hacim Kazanma (Bulk)",
                false,
                BULK_WEEK_MENUS,
                BULK_TODAY_MENU,
                BULK_DAILY_DELTAS,
                null,
                750,
                null,
                new int[]{3250, 2900, 3500, 3100, 2750, 3350, 3000},
                2250,
                new int[]{-28, -22, -16, -11, -5, 0},
                new double[]{72.4, 72.8, 73.2, 73.6, 74.1, 74.5},
                new String[]{
                        "Bulk dönemi başlangıç ölçümü",
                        "Kalori fazlası +350 kcal'e sabitlendi",
                        "Squat ve bench press'te yeni kişisel rekor",
                        "Antrenman sonrası öğünü düzenli hale geldi",
                        "Haftalık artış hedef aralıkta (~0.4 kg)",
                        "Güncel ölçüm – hedefe 6.5 kg kaldı"
                },
                List.of(
                        "Whey Protein Konsantre Tozu (Çikolata / Vanilya)",
                        "Haşlanmış Basmati Pirinç",
                        "Somon Fileto (Izgara / Fırın)",
                        "%100 Şekersiz Doğal Fıstık Ezmesi",
                        "Yerli Muz (Anamur)"
                )
        );
    }

    private OnboardingRequest fatLossOnboardingRequest() {
        OnboardingRequest req = new OnboardingRequest();
        req.setGender(Gender.MALE);
        req.setAge(23);
        req.setHeight(176.0);
        req.setCurrentWeight(78.4);
        req.setTargetWeight(71.0);
        req.setGoal(Goal.LOSE_WEIGHT);
        req.setPace(Pace.BALANCED);
        req.setActivityFrequency(ActivityFrequency.DAYS_3_5);
        req.setActivityIntensity(ActivityIntensity.MODERATE_RUN);
        req.setConditionLevel(ConditionLevel.INTERMEDIATE);
        req.setAllergies(Set.of("LAKTOZ"));
        req.setChronicConditions(Set.of());
        req.setCalorieBankingEnabled(true);
        return req;
    }

    private OnboardingRequest bulkOnboardingRequest() {
        OnboardingRequest req = new OnboardingRequest();
        req.setGender(Gender.MALE);
        req.setAge(25);
        req.setHeight(182.0);
        req.setCurrentWeight(74.5);
        req.setTargetWeight(81.0);
        req.setGoal(Goal.GAIN_WEIGHT);
        req.setPace(Pace.BALANCED);
        req.setActivityFrequency(ActivityFrequency.DAYS_6_7);
        req.setActivityIntensity(ActivityIntensity.ADVANCED_WEIGHT);
        req.setConditionLevel(ConditionLevel.ADVANCED);
        req.setAllergies(Set.of());
        req.setChronicConditions(Set.of("YUKSEK_TANSIYON"));
        req.setCalorieBankingEnabled(false);
        return req;
    }

    // Demo kullanıcı, hızlı giriş kullanıcısı ve demo yönetici için profil + özel öğün kategorisini (yalnızca eksikse) oluşturur.
    private void seedPresentationProfiles() {
        userRepository.findByEmail(DEMO_EMAIL).ifPresent(u -> ensureProfile(u, fatLossOnboardingRequest()));
        userRepository.findByEmail(QUICK_LOGIN_USER_EMAIL).ifPresent(u -> ensureProfile(u, fatLossOnboardingRequest()));
        userRepository.findByEmail(ADMIN_EMAIL).ifPresent(admin -> {
            ensureProfile(admin, bulkOnboardingRequest());
            ensureCustomCategory(admin, POST_WORKOUT_CATEGORY_NAME, 5);
        });
    }

    private void ensureProfile(User user, OnboardingRequest request) {
        if (userProfileRepository.findByUserId(user.getId()).isPresent()) {
            return;
        }
        mealCategoryService.ensureDefaultCategoriesForUser(user);
        userProfileService.saveOnboarding(user, request);
    }

    // Kategori (aktif ya da kullanıcı tarafından silinmiş) daha önce hiç oluşturulmadıysa ekler; silinmiş kategori yeniden canlandırılmaz.
    private void ensureCustomCategory(User user, String name, int displayOrder) {
        boolean everCreated = userMealCategoryRepository.findByUserIdOrderByDisplayOrderAsc(user.getId()).stream()
                .anyMatch(c -> c.getName() != null && c.getName().trim().equalsIgnoreCase(name));
        if (everCreated) {
            return;
        }
        UserMealCategory category = userMealCategoryRepository.save(
                new UserMealCategory(user, name, null, displayOrder, true, false)
        );
        category.setLegacyCode("CUSTOM_" + category.getId());
        userMealCategoryRepository.save(category);
    }

    // Her sunum hesabı için 7 günlük öğün, su, kilo geçmişi ve favori verisini alan bazında idempotent biçimde üretir.
    private void seedPresentationWeekData() {
        Map<String, Food> publishedByName = new HashMap<>();
        for (Food f : foodRepository.findByStatusOrderByIdAsc(FoodStatus.PUBLISHED)) {
            publishedByName.putIfAbsent(normalizeFoodName(f.getName()), f);
        }
        if (publishedByName.isEmpty()) {
            logger.warn("[DataInitializer] PUBLISHED besin bulunamadı; sunum verisi atlandı.");
            return;
        }

        PresentationPlan fatLoss = fatLossPlan();
        PresentationPlan bulk = bulkPlan();
        userRepository.findByEmail(DEMO_EMAIL).ifPresent(u -> seedPresentationForUser(u, fatLoss, publishedByName));
        userRepository.findByEmail(QUICK_LOGIN_USER_EMAIL).ifPresent(u -> seedPresentationForUser(u, fatLoss, publishedByName));
        userRepository.findByEmail(ADMIN_EMAIL).ifPresent(u -> seedPresentationForUser(u, bulk, publishedByName));
    }

    private void seedPresentationForUser(User user, PresentationPlan plan, Map<String, Food> foods) {
        Optional<UserProfile> profileOpt = userProfileRepository.findByUserId(user.getId());
        if (profileOpt.isEmpty()) {
            return;
        }
        UserProfile profile = profileOpt.get();
        LocalDate today = LocalDate.now();
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate sunday = monday.plusDays(6);

        seedWeekMeals(user, profile, plan, foods, today, monday, sunday);
        seedWeekWater(user, plan, today, monday, sunday);
        seedWeightHistory(user, plan, today);
        seedFavorites(user, plan, foods);
    }

    private void seedWeekMeals(User user, UserProfile profile, PresentationPlan plan, Map<String, Food> foods,
                               LocalDate today, LocalDate monday, LocalDate sunday) {
        if (!mealLogRepository.findByUserIdAndDateBetween(user.getId(), monday, sunday).isEmpty()) {
            return;
        }
        mealCategoryService.ensureDefaultCategoriesForUser(user);

        int baseKcal = profile.getTargetKcal() != null && profile.getTargetKcal() > 0 ? profile.getTargetKcal() : 2000;
        double baseProtein = profile.getTargetProteinGrams() != null ? profile.getTargetProteinGrams() : 120.0;
        int todayIndex = (int) ChronoUnit.DAYS.between(monday, today);

        // 1) Bugünden önceki günler (Calorie Banking yalnızca bu günlerin sapmasını hesaba katar).
        double pastShift = 0.0;
        if (plan.pastSurplusKcal() != null && todayIndex > 0) {
            int rawSum = 0;
            for (int d = 0; d < todayIndex; d++) {
                rawSum += FAT_LOSS_PAST_PATTERN[d];
            }
            pastShift = (plan.pastSurplusKcal() - rawSum) / (double) todayIndex;
        }
        double minDay = Double.MAX_VALUE;
        double maxDay = 0.0;
        for (int d = 0; d < todayIndex; d++) {
            double target = plan.pastSurplusKcal() != null
                    ? Math.round(baseKcal + FAT_LOSS_PAST_PATTERN[d] + pastShift)
                    : baseKcal + plan.dailyKcalDeltas()[d];
            double kcal = persistDay(user, monday.plusDays(d), plan.weekMenus().get(d), foods, plan.lactoseFree(), target, null);
            minDay = Math.min(minDay, kcal);
            maxDay = Math.max(maxDay, kcal);
        }

        // 2) Bugün: geçmiş günler kaydedildikten sonra gerçek etkin hedef (Calorie Banking dahil) servis üzerinden okunur.
        int effectiveTarget = calorieBankingService.calculateCalorieBanking(user, today).getEffectiveTargetKcal();
        Double todayProteinTarget = plan.todayRemainingProtein() != null ? baseProtein - plan.todayRemainingProtein() : null;
        List<ResolvedItem> todayItems = calibrate(plan.todayMenu(), foods, plan.lactoseFree(),
                effectiveTarget - plan.todayRemainingKcal(), todayProteinTarget);
        persistResolvedDay(user, today, todayItems);
        double todayKcal = sumKcal(todayItems);
        double todayProtein = sumProtein(todayItems);

        // 3) Bugünden sonraki günler (haftanın tamamı dolu görünsün diye planlanmış menüler).
        for (int d = todayIndex + 1; d < 7; d++) {
            double kcal = persistDay(user, monday.plusDays(d), plan.weekMenus().get(d), foods, plan.lactoseFree(),
                    baseKcal + plan.dailyKcalDeltas()[d], null);
            minDay = Math.min(minDay, kcal);
            maxDay = Math.max(maxDay, kcal);
        }

        String msg = String.format(Locale.ROOT,
                "[DataInitializer] Sunum verisi (%s) -> %s | Hedef: %d kcal / %.1f g protein | Diğer 6 gün: %.0f-%.0f kcal | "
                        + "Bugün: %.0f kcal tüketildi, etkin hedef %d kcal, kalan %.0f kcal / %.1f g protein",
                plan.label(), user.getEmail(), baseKcal, baseProtein,
                minDay == Double.MAX_VALUE ? 0.0 : minDay, maxDay,
                todayKcal, effectiveTarget, effectiveTarget - todayKcal, baseProtein - todayProtein);
        logger.info(msg);
        System.out.println(msg);
    }

    private double persistDay(User user, LocalDate date, List<SeedItem> menu, Map<String, Food> foods,
                              boolean lactoseFree, double targetKcal, Double targetProtein) {
        List<ResolvedItem> items = calibrate(menu, foods, lactoseFree, targetKcal, targetProtein);
        persistResolvedDay(user, date, items);
        return sumKcal(items);
    }

    // Menüyü PUBLISHED besinlere bağlar ve gramajları hedef kaloriye (opsiyonel olarak protein hedefine) göre deterministik biçimde ayarlar.
    private List<ResolvedItem> calibrate(List<SeedItem> menu, Map<String, Food> foods, boolean lactoseFree,
                                         double targetKcal, Double targetProtein) {
        List<ResolvedItem> items = new ArrayList<>();
        for (SeedItem s : menu) {
            Food food = foods.get(normalizeFoodName(s.foodName()));
            if (food == null) {
                logger.warn("[DataInitializer] Sunum menüsündeki besin PUBLISHED havuzunda bulunamadı, atlandı: {}", s.foodName());
                continue;
            }
            if (lactoseFree && food.getAllergens() != null && food.getAllergens().contains("LAKTOZ")) {
                logger.warn("[DataInitializer] Laktoz içeren besin laktozsuz profilden çıkarıldı: {}", s.foodName());
                continue;
            }
            items.add(new ResolvedItem(s.categoryKey(), food, s.grams(), s.role()));
        }
        if (items.isEmpty()) {
            return items;
        }

        ResolvedItem carbFlex = items.stream().filter(i -> i.role == ROLE_CARB_FLEX).findFirst().orElse(null);
        ResolvedItem proteinFlex = items.stream().filter(i -> i.role == ROLE_PROTEIN_FLEX).findFirst().orElse(null);

        if (targetProtein != null && carbFlex != null && proteinFlex != null) {
            // İki bilinmeyenli doğrusal çözüm: protein kaynağı + karbonhidrat kaynağı gramajı birlikte ayarlanır.
            double dP = targetProtein - sumProtein(items);
            double dK = targetKcal - sumKcal(items);
            double a = safeZero(proteinFlex.food.getProtein()) / 100.0;
            double b = safeZero(carbFlex.food.getProtein()) / 100.0;
            double c = safeZero(proteinFlex.food.getKcal()) / 100.0;
            double d = safeZero(carbFlex.food.getKcal()) / 100.0;
            double det = a * d - b * c;
            if (Math.abs(det) > 1e-9) {
                double x = (dP * d - b * dK) / det;
                double y = (a * dK - c * dP) / det;
                proteinFlex.grams = clamp(Math.round(proteinFlex.grams + x), 40, 400);
                carbFlex.grams = clamp(Math.round(carbFlex.grams + y), 40, 400);
            }
            return items;
        }

        double startKcal = sumKcal(items);
        double factor = startKcal > 0 ? clamp(targetKcal / startKcal, 0.85, 1.20) : 1.0;
        for (ResolvedItem i : items) {
            i.grams = Math.max(5.0, Math.round((i.grams * factor) / 5.0) * 5.0);
        }
        if (carbFlex != null && safeZero(carbFlex.food.getKcal()) > 0) {
            double residual = targetKcal - sumKcal(items);
            double kcalPerGram = safeZero(carbFlex.food.getKcal()) / 100.0;
            carbFlex.grams = clamp(Math.round(carbFlex.grams + residual / kcalPerGram), 30, 450);
        }
        return items;
    }

    // Kalemleri öğün kategorilerine göre gruplayıp MealLog + MealItem olarak kaydeder (MealService ile birebir aynı besin ölçekleme).
    private void persistResolvedDay(User user, LocalDate date, List<ResolvedItem> items) {
        Map<String, List<ResolvedItem>> byCategory = new LinkedHashMap<>();
        for (ResolvedItem i : items) {
            byCategory.computeIfAbsent(i.categoryKey, k -> new ArrayList<>()).add(i);
        }
        for (Map.Entry<String, List<ResolvedItem>> entry : byCategory.entrySet()) {
            UserMealCategory category = resolveSeedCategory(user, entry.getKey());
            if (category == null) {
                continue;
            }
            MealLog log = new MealLog(user, date, category);
            for (ResolvedItem i : entry.getValue()) {
                MealItem mi = new MealItem();
                mi.setFood(i.food);
                mi.setQuantity(i.grams);
                mi.setGrams(i.grams);
                mi.setPortionType(PortionType.GRAMS);
                mi.setPortionLabel(formatGrams(i.grams));
                applyScaledNutrition(mi, i.food, i.grams);
                log.addItem(mi);
            }
            mealLogRepository.save(log);
        }
    }

    private UserMealCategory resolveSeedCategory(User user, String key) {
        if (CAT_ANTRENMAN.equals(key)) {
            Optional<UserMealCategory> custom = userMealCategoryRepository
                    .findByUserIdAndNameIgnoreCaseAndIsActiveTrue(user.getId(), POST_WORKOUT_CATEGORY_NAME);
            if (custom.isPresent()) {
                return custom.get();
            }
            key = CAT_ARA;
        }
        return userMealCategoryRepository.findByUserIdAndLegacyCode(user.getId(), key).orElse(null);
    }

    // MealService.applyCalculatedNutrition ile aynı formül: değer = round1(100g değeri × gram / 100); makro + lif + 12 vitamin/mineral.
    private void applyScaledNutrition(MealItem item, Food food, double grams) {
        double m = grams / 100.0;
        item.setCalculatedKcal(round1(safeZero(food.getKcal()) * m));
        item.setCalculatedProtein(round1(safeZero(food.getProtein()) * m));
        item.setCalculatedCarbs(round1(safeZero(food.getCarbs()) * m));
        item.setCalculatedFat(round1(safeZero(food.getFat()) * m));
        item.setCalculatedFiber(round1(safeZero(food.getFiber()) * m));

        item.setCalculatedVitaminA(round1(safeZero(food.getVitaminA()) * m));
        item.setCalculatedVitaminC(round1(safeZero(food.getVitaminC()) * m));
        item.setCalculatedVitaminD(round1(safeZero(food.getVitaminD()) * m));
        item.setCalculatedVitaminE(round1(safeZero(food.getVitaminE()) * m));
        item.setCalculatedVitaminB12(round1(safeZero(food.getVitaminB12()) * m));
        item.setCalculatedFolate(round1(safeZero(food.getFolate()) * m));

        item.setCalculatedCalcium(round1(safeZero(food.getCalcium()) * m));
        item.setCalculatedIron(round1(safeZero(food.getIron()) * m));
        item.setCalculatedMagnesium(round1(safeZero(food.getMagnesium()) * m));
        item.setCalculatedPotassium(round1(safeZero(food.getPotassium()) * m));
        item.setCalculatedZinc(round1(safeZero(food.getZinc()) * m));
        item.setCalculatedSodium(round1(safeZero(food.getSodium()) * m));
    }

    private void seedWeekWater(User user, PresentationPlan plan, LocalDate today, LocalDate monday, LocalDate sunday) {
        if (!waterLogRepository.findByUserIdAndDateBetween(user.getId(), monday, sunday).isEmpty()) {
            return;
        }
        List<WaterLog> logs = new ArrayList<>();
        for (int d = 0; d < 7; d++) {
            LocalDate date = monday.plusDays(d);
            int ml = date.equals(today) ? plan.todayWaterMl() : plan.weekWaterMl()[d];
            WaterLog log = new WaterLog(user, date, 0);
            log.setCurrentMl(ml);
            logs.add(log);
        }
        waterLogRepository.saveAll(logs);
    }

    // Onboarding yalnızca bugünün kaydını oluşturur; kullanıcının gerçek geçmişi yoksa (≤1 kayıt) 4 haftalık trend tarih bazında upsert edilir.
    private void seedWeightHistory(User user, PresentationPlan plan, LocalDate today) {
        if (weightLogRepository.findByUserIdOrderByRecordedDateAsc(user.getId()).size() > 1) {
            return;
        }
        for (int i = 0; i < plan.weightKgs().length; i++) {
            LocalDate date = today.plusDays(plan.weightDayOffsets()[i]);
            double kg = plan.weightKgs()[i];
            String note = plan.weightNotes()[i];
            WeightLog log = weightLogRepository.findByUserIdAndRecordedDate(user.getId(), date)
                    .orElseGet(() -> new WeightLog(user, kg, date, note));
            log.setWeightKg(kg);
            log.setNote(note);
            weightLogRepository.save(log);
        }
    }

    private void seedFavorites(User user, PresentationPlan plan, Map<String, Food> foods) {
        if (!userFavoriteFoodRepository.findByUserIdOrderByIdDesc(user.getId()).isEmpty()) {
            return;
        }
        // Favoriler en yeni eklenen önce listelendiği için ters sırada kaydedilir; ekranda plan sırası korunur.
        List<String> names = new ArrayList<>(plan.favoriteFoodNames());
        Collections.reverse(names);
        for (String name : names) {
            Food food = foods.get(normalizeFoodName(name));
            if (food == null) {
                continue;
            }
            if (plan.lactoseFree() && food.getAllergens() != null && food.getAllergens().contains("LAKTOZ")) {
                continue;
            }
            if (!userFavoriteFoodRepository.existsByUserIdAndFoodId(user.getId(), food.getId())) {
                userFavoriteFoodRepository.save(new UserFavoriteFood(user, food));
            }
        }
    }

    private double sumKcal(List<ResolvedItem> items) {
        double total = 0.0;
        for (ResolvedItem i : items) {
            total += round1(safeZero(i.food.getKcal()) * i.grams / 100.0);
        }
        return total;
    }

    private double sumProtein(List<ResolvedItem> items) {
        double total = 0.0;
        for (ResolvedItem i : items) {
            total += round1(safeZero(i.food.getProtein()) * i.grams / 100.0);
        }
        return total;
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    private static double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private static String formatGrams(double grams) {
        return (grams == Math.rint(grams) ? String.valueOf((long) grams) : String.format(Locale.ROOT, "%.1f", grams)) + "g";
    }

    private double safeZero(Double v) {
        return v != null ? v : 0.0;
    }

    private String normalizeFoodName(String name) {
        if (name == null) {
            return "";
        }
        return name.trim().replaceAll("\\s+", " ").toLowerCase(TR_LOCALE);
    }
}

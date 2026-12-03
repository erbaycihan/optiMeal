package com.optimeal.service;

import com.optimeal.dto.*;
import com.optimeal.entity.*;
import com.optimeal.enums.Gender;
import com.optimeal.enums.MealType;
import com.optimeal.enums.PortionType;
import com.optimeal.repository.MealItemRepository;
import com.optimeal.repository.MealLogRepository;
import com.optimeal.repository.UserMealCategoryRepository;
import com.optimeal.repository.UserProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.*;

// Kullanıcının dinamik öğün kategorilerine göre günlük öğün kayıtlarını, güvenli gramaj bazlı besin ekleme/silme, kopyalama ve 12 mikro besinli günlük toplamları yöneten servistir.
@Service
public class MealService {

    private static final double MAX_SINGLE_ITEM_GRAMS = 5000.0;

    private final MealLogRepository mealLogRepository;
    private final MealItemRepository mealItemRepository;
    private final MealCategoryService mealCategoryService;
    private final UserMealCategoryRepository userMealCategoryRepository;
    private final FoodService foodService;
    private final UserProfileRepository userProfileRepository;
    private final WaterService waterService;
    private final CalorieBankingService calorieBankingService;
    private final MicronutrientReferenceHelper micronutrientReferenceHelper;

    public MealService(MealLogRepository mealLogRepository,
                       MealItemRepository mealItemRepository,
                       MealCategoryService mealCategoryService,
                       UserMealCategoryRepository userMealCategoryRepository,
                       FoodService foodService,
                       UserProfileRepository userProfileRepository,
                       WaterService waterService,
                       CalorieBankingService calorieBankingService,
                       MicronutrientReferenceHelper micronutrientReferenceHelper) {
        this.mealLogRepository = mealLogRepository;
        this.mealItemRepository = mealItemRepository;
        this.mealCategoryService = mealCategoryService;
        this.userMealCategoryRepository = userMealCategoryRepository;
        this.foodService = foodService;
        this.userProfileRepository = userProfileRepository;
        this.waterService = waterService;
        this.calorieBankingService = calorieBankingService;
        this.micronutrientReferenceHelper = micronutrientReferenceHelper;
    }

    // Seçilen tarihteki aktif öğün kategorilerini, o gün kayıt girilmiş pasif kategorileri ve makro + 12 mikro besin toplam/RDA özetlerini döndürür.
    @Transactional
    public DailyMealResponse getDailyMealSummary(User user, LocalDate date) {
        List<UserMealCategory> activeCategories = mealCategoryService.getActiveCategoryEntities(user);
        List<MealLog> logs = mealLogRepository.findByUserIdAndDate(user.getId(), date);

        Map<Long, List<MealLog>> logsByCategoryId = new LinkedHashMap<>();
        Map<Long, UserMealCategory> historicalInactiveCategories = new LinkedHashMap<>();

        for (MealLog log : logs) {
            UserMealCategory cat = ensureLogLinkedToCategory(user, log);
            if (cat == null) {
                continue;
            }
            logsByCategoryId.computeIfAbsent(cat.getId(), k -> new ArrayList<>()).add(log);

            if (!Boolean.TRUE.equals(cat.getIsActive()) && log.getItems() != null && !log.getItems().isEmpty()) {
                historicalInactiveCategories.putIfAbsent(cat.getId(), cat);
            }
        }

        List<UserMealCategory> orderedCategories = new ArrayList<>(activeCategories);
        List<UserMealCategory> sortedHistorical = new ArrayList<>(historicalInactiveCategories.values());
        sortedHistorical.sort(Comparator.comparingInt(c -> c.getDisplayOrder() != null ? c.getDisplayOrder() : Integer.MAX_VALUE));
        orderedCategories.addAll(sortedHistorical);

        List<MealGroupDto> mealGroups = new ArrayList<>();
        DailyTotalsDto totalConsumed = new DailyTotalsDto();

        for (UserMealCategory category : orderedCategories) {
            String dtoMealType = mealCategoryService.resolveDtoMealType(category);
            MealGroupDto group = new MealGroupDto(
                    category.getId(),
                    category.getName(),
                    category.getDisplayOrder(),
                    category.getIsActive(),
                    dtoMealType
            );

            List<MealLog> categoryLogs = logsByCategoryId.getOrDefault(category.getId(), List.of());
            if (!categoryLogs.isEmpty()) {
                group.setId(categoryLogs.get(0).getId());
                double mKcal = 0.0, mProt = 0.0, mCarb = 0.0, mFat = 0.0, mFib = 0.0;

                for (MealLog log : categoryLogs) {
                    for (MealItem item : log.getItems()) {
                        MealItemDto itemDto = mapItemToDto(item);
                        group.getItems().add(itemDto);

                        double kcal = safeVal(item.getCalculatedKcal());
                        double prot = safeVal(item.getCalculatedProtein());
                        double carb = safeVal(item.getCalculatedCarbs());
                        double fat = safeVal(item.getCalculatedFat());
                        double fib = safeVal(item.getCalculatedFiber());

                        mKcal += kcal;
                        mProt += prot;
                        mCarb += carb;
                        mFat += fat;
                        mFib += fib;

                        totalConsumed.setKcal(totalConsumed.getKcal() + kcal);
                        totalConsumed.setProtein(totalConsumed.getProtein() + prot);
                        totalConsumed.setCarbs(totalConsumed.getCarbs() + carb);
                        totalConsumed.setFat(totalConsumed.getFat() + fat);
                        totalConsumed.setFiber(totalConsumed.getFiber() + fib);

                        totalConsumed.setVitaminA(totalConsumed.getVitaminA() + safeVal(item.getCalculatedVitaminA()));
                        totalConsumed.setVitaminC(totalConsumed.getVitaminC() + safeVal(item.getCalculatedVitaminC()));
                        totalConsumed.setVitaminD(totalConsumed.getVitaminD() + safeVal(item.getCalculatedVitaminD()));
                        totalConsumed.setVitaminE(totalConsumed.getVitaminE() + safeVal(item.getCalculatedVitaminE()));
                        totalConsumed.setVitaminB12(totalConsumed.getVitaminB12() + safeVal(item.getCalculatedVitaminB12()));
                        totalConsumed.setFolate(totalConsumed.getFolate() + safeVal(item.getCalculatedFolate()));
                        totalConsumed.setCalcium(totalConsumed.getCalcium() + safeVal(item.getCalculatedCalcium()));
                        totalConsumed.setIron(totalConsumed.getIron() + safeVal(item.getCalculatedIron()));
                        totalConsumed.setMagnesium(totalConsumed.getMagnesium() + safeVal(item.getCalculatedMagnesium()));
                        totalConsumed.setPotassium(totalConsumed.getPotassium() + safeVal(item.getCalculatedPotassium()));
                        totalConsumed.setZinc(totalConsumed.getZinc() + safeVal(item.getCalculatedZinc()));
                        totalConsumed.setSodium(totalConsumed.getSodium() + safeVal(item.getCalculatedSodium()));
                    }
                }

                group.setTotalKcal(round1(mKcal));
                group.setTotalProtein(round1(mProt));
                group.setTotalCarbs(round1(mCarb));
                group.setTotalFat(round1(mFat));
                group.setTotalFiber(round1(mFib));
            }

            mealGroups.add(group);
        }

        totalConsumed.setKcal(round1(totalConsumed.getKcal()));
        totalConsumed.setProtein(round1(totalConsumed.getProtein()));
        totalConsumed.setCarbs(round1(totalConsumed.getCarbs()));
        totalConsumed.setFat(round1(totalConsumed.getFat()));
        totalConsumed.setFiber(round1(totalConsumed.getFiber()));
        totalConsumed.setVitaminA(round1(totalConsumed.getVitaminA()));
        totalConsumed.setVitaminC(round1(totalConsumed.getVitaminC()));
        totalConsumed.setVitaminD(round1(totalConsumed.getVitaminD()));
        totalConsumed.setVitaminE(round1(totalConsumed.getVitaminE()));
        totalConsumed.setVitaminB12(round1(totalConsumed.getVitaminB12()));
        totalConsumed.setFolate(round1(totalConsumed.getFolate()));
        totalConsumed.setCalcium(round1(totalConsumed.getCalcium()));
        totalConsumed.setIron(round1(totalConsumed.getIron()));
        totalConsumed.setMagnesium(round1(totalConsumed.getMagnesium()));
        totalConsumed.setPotassium(round1(totalConsumed.getPotassium()));
        totalConsumed.setZinc(round1(totalConsumed.getZinc()));
        totalConsumed.setSodium(round1(totalConsumed.getSodium()));

        DailyTotalsDto targets = new DailyTotalsDto();
        int waterTarget = 2500;
        Gender gender = Gender.MALE;
        double fiberTarget = 28.0;

        Optional<UserProfile> profileOpt = userProfileRepository.findByUserId(user.getId());
        if (profileOpt.isPresent()) {
            UserProfile profile = profileOpt.get();
            targets.setKcal(profile.getTargetKcal() != null ? profile.getTargetKcal().doubleValue() : 2000.0);
            targets.setProtein(profile.getTargetProteinGrams() != null ? profile.getTargetProteinGrams() : 120.0);
            targets.setCarbs(profile.getTargetCarbsGrams() != null ? profile.getTargetCarbsGrams() : 220.0);
            targets.setFat(profile.getTargetFatGrams() != null ? profile.getTargetFatGrams() : 60.0);
            fiberTarget = profile.getTargetFiberGrams() != null ? profile.getTargetFiberGrams() : 28.0;
            gender = profile.getGender() != null ? profile.getGender() : Gender.MALE;
            if (profile.getDailyWaterTargetMl() != null) {
                waterTarget = profile.getDailyWaterTargetMl();
            }
        } else {
            targets.setKcal(2000.0);
            targets.setProtein(120.0);
            targets.setCarbs(220.0);
            targets.setFat(60.0);
        }

        micronutrientReferenceHelper.populateRdaTargets(targets, gender, fiberTarget);
        Map<String, Double> rdaPct = micronutrientReferenceHelper.computeRdaPercentages(totalConsumed, targets);
        totalConsumed.setRdaPercentages(rdaPct);

        WaterStatusDto water = waterService.getWaterStatus(user, date, waterTarget);
        CalorieBankingResponse banking = calorieBankingService.calculateCalorieBanking(user, date);
        if (banking.isEnabled()) {
            targets.setKcal((double) banking.getEffectiveTargetKcal());
        }

        DailyMealResponse response = new DailyMealResponse(date, mealGroups, totalConsumed, targets, water);
        response.setMicronutrients(micronutrientReferenceHelper.buildSummaryList(totalConsumed, targets));
        response.setCalorieBankingEnabled(banking.isEnabled());
        response.setEffectiveTargetKcal(banking.getEffectiveTargetKcal());
        response.setCalorieBankingAdjustment(banking.isEnabled() ? banking.getAppliedAdjustmentKcal() : 0);
        return response;
    }

    // Seçilen besini dinamik öğün kategorisine güvenli gramaj doğrulaması ve ölçeklemesiyle (asla çift çarpım olmadan) kaydeder.
    @Transactional
    public MealItemDto addItemToMeal(User user, AddMealItemRequest req) {
        LocalDate targetDate = req.getDate() != null ? req.getDate() : LocalDate.now();
        UserMealCategory category = mealCategoryService.resolveActiveCategory(user, req.getMealCategoryId(), req.getMealType());
        MealLog mealLog = findOrCreateMealLog(user, targetDate, category);

        Food food = foodService.getFoodById(req.getFoodId());
        double effectiveGrams = resolveEffectiveGrams(req, food);

        String label = (req.getPortionLabel() != null && !req.getPortionLabel().isBlank())
                ? req.getPortionLabel().trim()
                : Math.round(effectiveGrams) + "g";

        MealItem saved = createAndSaveMealItem(mealLog, food, effectiveGrams, label);
        return mapItemToDto(saved);
    }

    // Özel gramaj ve porsiyon girişlerinden net gramajı çift çarpım (grams * quantity) hatası olmadan deterministik hesaplar ve 0-5000g sınırını doğrular.
    public double resolveEffectiveGrams(AddMealItemRequest req, Food food) {
        if (req == null) {
            throw new IllegalArgumentException("Öğün ekleme isteği boş olamaz.");
        }
        return resolveEffectiveGramsValues(req.getPortionType(), req.getGrams(), req.getQuantity(), food);
    }

    private double resolveEffectiveGramsValues(PortionType portionType, Double reqGrams, Double reqQty, Food food) {
        PortionType pType = portionType != null ? portionType : PortionType.GRAMS;

        if (reqGrams != null) {
            if (reqGrams.isNaN() || reqGrams.isInfinite() || reqGrams <= 0.0 || reqGrams > MAX_SINGLE_ITEM_GRAMS) {
                throw new IllegalArgumentException(
                        "Geçersiz gramaj: '" + reqGrams + "'. Toplam gramaj 0 ile " + (int) MAX_SINGLE_ITEM_GRAMS + "g arasında olmalıdır."
                );
            }
        }
        if (reqGrams == null && reqQty != null) {
            if (reqQty.isNaN() || reqQty.isInfinite() || reqQty <= 0.0) {
                throw new IllegalArgumentException("Geçersiz miktar: 0'dan büyük geçerli bir değer girilmelidir.");
            }
        }

        double effectiveGrams;
        if (pType == PortionType.GRAMS) {
            effectiveGrams = (reqGrams != null) ? reqGrams : (reqQty != null ? reqQty : 100.0);
        } else if (reqGrams != null) {
            // İstemci doğrudan toplam net gramajı göndermişse çift çarpım (grams * quantity) ASLA yapılmaz.
            effectiveGrams = reqGrams;
        } else {
            double portionGramWeight = (food.getPortionOptions() != null
                    && !food.getPortionOptions().isEmpty()
                    && food.getPortionOptions().get(0).getGramWeight() != null
                    && food.getPortionOptions().get(0).getGramWeight() > 0.0)
                    ? food.getPortionOptions().get(0).getGramWeight()
                    : 100.0;
            double sizeMultiplier = switch (pType) {
                case SMALL -> 0.75;
                case LARGE -> 1.5;
                default -> 1.0;
            };
            double portionCount = (reqQty != null) ? reqQty : 1.0;
            effectiveGrams = portionGramWeight * sizeMultiplier * portionCount;
        }

        if (Double.isNaN(effectiveGrams) || Double.isInfinite(effectiveGrams)
                || effectiveGrams <= 0.0 || effectiveGrams > MAX_SINGLE_ITEM_GRAMS) {
            throw new IllegalArgumentException(
                    "Hesaplanan gramaj sınır dışında (" + round1(effectiveGrams) + "g). İzin verilen aralık: 1g - "
                            + (int) MAX_SINGLE_ITEM_GRAMS + "g."
            );
        }

        return effectiveGrams;
    }

    @Transactional
    public List<MealItemDto> addItemsBatch(User user, BatchAddMealItemsRequest batchReq) {
        List<MealItemDto> added = new ArrayList<>();
        if (batchReq == null || batchReq.getItems() == null || batchReq.getItems().isEmpty()) {
            return added;
        }
        LocalDate fallbackDate = batchReq.getDate() != null ? batchReq.getDate() : LocalDate.now();
        Long fallbackCategoryId = batchReq.getMealCategoryId();
        String fallbackMealType = batchReq.getMealType();

        for (AddMealItemRequest itemReq : batchReq.getItems()) {
            if (itemReq.getDate() == null) {
                itemReq.setDate(fallbackDate);
            }
            if (itemReq.getMealCategoryId() == null && fallbackCategoryId != null) {
                itemReq.setMealCategoryId(fallbackCategoryId);
            }
            if (itemReq.getMealCategoryId() == null && (itemReq.getMealType() == null || itemReq.getMealType().isBlank())) {
                itemReq.setMealType(fallbackMealType);
            }
            added.add(addItemToMeal(user, itemReq));
        }
        return added;
    }

    @Transactional
    public CopyMealResponse copyYesterdayMeals(User user, CopyMealRequest request) {
        mealCategoryService.ensureDefaultCategoriesForUser(user);

        CopyMealRequest effective = request != null ? request : new CopyMealRequest();
        LocalDate targetDate = effective.getTargetDate() != null ? effective.getTargetDate() : LocalDate.now();
        LocalDate sourceDate = effective.getSourceDate() != null ? effective.getSourceDate() : targetDate.minusDays(1);
        boolean skipDuplicates = effective.getSkipDuplicates();

        CopyMealResponse response = new CopyMealResponse();
        response.setSourceDate(sourceDate);
        response.setTargetDate(targetDate);

        if (sourceDate.equals(targetDate)) {
            response.setSuccess(false);
            response.setMessage("Kaynak ve hedef tarih aynı olamaz.");
            return response;
        }

        UserMealCategory specificCategory = null;
        if (effective.getMealCategoryId() != null) {
            Optional<UserMealCategory> catOpt = userMealCategoryRepository.findByIdAndUserId(effective.getMealCategoryId(), user.getId());
            if (catOpt.isEmpty()) {
                response.setSuccess(false);
                response.setMessage("Seçilen öğün kategorisi bulunamadı.");
                return response;
            }
            specificCategory = catOpt.get();
            if (!Boolean.TRUE.equals(specificCategory.getIsActive())) {
                response.setSuccess(true);
                response.setSkippedInactiveCategories(1);
                response.setMessage("Seçilen öğün kategorisi silinmiş (pasif) olduğu için kopyalanmadı.");
                return response;
            }
        } else if (effective.getMealType() != null && !effective.getMealType().isBlank()) {
            String key = effective.getMealType().trim();
            Optional<UserMealCategory> catOpt = userMealCategoryRepository.findByUserIdAndLegacyCodeIgnoreCase(user.getId(), key)
                    .or(() -> userMealCategoryRepository.findByUserIdAndNameIgnoreCaseAndIsActiveTrue(user.getId(), key));
            if (catOpt.isEmpty()) {
                response.setSuccess(false);
                response.setMessage("Belirtilen öğün kategorisi bulunamadı: " + key);
                return response;
            }
            specificCategory = catOpt.get();
            if (!Boolean.TRUE.equals(specificCategory.getIsActive())) {
                response.setSuccess(true);
                response.setSkippedInactiveCategories(1);
                response.setMessage("Seçilen öğün kategorisi artık aktif olmadığı için kopyalanmadı.");
                return response;
            }
        }

        List<MealLog> sourceLogs = mealLogRepository.findByUserIdAndDate(user.getId(), sourceDate);
        if (sourceLogs.isEmpty()) {
            response.setSuccess(true);
            response.setMessage("Kaynak tarihte (" + sourceDate + ") kopyalanacak öğün kaydı bulunamadı.");
            return response;
        }

        int copiedCount = 0;
        int skippedDuplicates = 0;
        int skippedInactive = 0;
        List<MealItemDto> copiedItems = new ArrayList<>();
        Set<Long> skippedInactiveCatIds = new HashSet<>();

        for (MealLog sourceLog : sourceLogs) {
            if (sourceLog.getItems() == null || sourceLog.getItems().isEmpty()) {
                continue;
            }

            UserMealCategory sourceCat = ensureLogLinkedToCategory(user, sourceLog);
            if (sourceCat == null) {
                continue;
            }

            if (specificCategory != null && !sourceCat.getId().equals(specificCategory.getId())) {
                continue;
            }

            if (!Boolean.TRUE.equals(sourceCat.getIsActive())) {
                if (skippedInactiveCatIds.add(sourceCat.getId())) {
                    skippedInactive++;
                }
                continue;
            }

            MealLog targetLog = findOrCreateMealLog(user, targetDate, sourceCat);

            Map<String, Integer> existingSignatureCounts = new HashMap<>();
            if (skipDuplicates && targetLog.getItems() != null) {
                for (MealItem existing : targetLog.getItems()) {
                    String sig = buildItemSignature(existing);
                    existingSignatureCounts.merge(sig, 1, Integer::sum);
                }
            }

            for (MealItem srcItem : sourceLog.getItems()) {
                if (srcItem.getFood() == null) {
                    continue;
                }
                if (skipDuplicates) {
                    String sig = buildItemSignature(srcItem);
                    int alreadyCount = existingSignatureCounts.getOrDefault(sig, 0);
                    if (alreadyCount > 0) {
                        existingSignatureCounts.put(sig, alreadyCount - 1);
                        skippedDuplicates++;
                        continue;
                    }
                }

                double grams = srcItem.getGrams() != null && srcItem.getGrams() > 0
                        ? srcItem.getGrams()
                        : (srcItem.getQuantity() != null && srcItem.getQuantity() > 0 ? srcItem.getQuantity() : 100.0);
                String label = (srcItem.getPortionLabel() != null && !srcItem.getPortionLabel().isBlank())
                        ? srcItem.getPortionLabel()
                        : Math.round(grams) + "g";

                MealItem saved = createAndSaveMealItem(targetLog, srcItem.getFood(), grams, label);
                copiedItems.add(mapItemToDto(saved));
                copiedCount++;
            }
        }

        response.setSuccess(true);
        response.setCopiedCount(copiedCount);
        response.setSkippedDuplicates(skippedDuplicates);
        response.setSkippedInactiveCategories(skippedInactive);
        response.setCopiedItems(copiedItems);

        if (copiedCount > 0) {
            response.setMessage(copiedCount + " besin kaydı " + sourceDate + " tarihinden " + targetDate + " tarihine başarıyla kopyalandı.");
        } else if (skippedDuplicates > 0) {
            response.setMessage("Kaynak tarihteki öğün kayıtları hedef güne zaten kopyalanmış durumda.");
        } else if (skippedInactive > 0) {
            response.setMessage("Kaynak tarihteki kayıtlar silinmiş kategorilere ait olduğu için kopyalanmadı.");
        } else {
            response.setMessage("Kaynak tarihte (" + sourceDate + ") bu öğün için kopyalanacak besin bulunamadı.");
        }

        return response;
    }

    // Kullanıcının mevcut öğün besin kaydını (gramaj, porsiyon ve isteğe bağlı hedef öğün kategorisi) günceller; makro + 12 mikro besini yeniden hesaplar.
    @Transactional
    public MealItemDto updateMealItem(User user, Long itemId, UpdateMealItemRequest req) {
        if (req == null) {
            throw new IllegalArgumentException("Öğün güncelleme isteği boş olamaz.");
        }

        MealItem item = mealItemRepository.findById(itemId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Öğün maddesi bulunamadı: ID " + itemId));

        MealLog oldLog = item.getMealLog();
        if (oldLog == null || oldLog.getUser() == null || !oldLog.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("Bu öğün kaydını düzenleme yetkiniz yok");
        }

        Food food = item.getFood();
        double effectiveGrams = resolveEffectiveGramsValues(req.getPortionType(), req.getGrams(), req.getQuantity(), food);

        String label = (req.getPortionLabel() != null && !req.getPortionLabel().isBlank())
                ? req.getPortionLabel().trim()
                : Math.round(effectiveGrams) + "g";

        PortionType updatedType = req.getPortionType() != null ? req.getPortionType() : PortionType.GRAMS;
        item.setPortionType(updatedType);
        item.setGrams(effectiveGrams);
        item.setQuantity(effectiveGrams);
        item.setPortionLabel(label);
        applyCalculatedNutrition(item, food, effectiveGrams);

        boolean wantsCategoryMove = req.getMealCategoryId() != null
                || (req.getMealType() != null && !req.getMealType().isBlank());

        if (wantsCategoryMove) {
            UserMealCategory oldCategory = ensureLogLinkedToCategory(user, oldLog);
            UserMealCategory targetCategory = mealCategoryService.resolveActiveCategory(
                    user, req.getMealCategoryId(), req.getMealType()
            );

            if (oldCategory == null || !targetCategory.getId().equals(oldCategory.getId())) {
                MealLog targetLog = findOrCreateMealLog(user, oldLog.getDate(), targetCategory);
                if (!targetLog.getId().equals(oldLog.getId())) {
                    // Hibernate orphanRemoval çakışmasını önlemek için eski log listesinden ayırıp yeni loga yeni/kalıcı sahiplik ver
                    oldLog.getItems().remove(item);
                    item.setMealLog(targetLog);
                    targetLog.getItems().add(item);

                    MealItem savedMoved = mealItemRepository.saveAndFlush(item);
                    if (oldLog.getItems().isEmpty()) {
                        mealLogRepository.delete(oldLog);
                        mealLogRepository.flush();
                    }
                    return mapItemToDto(savedMoved);
                }
            }
        }

        MealItem saved = mealItemRepository.save(item);
        return mapItemToDto(saved);
    }

    @Transactional
    public void deleteItemFromMeal(User user, Long itemId) {
        MealItem item = mealItemRepository.findById(itemId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Öğün maddesi bulunamadı: ID " + itemId));

        if (item.getMealLog() == null || item.getMealLog().getUser() == null
                || !item.getMealLog().getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("Bu öğün kaydını silme yetkiniz yok");
        }

        MealLog log = item.getMealLog();
        log.removeItem(item);
        mealItemRepository.delete(item);
        if (log.getItems().isEmpty()) {
            mealLogRepository.delete(log);
        }
    }

    private MealLog findOrCreateMealLog(User user, LocalDate date, UserMealCategory category) {
        Optional<MealLog> byCategory = mealLogRepository.findByUserIdAndDateAndMealCategoryId(user.getId(), date, category.getId());
        if (byCategory.isPresent()) {
            return byCategory.get();
        }

        MealType legacyType = MealLog.resolveLegacyMealType(category);
        if (legacyType != null) {
            Optional<MealLog> legacyLog = mealLogRepository.findByUserIdAndDateAndMealType(user.getId(), date, legacyType);
            if (legacyLog.isPresent()) {
                MealLog existing = legacyLog.get();
                if (existing.getMealCategory() == null) {
                    existing.setMealCategory(category);
                    return mealLogRepository.save(existing);
                }
                if (existing.getMealCategory().getId().equals(category.getId())) {
                    return existing;
                }
            }
        }

        MealLog newLog = new MealLog(user, date, category);
        return mealLogRepository.save(newLog);
    }

    private UserMealCategory ensureLogLinkedToCategory(User user, MealLog log) {
        if (log.getMealCategory() != null) {
            return log.getMealCategory();
        }
        if (log.getMealType() == null) {
            return null;
        }
        mealCategoryService.ensureDefaultCategoriesForUser(user);
        Optional<UserMealCategory> matched = userMealCategoryRepository.findByUserIdAndLegacyCode(user.getId(), log.getMealType().name());
        if (matched.isPresent()) {
            log.setMealCategory(matched.get());
            mealLogRepository.save(log);
            return matched.get();
        }
        return null;
    }

    private MealItem createAndSaveMealItem(MealLog mealLog, Food food, double netGrams, String portionLabel) {
        MealItem item = new MealItem();
        item.setMealLog(mealLog);
        item.setFood(food);
        item.setQuantity(netGrams);
        item.setGrams(netGrams);
        item.setPortionType(PortionType.GRAMS);
        item.setPortionLabel(portionLabel);

        applyCalculatedNutrition(item, food, netGrams);

        mealLog.addItem(item);
        return mealItemRepository.save(item);
    }

    private void applyCalculatedNutrition(MealItem item, Food food, double netGrams) {
        double multiplier = netGrams / 100.0;

        item.setCalculatedKcal(round1(safeVal(food.getKcal()) * multiplier));
        item.setCalculatedProtein(round1(safeVal(food.getProtein()) * multiplier));
        item.setCalculatedCarbs(round1(safeVal(food.getCarbs()) * multiplier));
        item.setCalculatedFat(round1(safeVal(food.getFat()) * multiplier));
        item.setCalculatedFiber(round1(safeVal(food.getFiber()) * multiplier));

        item.setCalculatedVitaminA(round1(safeVal(food.getVitaminA()) * multiplier));
        item.setCalculatedVitaminC(round1(safeVal(food.getVitaminC()) * multiplier));
        item.setCalculatedVitaminD(round1(safeVal(food.getVitaminD()) * multiplier));
        item.setCalculatedVitaminE(round1(safeVal(food.getVitaminE()) * multiplier));
        item.setCalculatedVitaminB12(round1(safeVal(food.getVitaminB12()) * multiplier));
        item.setCalculatedFolate(round1(safeVal(food.getFolate()) * multiplier));

        item.setCalculatedCalcium(round1(safeVal(food.getCalcium()) * multiplier));
        item.setCalculatedIron(round1(safeVal(food.getIron()) * multiplier));
        item.setCalculatedMagnesium(round1(safeVal(food.getMagnesium()) * multiplier));
        item.setCalculatedPotassium(round1(safeVal(food.getPotassium()) * multiplier));
        item.setCalculatedZinc(round1(safeVal(food.getZinc()) * multiplier));
        item.setCalculatedSodium(round1(safeVal(food.getSodium()) * multiplier));
    }

    private String buildItemSignature(MealItem item) {
        Long foodId = item.getFood() != null ? item.getFood().getId() : -1L;
        double grams = item.getGrams() != null ? round1(item.getGrams()) : round1(safeVal(item.getQuantity()));
        String label = item.getPortionLabel() != null ? item.getPortionLabel().trim().toLowerCase(Locale.ROOT) : "";
        return foodId + "|" + grams + "|" + label;
    }

    private MealItemDto mapItemToDto(MealItem item) {
        MealItemDto dto = new MealItemDto();
        Food food = item.getFood();
        MealLog mealLog = item.getMealLog();

        dto.setId(item.getId());
        dto.setFoodId(food.getId());
        dto.setFoodName(food.getName());
        dto.setFoodCategory(food.getCategory());
        dto.setFoodImageUrl(food.getImageUrl());
        dto.setQualityRating(food.getQualityRating());
        if (mealLog != null && mealLog.getMealCategory() != null) {
            dto.setMealCategoryId(mealLog.getMealCategory().getId());
            dto.setMealCategoryName(mealLog.getMealCategory().getName());
        }
        dto.setPortionOptions(food.getPortionOptions() != null ? new ArrayList<>(food.getPortionOptions()) : List.of());

        dto.setQuantity(item.getQuantity());
        dto.setGrams(item.getGrams() != null ? item.getGrams() : item.getQuantity());
        dto.setPortionType(item.getPortionType());

        String portionDesc;
        if (item.getPortionLabel() != null && !item.getPortionLabel().isBlank()) {
            portionDesc = item.getPortionLabel();
        } else {
            portionDesc = Math.round(safeVal(item.getQuantity())) + "g";
        }
        dto.setPortionDescription(portionDesc);

        dto.setCalculatedKcal(item.getCalculatedKcal());
        dto.setCalculatedProtein(item.getCalculatedProtein());
        dto.setCalculatedCarbs(item.getCalculatedCarbs());
        dto.setCalculatedFat(item.getCalculatedFat());
        dto.setCalculatedFiber(item.getCalculatedFiber());

        dto.setCalculatedVitaminA(item.getCalculatedVitaminA());
        dto.setCalculatedVitaminC(item.getCalculatedVitaminC());
        dto.setCalculatedVitaminD(item.getCalculatedVitaminD());
        dto.setCalculatedVitaminE(item.getCalculatedVitaminE());
        dto.setCalculatedVitaminB12(item.getCalculatedVitaminB12());
        dto.setCalculatedFolate(item.getCalculatedFolate());

        dto.setCalculatedCalcium(item.getCalculatedCalcium());
        dto.setCalculatedIron(item.getCalculatedIron());
        dto.setCalculatedMagnesium(item.getCalculatedMagnesium());
        dto.setCalculatedPotassium(item.getCalculatedPotassium());
        dto.setCalculatedZinc(item.getCalculatedZinc());
        dto.setCalculatedSodium(item.getCalculatedSodium());

        dto.setFoodKcalPer100(safeVal(food.getKcal()));
        dto.setFoodProteinPer100(safeVal(food.getProtein()));
        dto.setFoodCarbsPer100(safeVal(food.getCarbs()));
        dto.setFoodFatPer100(safeVal(food.getFat()));
        dto.setFoodFiberPer100(safeVal(food.getFiber()));
        dto.setFoodVitaminAPer100(safeVal(food.getVitaminA()));
        dto.setFoodVitaminCPer100(safeVal(food.getVitaminC()));
        dto.setFoodVitaminDPer100(safeVal(food.getVitaminD()));
        dto.setFoodVitaminEPer100(safeVal(food.getVitaminE()));
        dto.setFoodVitaminB12Per100(safeVal(food.getVitaminB12()));
        dto.setFoodFolatePer100(safeVal(food.getFolate()));
        dto.setFoodCalciumPer100(safeVal(food.getCalcium()));
        dto.setFoodIronPer100(safeVal(food.getIron()));
        dto.setFoodMagnesiumPer100(safeVal(food.getMagnesium()));
        dto.setFoodPotassiumPer100(safeVal(food.getPotassium()));
        dto.setFoodZincPer100(safeVal(food.getZinc()));
        dto.setFoodSodiumPer100(safeVal(food.getSodium()));
        return dto;
    }

    private double safeVal(Double value) {
        return value != null ? value : 0.0;
    }

    private double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}

package com.optimeal.entity;

import com.optimeal.enums.BaseUnit;
import com.optimeal.enums.FoodStatus;
import com.optimeal.enums.MealType;
import com.optimeal.enums.QualityRating;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Veritabanındaki "foods" tablosunu ve her bir besinin 100g referanslı makro/mikro besin değerlerini temsil eden JPA varlık sınıfıdır.
@Entity
@Table(name = "foods")
@Access(AccessType.FIELD)
public class Food {

    // Besinin veritabanındaki benzersiz birincil anahtar (PK) kimliğidir.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Besinin veya yemeğin kullanıcı arayüzünde görüntülenen adıdır.
    @Column(nullable = false)
    private String name;

    // Besinin birden fazla malzemeden oluşan hazır bir ev yemeği olup olmadığını belirtir.
    @Column(nullable = false)
    private Boolean isComposite = false;

    // Besin değerlerinin 100 gram mı yoksa porsiyon bazlı mı tutulduğunu belirten temel ölçü birimidir.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BaseUnit baseUnit = BaseUnit.GRAM_100;

    // Besinin varsayılan porsiyon birim adını (gram, porsiyon, adet vb.) tutar.
    @Column(nullable = false)
    private String servingSizeUnit = "gram";

    // Besinin 100 gramındaki enerji miktarını (kilokalori) temsil eder.
    @Column(nullable = false)
    private Double kcal = 0.0;

    // Besinin 100 gramındaki protein miktarını (gram) temsil eder.
    @Column(nullable = false)
    private Double protein = 0.0;

    // Besinin 100 gramındaki karbonhidrat miktarını (gram) temsil eder.
    @Column(nullable = false)
    private Double carbs = 0.0;

    // Besinin 100 gramındaki toplam yağ miktarını (gram) temsil eder.
    @Column(nullable = false)
    private Double fat = 0.0;

    // Besinin 100 gramındaki diyet lifi miktarını (gram) temsil eder.
    @Column(nullable = false)
    private Double fiber = 0.0;

    // Besinin 100 gramındaki A vitamini miktarını mikrogram (mcg) cinsinden tutar.
    private Double vitaminA = 0.0;
    // Besinin 100 gramındaki C vitamini miktarını miligram (mg) cinsinden tutar.
    private Double vitaminC = 0.0;
    // Besinin 100 gramındaki D vitamini miktarını mikrogram (mcg) cinsinden tutar.
    private Double vitaminD = 0.0;
    // Besinin 100 gramındaki E vitamini miktarını miligram (mg) cinsinden tutar.
    private Double vitaminE = 0.0;
    // Besinin 100 gramındaki B12 vitamini miktarını mikrogram (mcg) cinsinden tutar.
    private Double vitaminB12 = 0.0;
    // Besinin 100 gramındaki Folat (B9) miktarını mikrogram (mcg) cinsinden tutar.
    private Double folate = 0.0;

    // Besinin 100 gramındaki kalsiyum minerali miktarını miligram (mg) cinsinden tutar.
    private Double calcium = 0.0;
    // Besinin 100 gramındaki demir minerali miktarını miligram (mg) cinsinden tutar.
    private Double iron = 0.0;
    // Besinin 100 gramındaki magnezyum minerali miktarını miligram (mg) cinsinden tutar.
    private Double magnesium = 0.0;
    // Besinin 100 gramındaki potasyum minerali miktarını miligram (mg) cinsinden tutar.
    private Double potassium = 0.0;
    // Besinin 100 gramındaki çinko minerali miktarını miligram (mg) cinsinden tutar.
    private Double zinc = 0.0;
    // Besinin 100 gramındaki sodyum minerali miktarını miligram (mg) cinsinden tutar.
    private Double sodium = 0.0;

    // Besinin ait olduğu mutfak veya gıda grubunu (Ev Yemekleri, Kahvaltılık vb.) belirtir.
    private String category = "Genel";

    // İsteğe bağlı olarak besine ait görsel bağlantısını tutan opsiyonel alandır.
    @Column(length = 1000)
    private String imageUrl;

    // Besinin besleyicilik ve sağlık kalitesi derecesini (COK_IYI, IYI, ORTA, KOTU, COK_KOTU) tutar.
    @Enumerated(EnumType.STRING)
    private QualityRating qualityRating = QualityRating.IYI;

    // Besinin yayında (PUBLISHED) mı yoksa yalnızca admin katalog havuzunda (CATALOG) mı olduğunu belirtir.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(20) default 'PUBLISHED'")
    private FoodStatus status = FoodStatus.PUBLISHED;

    // Besinin içerdiği alerjen maddeleri (GLUTEN, LAKTOZ, YUMURTA vb.) ilişkili alt tabloda saklar.
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "food_allergens", joinColumns = @JoinColumn(name = "food_id"))
    @Column(name = "allergen")
    private Set<String> allergens = new HashSet<>();

    // Besinin tüketilmesi önerilen öğün tiplerini (KAHVALTI, OGLE, AKSAM, ARA_OGUN) ilişkili tabloda saklar.
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "food_recommended_meals", joinColumns = @JoinColumn(name = "food_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "meal_type")
    private Set<MealType> recommendedMeals = new HashSet<>();

    // Besine özel tanımlanmış porsiyon isimlerini ve gramaj karşılıklarını ilişkili tabloda saklar.
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "food_portion_options", joinColumns = @JoinColumn(name = "food_id"))
    private List<PortionOption> portionOptions = new ArrayList<>();

    // JPA tarafından nesne örneklemesi için kullanılan parametresiz varsayılan yapıcı metottur.
    public Food() {
    }

    // Temel besin değerleri ve alerjenlerle yeni bir Food nesnesi oluşturan yardımcı yapıcı metottur.
    public Food(String name, Boolean isComposite, BaseUnit baseUnit, String servingSizeUnit,
                Double kcal, Double protein, Double carbs, Double fat, Double fiber,
                Double vitaminA, Double vitaminC, Double calcium, Double iron,
                String category, Set<String> allergens) {
        this(name, isComposite, baseUnit, servingSizeUnit, kcal, protein, carbs, fat, fiber,
                vitaminA, vitaminC, calcium, iron, category, allergens,
                null, QualityRating.IYI, new HashSet<>(), new ArrayList<>());
    }

    // Tüm makro, mikro, kalite derecesi, önerilen öğünler ve porsiyon seçenekleriyle Food nesnesi oluşturan tam yapıcı metottur.
    public Food(String name, Boolean isComposite, BaseUnit baseUnit, String servingSizeUnit,
                Double kcal, Double protein, Double carbs, Double fat, Double fiber,
                Double vitaminA, Double vitaminC, Double calcium, Double iron,
                String category, Set<String> allergens,
                String imageUrl, QualityRating qualityRating,
                Set<MealType> recommendedMeals, List<PortionOption> portionOptions) {
        this.name = name;
        this.isComposite = isComposite != null ? isComposite : false;
        this.baseUnit = baseUnit != null ? baseUnit : BaseUnit.GRAM_100;
        this.servingSizeUnit = servingSizeUnit != null ? servingSizeUnit : "gram";
        this.kcal = kcal != null ? kcal : 0.0;
        this.protein = protein != null ? protein : 0.0;
        this.carbs = carbs != null ? carbs : 0.0;
        this.fat = fat != null ? fat : 0.0;
        this.fiber = fiber != null ? fiber : 0.0;
        this.vitaminA = vitaminA != null ? vitaminA : 0.0;
        this.vitaminC = vitaminC != null ? vitaminC : 0.0;
        this.calcium = calcium != null ? calcium : 0.0;
        this.iron = iron != null ? iron : 0.0;
        this.category = category != null ? category : "Genel";
        this.allergens = allergens != null ? allergens : new HashSet<>();
        this.imageUrl = imageUrl;
        this.qualityRating = qualityRating != null ? qualityRating : QualityRating.IYI;
        this.recommendedMeals = recommendedMeals != null ? recommendedMeals : new HashSet<>();
        this.portionOptions = portionOptions != null ? portionOptions : new ArrayList<>();
    }

    // --- Temel Kimlik ve Makro Alanları ---

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Boolean getIsComposite() { return isComposite; }
    public void setIsComposite(Boolean composite) { isComposite = composite; }

    public BaseUnit getBaseUnit() { return baseUnit; }
    public void setBaseUnit(BaseUnit baseUnit) { this.baseUnit = baseUnit; }

    public String getServingSizeUnit() { return servingSizeUnit; }
    public void setServingSizeUnit(String servingSizeUnit) { this.servingSizeUnit = servingSizeUnit; }

    public Double getKcal() { return kcal; }
    public void setKcal(Double kcal) { this.kcal = kcal; }

    public Double getProtein() { return protein; }
    public void setProtein(Double protein) { this.protein = protein; }

    public Double getCarbs() { return carbs; }
    public void setCarbs(Double carbs) { this.carbs = carbs; }

    public Double getFat() { return fat; }
    public void setFat(Double fat) { this.fat = fat; }

    public Double getFiber() { return fiber; }
    public void setFiber(Double fiber) { this.fiber = fiber != null ? fiber : 0.0; }

    // --- 12 Mikro Besin Standart Getter/Setter ---

    public Double getVitaminA() { return vitaminA != null ? vitaminA : 0.0; }
    public void setVitaminA(Double vitaminA) { this.vitaminA = vitaminA != null ? vitaminA : 0.0; }

    public Double getVitaminC() { return vitaminC != null ? vitaminC : 0.0; }
    public void setVitaminC(Double vitaminC) { this.vitaminC = vitaminC != null ? vitaminC : 0.0; }

    public Double getVitaminD() { return vitaminD != null ? vitaminD : 0.0; }
    public void setVitaminD(Double vitaminD) { this.vitaminD = vitaminD != null ? vitaminD : 0.0; }

    public Double getVitaminE() { return vitaminE != null ? vitaminE : 0.0; }
    public void setVitaminE(Double vitaminE) { this.vitaminE = vitaminE != null ? vitaminE : 0.0; }

    public Double getVitaminB12() { return vitaminB12 != null ? vitaminB12 : 0.0; }
    public void setVitaminB12(Double vitaminB12) { this.vitaminB12 = vitaminB12 != null ? vitaminB12 : 0.0; }

    public Double getFolate() { return folate != null ? folate : 0.0; }
    public void setFolate(Double folate) { this.folate = folate != null ? folate : 0.0; }

    public Double getCalcium() { return calcium != null ? calcium : 0.0; }
    public void setCalcium(Double calcium) { this.calcium = calcium != null ? calcium : 0.0; }

    public Double getIron() { return iron != null ? iron : 0.0; }
    public void setIron(Double iron) { this.iron = iron != null ? iron : 0.0; }

    public Double getMagnesium() { return magnesium != null ? magnesium : 0.0; }
    public void setMagnesium(Double magnesium) { this.magnesium = magnesium != null ? magnesium : 0.0; }

    public Double getPotassium() { return potassium != null ? potassium : 0.0; }
    public void setPotassium(Double potassium) { this.potassium = potassium != null ? potassium : 0.0; }

    public Double getZinc() { return zinc != null ? zinc : 0.0; }
    public void setZinc(Double zinc) { this.zinc = zinc != null ? zinc : 0.0; }

    public Double getSodium() { return sodium != null ? sodium : 0.0; }
    public void setSodium(Double sodium) { this.sodium = sodium != null ? sodium : 0.0; }

    // --- 12 Mikro Besin + Lif için Açık Birim & 100g Bazlı (*Per100) Delegasyon Erişimcileri ---

    public Double getFiberPer100() { return getFiber(); }
    public void setFiberPer100(Double v) { if (v != null) this.fiber = v; }

    public Double getVitaminAMcgPer100() { return getVitaminA(); }
    public void setVitaminAMcgPer100(Double v) { if (v != null) this.vitaminA = v; }

    public Double getVitaminCMgPer100() { return getVitaminC(); }
    public void setVitaminCMgPer100(Double v) { if (v != null) this.vitaminC = v; }

    public Double getVitaminDMcgPer100() { return getVitaminD(); }
    public void setVitaminDMcgPer100(Double v) { if (v != null) this.vitaminD = v; }

    public Double getVitaminEMgPer100() { return getVitaminE(); }
    public void setVitaminEMgPer100(Double v) { if (v != null) this.vitaminE = v; }

    public Double getVitaminB12McgPer100() { return getVitaminB12(); }
    public void setVitaminB12McgPer100(Double v) { if (v != null) this.vitaminB12 = v; }

    public Double getFolateMcgPer100() { return getFolate(); }
    public void setFolateMcgPer100(Double v) { if (v != null) this.folate = v; }

    public Double getCalciumMgPer100() { return getCalcium(); }
    public void setCalciumMgPer100(Double v) { if (v != null) this.calcium = v; }

    public Double getIronMgPer100() { return getIron(); }
    public void setIronMgPer100(Double v) { if (v != null) this.iron = v; }

    public Double getMagnesiumMgPer100() { return getMagnesium(); }
    public void setMagnesiumMgPer100(Double v) { if (v != null) this.magnesium = v; }

    public Double getPotassiumMgPer100() { return getPotassium(); }
    public void setPotassiumMgPer100(Double v) { if (v != null) this.potassium = v; }

    public Double getZincMgPer100() { return getZinc(); }
    public void setZincMgPer100(Double v) { if (v != null) this.zinc = v; }

    public Double getSodiumMgPer100() { return getSodium(); }
    public void setSodiumMgPer100(Double v) { if (v != null) this.sodium = v; }

    // --- Kategori, Kalite, Durum ve Koleksiyonlar ---

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public QualityRating getQualityRating() { return qualityRating; }
    public void setQualityRating(QualityRating qualityRating) { this.qualityRating = qualityRating; }

    public Set<String> getAllergens() { return allergens; }
    public void setAllergens(Set<String> allergens) { this.allergens = allergens; }

    public Set<MealType> getRecommendedMeals() { return recommendedMeals; }
    public void setRecommendedMeals(Set<MealType> recommendedMeals) { this.recommendedMeals = recommendedMeals; }

    public List<PortionOption> getPortionOptions() { return portionOptions; }
    public void setPortionOptions(List<PortionOption> portionOptions) { this.portionOptions = portionOptions; }

    public FoodStatus getStatus() { return status != null ? status : FoodStatus.PUBLISHED; }
    public void setStatus(FoodStatus status) { this.status = status != null ? status : FoodStatus.PUBLISHED; }
}

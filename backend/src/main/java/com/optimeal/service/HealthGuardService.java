package com.optimeal.service;

import com.optimeal.entity.Food;
import com.optimeal.enums.QualityRating;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Pattern;

// Öneri motoru, Smart Combo, Smart Swap ve Besin İnceleme servislerinin tamamı için merkezi alerjen eşleştirme ve kronik durum değerlendirmesi sağlayan güvenlik servisidir.
@Service
public class HealthGuardService {

    private static final Locale TR_LOCALE = Locale.forLanguageTag("tr-TR");

    // Kanonik alerjen grupları (kullanıcı alerjisi ile besin alerjenleri/isimleri arasındaki eş anlamlı anahtar kelime haritası)
    private static final Map<String, AllergenGroup> ALLERGEN_GROUPS = buildAllergenGroups();

    // Kronik durum değerlendirme sonucunu (uyarılar, skor cezası ve sert eleme bayrağı) taşıyan değer nesnesidir.
    public static class ChronicEvaluationResult {
        private final List<String> warnings;
        private final double penaltyScore;
        private final boolean hardExcluded;

        public ChronicEvaluationResult(List<String> warnings, double penaltyScore, boolean hardExcluded) {
            this.warnings = warnings;
            this.penaltyScore = penaltyScore;
            this.hardExcluded = hardExcluded;
        }

        public List<String> getWarnings() { return warnings; }
        public double getPenaltyScore() { return penaltyScore; }
        public boolean isHardExcluded() { return hardExcluded; }
    }

    // Bir alerjen grubunun görünen Türkçe adını, kullanıcı/etiket eşleştirme anahtarlarını ve isim yedek tarama kurallarını tutar.
    private static class AllergenGroup {
        final String code;
        final String displayLabel;
        final List<String> tagKeywords;
        final List<String> nameKeywords;
        final List<String> safeNamePhrasesToStrip;

        AllergenGroup(String code, String displayLabel, List<String> tagKeywords,
                      List<String> nameKeywords, List<String> safeNamePhrasesToStrip) {
            this.code = code;
            this.displayLabel = displayLabel;
            this.tagKeywords = tagKeywords;
            this.nameKeywords = nameKeywords;
            this.safeNamePhrasesToStrip = safeNamePhrasesToStrip;
        }
    }

    private static Map<String, AllergenGroup> buildAllergenGroups() {
        Map<String, AllergenGroup> map = new LinkedHashMap<>();

        map.put("LAKTOZ", new AllergenGroup(
                "LAKTOZ",
                "Süt / Laktoz",
                List.of("süt", "sut", "laktoz", "lactose", "dairy", "milk", "peynir", "yoğurt", "yogurt",
                        "krema", "tereyağı", "tereyagi", "kazein", "whey"),
                List.of("süt", "sut", "laktoz", "lactose", "dairy", "milk", "peynir", "yoğurt", "yogurt",
                        "krema", "tereyağı", "tereyagi", "kazein", "whey", "ayran", "kefir", "labne",
                        "kaymak", "kaşar", "kasar", "mozzarella", "cheddar", "parmesan", "lor", "skyr", "cottage"),
                List.of("laktozsuz", "sütsüz", "sutsuz", "badem sütü", "badem sütlü", "badem sutu", "badem sutlu",
                        "yulaf sütü", "yulaf sütlü", "yulaf sutu", "yulaf sutlu", "soya sütü", "soya sutu",
                        "hindistan cevizi sütü", "hindistan cevizi sutu", "pirinç sütü", "pirinc sutu",
                        "fındık sütü", "findik sutu", "süt mısır", "sut misir", "sade yağ", "ghee",
                        "vegan peynir", "soya peyniri")
        ));

        map.put("GLUTEN", new AllergenGroup(
                "GLUTEN",
                "Gluten / Buğday",
                List.of("gluten", "buğday", "bugday", "wheat", "arpa", "çavdar", "cavdar", "yulaf"),
                List.of("gluten", "buğday", "bugday", "wheat", "arpa", "çavdar", "cavdar", "yulaf",
                        "siyez", "bulgur", "kuskus", "irmik"),
                List.of("glutensiz", "karabuğday", "karabugday", "gluten-free", "gluten free")
        ));

        map.put("YUMURTA", new AllergenGroup(
                "YUMURTA",
                "Yumurta",
                List.of("yumurta", "egg"),
                List.of("yumurta", "egg", "omlet", "menemen", "çılbır", "cilbir"),
                List.of("yumurtasız", "yumurtasiz")
        ));

        map.put("KURUYEMIS_FISTIK", new AllergenGroup(
                "KURUYEMIS_FISTIK",
                "Kuruyemiş / Fıstık",
                List.of("fıstık", "fistik", "yer fıstığı", "yer fistigi", "kuruyemiş", "kuruyemis",
                        "badem", "ceviz", "fındık", "findik", "kaju", "peanut", "nuts", "tree nut",
                        "kabuklu_yemisler", "kabuklu yemiş", "kabuklu yemis"),
                List.of("fıstık", "fistik", "fıstığı", "fistigi", "kuruyemiş", "kuruyemis",
                        "badem", "ceviz", "fındık", "findik", "kaju", "peanut", "pekan", "makadamya", "kestane"),
                List.of("hindistan cevizi", "kestane mantarı", "kestane mantari", "kestane balı", "kestane bali")
        ));

        map.put("DENIZ_URUNLERI", new AllergenGroup(
                "DENIZ_URUNLERI",
                "Deniz Ürünleri / Balık",
                List.of("balık", "balik", "fish", "deniz", "deniz_urunleri", "kabuklu", "shellfish",
                        "karides", "ton", "somon"),
                List.of("balık", "balik", "fish", "deniz ürünü", "deniz urunu", "shellfish", "karides",
                        "ton balığı", "ton baligi", "somon", "hamsi", "levrek", "çipura", "cipura",
                        "palamut", "uskumru", "sardalya", "istavrit", "mezgit", "alabalık", "alabalik",
                        "lüfer", "lufer", "midye", "kalamar", "ahtapot", "lakerda", "sushi"),
                List.of("deniz börülcesi", "deniz borulcesi", "tonik", "izotonik")
        ));

        map.put("SOYA", new AllergenGroup(
                "SOYA",
                "Soya",
                List.of("soya", "soy"),
                List.of("soya", "soy", "tofu", "tempeh", "edamame"),
                List.of("soyasız", "soyasiz")
        ));

        map.put("SUSAM", new AllergenGroup(
                "SUSAM",
                "Susam / Tahin",
                List.of("susam", "tahin", "sesame"),
                List.of("susam", "tahin", "sesame", "humus"),
                List.of("susamsız", "susamsiz")
        ));

        return Collections.unmodifiableMap(map);
    }

    // Besinin hem allergens etiketlerini hem de güvenlik yedeği olarak besin adını tarayarak kullanıcının alerjenleriyle eşleşenleri Türkçe olarak döndürür.
    public List<String> findMatchingAllergens(Food food, Collection<String> userAllergens) {
        if (food == null || userAllergens == null || userAllergens.isEmpty()) {
            return List.of();
        }

        LinkedHashSet<String> matchedLabels = new LinkedHashSet<>();

        for (String rawUserAllergen : userAllergens) {
            if (rawUserAllergen == null || rawUserAllergen.isBlank()) {
                continue;
            }
            Set<AllergenGroup> resolvedGroups = resolveGroupsForToken(rawUserAllergen);
            if (!resolvedGroups.isEmpty()) {
                for (AllergenGroup group : resolvedGroups) {
                    if (foodMatchesGroup(food, group)) {
                        matchedLabels.add(group.displayLabel);
                    }
                }
            } else {
                // Özel/standart dışı bir alerjen girilmişse doğrudan normalize eşleştirme uygula
                String normToken = foldTurkish(rawUserAllergen);
                if (foodMatchesRawToken(food, normToken)) {
                    matchedLabels.add(rawUserAllergen.trim());
                }
            }
        }

        return new ArrayList<>(matchedLabels);
    }

    // Kullanıcının kronik rahatsızlıklarına göre besin için Türkçe uyarı mesajları, risk ceza puanı ve sert eleme (çölyak/laktoz intoleransı) kararı üretir.
    public ChronicEvaluationResult evaluateChronicWarnings(Food food, Collection<String> chronicConditions) {
        if (food == null || chronicConditions == null || chronicConditions.isEmpty()) {
            return new ChronicEvaluationResult(List.of(), 0.0, false);
        }

        LinkedHashSet<String> warnings = new LinkedHashSet<>();
        double penalty = 0.0;
        boolean hardExcluded = false;

        double kcal = safe(food.getKcal());
        double protein = safe(food.getProtein());
        double carbs = safe(food.getCarbs());
        double fat = safe(food.getFat());
        double fiber = safe(food.getFiber());
        QualityRating rating = food.getQualityRating() != null ? food.getQualityRating() : QualityRating.IYI;
        String normCat = foldTurkish(food.getCategory());
        String normName = foldTurkish(food.getName());

        for (String rawCond : chronicConditions) {
            if (rawCond == null || rawCond.isBlank()) {
                continue;
            }
            String cond = foldTurkish(rawCond);

            // 1. Çölyak -> Gluten içeren ürünleri sert filtrele
            if (cond.contains("colyak") || cond.contains("celiac")) {
                if (foodMatchesGroup(food, ALLERGEN_GROUPS.get("GLUTEN"))) {
                    hardExcluded = true;
                    penalty += 100.0;
                    warnings.add("Çölyak hassasiyeti nedeniyle gluten içeren bu besin tüketilmemelidir.");
                }
            }

            // 2. Laktoz İntoleransı -> Süt/laktoz içeren ürünleri sert filtrele
            if (cond.contains("laktoz") || cond.contains("lactose")) {
                if (foodMatchesGroup(food, ALLERGEN_GROUPS.get("LAKTOZ"))) {
                    hardExcluded = true;
                    penalty += 100.0;
                    warnings.add("Laktoz intoleransı nedeniyle süt/laktoz içeren bu besin önerilmez.");
                }
            }

            // 3. Diyabet / İnsülin Direnci
            if (cond.contains("diyabet") || cond.contains("diabet") || cond.contains("insulin") || cond.contains("seker")) {
                if (carbs >= 30.0 && fiber < 3.0) {
                    penalty += 18.0;
                    warnings.add("Diyabet / İnsülin Direnci uyarısı: 100g'da yüksek karbonhidrat (" + round1(carbs) + "g) ve düşük lif (" + round1(fiber) + "g) kan şekerini hızlı yükseltebilir.");
                } else if (carbs >= 25.0 && (rating == QualityRating.KOTU || rating == QualityRating.COK_KOTU)) {
                    penalty += 15.0;
                    warnings.add("Diyabet / İnsülin Direnci uyarısı: İşlenmiş/rafine karbonhidrat içeriği nedeniyle porsiyon sınırlandırılmalıdır.");
                } else if (rating == QualityRating.COK_KOTU && carbs >= 15.0) {
                    penalty += 12.0;
                    warnings.add("Diyabet uyarısı: Düşük besin kalitesi ve şeker yoğunluğu glisemik dengeyi zorlayabilir.");
                }
            }

            // 4. Kolesterol / Kalp Sağlığı
            if (cond.contains("kolesterol") || cond.contains("kalp") || cond.contains("hiperlipidemi")) {
                boolean isUnhealthyHighFat = fat >= 18.0 && (
                        rating == QualityRating.KOTU || rating == QualityRating.COK_KOTU || rating == QualityRating.ORTA
                        || normCat.contains("fast food") || normCat.contains("tatli")
                        || normName.contains("sucuk") || normName.contains("salam") || normName.contains("sosis")
                        || normName.contains("kavurma") || normName.contains("kaymak") || normName.contains("tereyag")
                        || normName.contains("margarin") || normName.contains("kizartma") || normName.contains("mayonez")
                );
                if (isUnhealthyHighFat) {
                    penalty += 16.0;
                    warnings.add("Kolesterol / Kalp uyarısı: Yüksek yağ oranı (" + round1(fat) + "g/100g) nedeniyle sınırlı tüketilmelidir.");
                }
            }

            // 5. Hipertansiyon / Yüksek Tansiyon
            if (cond.contains("tansiyon") || cond.contains("hipertansiyon")) {
                boolean isSaltyProcessed = normCat.contains("fast food")
                        || normName.contains("sucuk") || normName.contains("salam") || normName.contains("sosis")
                        || normName.contains("pastirma") || normName.contains("salamura") || normName.contains("tursu")
                        || normName.contains("zeytin") || normName.contains("cips") || normName.contains("kraker")
                        || normName.contains("soya sosu") || normName.contains("salgam") || normName.contains("lakerda")
                        || (normCat.contains("sarkuteri") && (rating == QualityRating.KOTU || rating == QualityRating.COK_KOTU));
                if (isSaltyProcessed && (kcal >= 120.0 || normName.contains("tursu") || normName.contains("soya sosu") || normName.contains("salgam"))) {
                    penalty += 15.0;
                    warnings.add("Hipertansiyon uyarısı: Salamura, şarküteri veya fast food kaynaklı yüksek sodyum içerebilir.");
                }
            }

            // 6. Böbrek Hassasiyeti
            if (cond.contains("bobrek") || cond.contains("renal")) {
                if (protein >= 28.0) {
                    penalty += 12.0;
                    warnings.add("Böbrek hassasiyeti uyarısı: Çok yüksek protein yoğunluğu (" + round1(protein) + "g/100g) porsiyon kontrolü gerektirir.");
                }
            }
        }

        return new ChronicEvaluationResult(new ArrayList<>(warnings), penalty, hardExcluded);
    }

    // Bir besinin kullanıcı için alerjen veya sert kronik kısıt (çölyak/laktoz intoleransı) sebebiyle kesin olarak elenip elenmeyeceğini döner.
    public boolean isFoodHardExcluded(Food food, Collection<String> userAllergens, Collection<String> chronicConditions) {
        if (!findMatchingAllergens(food, userAllergens).isEmpty()) {
            return true;
        }
        return evaluateChronicWarnings(food, chronicConditions).isHardExcluded();
    }

    // Verilen besinin belirtilen alerjen grubuna girip girmediğini hem food.allergens hem de temizlenmiş food.name üzerinden kontrol eder.
    public boolean foodMatchesGroup(Food food, AllergenGroup group) {
        if (food == null || group == null) {
            return false;
        }

        // 1. Öncelik: Besinin yapısal allergens etiketleri
        if (food.getAllergens() != null) {
            for (String allergenTag : food.getAllergens()) {
                if (allergenTag == null || allergenTag.isBlank()) {
                    continue;
                }
                String normTag = foldTurkish(allergenTag);
                if (normTag.equals(foldTurkish(group.code))) {
                    return true;
                }
                for (String kw : group.tagKeywords) {
                    if (matchesKeyword(normTag, foldTurkish(kw))) {
                        return true;
                    }
                }
            }
        }

        // 2. Güvenlik yedeği: Besinin adı (açıkça alerjensiz olduğu belirtilen "laktozsuz", "glutensiz" vb. ürünler hariç tutularak)
        String rawFoldedName = foldTurkish(food.getName());
        if (isExplicitlyFreeOfGroup(rawFoldedName, group)) {
            return false;
        }

        String sanitizedName = sanitizeNameForGroup(food.getName(), group);
        if (!sanitizedName.isEmpty()) {
            for (String kw : group.nameKeywords) {
                if (matchesKeyword(sanitizedName, foldTurkish(kw))) {
                    return true;
                }
            }
        }

        return false;
    }

    // Besin adında ilgili alerjen grubunun açıkça bulunmadığını belirten ibareler ("laktozsuz", "glutensiz", "sütsüz" vb.) varsa yanlış pozitif isim eşleşmesini engeller.
    private boolean isExplicitlyFreeOfGroup(String foldedName, AllergenGroup group) {
        if (foldedName == null || foldedName.isEmpty() || group == null) {
            return false;
        }
        return switch (group.code) {
            case "LAKTOZ" -> foldedName.contains("laktozsuz") || foldedName.contains("sutsuz");
            case "GLUTEN" -> foldedName.contains("glutensiz") || foldedName.contains("gluten free") || foldedName.contains("gluten-free");
            case "YUMURTA" -> foldedName.contains("yumurtasiz");
            case "SOYA" -> foldedName.contains("soyasiz");
            case "SUSAM" -> foldedName.contains("susamsiz");
            default -> false;
        };
    }

    // Kullanıcının girdiği bir alerjen terimini hangi kanonik alerjen gruplarıyla eşleştiğini çözer.
    private Set<AllergenGroup> resolveGroupsForToken(String rawToken) {
        String norm = foldTurkish(rawToken);
        LinkedHashSet<AllergenGroup> matched = new LinkedHashSet<>();
        for (AllergenGroup group : ALLERGEN_GROUPS.values()) {
            if (norm.equals(foldTurkish(group.code))) {
                matched.add(group);
                continue;
            }
            for (String kw : group.tagKeywords) {
                if (matchesKeyword(norm, foldTurkish(kw))) {
                    matched.add(group);
                    break;
                }
            }
        }
        return matched;
    }

    // Standart grup dışındaki özel bir alerjen kelimesi için doğrudan besin etiketleri ve isimde arama yapar.
    private boolean foodMatchesRawToken(Food food, String normToken) {
        if (normToken.isEmpty()) {
            return false;
        }
        if (food.getAllergens() != null) {
            for (String tag : food.getAllergens()) {
                if (matchesKeyword(foldTurkish(tag), normToken)) {
                    return true;
                }
            }
        }
        return matchesKeyword(foldTurkish(food.getName()), normToken);
    }

    // İlgili grup için bilinen zararsız kalıpları (örn: "laktozsuz", "glutensiz", "badem sütü", "hindistan cevizi") isimden arındırır.
    private String sanitizeNameForGroup(String rawName, AllergenGroup group) {
        String norm = foldTurkish(rawName);
        if (norm.isEmpty()) {
            return norm;
        }
        for (String safePhrase : group.safeNamePhrasesToStrip) {
            norm = norm.replace(foldTurkish(safePhrase), " ");
        }
        return norm.replaceAll("\\s+", " ").trim();
    }

    // Kısa kelimeler (<= 4 harf: sut, ton, soy, egg, nuts) için kelime sınırı, uzun kök kelimeler için kapsama eşleştirmesi yapar.
    private boolean matchesKeyword(String haystack, String needle) {
        if (haystack == null || haystack.isEmpty() || needle == null || needle.isEmpty()) {
            return false;
        }
        if (haystack.equals(needle)) {
            return true;
        }
        if (needle.length() <= 4) {
            Pattern p = Pattern.compile("(^|[^a-z0-9])" + Pattern.quote(needle) + "([^a-z0-9]|$)");
            return p.matcher(haystack).find();
        }
        return haystack.contains(needle);
    }

    // Türkçe harfleri küçük harfe ve karşılaştırılabilir ASCII köküne katlar (İ->i, I/ı->i, ş->s, ğ->g, ü->u, ö->o, ç->c).
    public String foldTurkish(String input) {
        if (input == null) {
            return "";
        }
        String lower = input.trim().toLowerCase(TR_LOCALE);
        return lower
                .replace('ı', 'i')
                .replace('ş', 's')
                .replace('ğ', 'g')
                .replace('ü', 'u')
                .replace('ö', 'o')
                .replace('ç', 'c')
                .replace('_', ' ')
                .replaceAll("\\s+", " ")
                .trim();
    }

    private double safe(Double val) {
        return val != null ? val : 0.0;
    }

    private double round1(double val) {
        return Math.round(val * 10.0) / 10.0;
    }
}

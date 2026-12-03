package com.optimeal.service;

import com.optimeal.entity.Food;
import com.optimeal.enums.QualityRating;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Besin arama sonuçlarını Türkçe karakter/aksan duyarsız biçimde 5 öncelik katmanına göre puanlayıp sıralayan bileşendir.
@Component
public class FoodSearchRanker {

    private static final Locale TR_LOCALE = Locale.forLanguageTag("tr-TR");
    private static final Pattern WHITESPACE_PATTERN = Pattern.compile("\\s+");
    private static final Pattern TOKEN_TR_PATTERN = Pattern.compile("[a-z0-9çğıöşü]+");
    private static final Pattern TOKEN_ASCII_PATTERN = Pattern.compile("[a-z0-9]+");
    private static final Pattern PAREN_PATTERN = Pattern.compile("\\([^)]*\\)");

    private static final Set<String> NOUN_SUFFIXES_TR = Set.of(
            "i", "ı", "u", "ü",
            "si", "sı", "su", "sü",
            "yi", "yı", "yu", "yü",
            "ler", "lar", "leri", "ları",
            "in", "ın", "un", "ün",
            "nin", "nın", "nun", "nün"
    );

    private static final Set<String> ADJ_SUFFIXES_TR = Set.of(
            "li", "lı", "lu", "lü",
            "siz", "sız", "suz", "süz",
            "da", "de", "ta", "te",
            "dan", "den"
    );

    private static final Set<String> NOUN_SUFFIXES_ASCII = foldSet(NOUN_SUFFIXES_TR);
    private static final Set<String> ADJ_SUFFIXES_ASCII = foldSet(ADJ_SUFFIXES_TR);

    // Türkçe locale kurallarıyla (İ->i, I->ı) metni küçük harfe çevirip boşlukları normalize eder.
    public String normalizeTr(String input) {
        if (input == null) {
            return "";
        }
        String normalized = input.trim()
                .replace('İ', 'i')
                .replace('I', 'ı')
                .toLowerCase(TR_LOCALE);
        return WHITESPACE_PATTERN.matcher(normalized).replaceAll(" ").trim();
    }

    // Türkçe aksanlı karakterleri karşılaştırılabilir ASCII köküne katlar (ı->i, ş->s, ğ->g, ü->u, ö->o, ç->c).
    public String foldAscii(String input) {
        String tr = normalizeTr(input);
        if (tr.isEmpty()) {
            return "";
        }
        return tr.replace('ı', 'i')
                .replace('ş', 's')
                .replace('ğ', 'g')
                .replace('ü', 'u')
                .replace('ö', 'o')
                .replace('ç', 'c');
    }

    // Aday besin listesini verilen sorguya göre 5 katmanlı alaka puanıyla filtreler ve sıralar.
    public List<Food> rankFoods(List<Food> candidates, String rawQuery) {
        if (candidates == null || candidates.isEmpty()) {
            return List.of();
        }
        String trQuery = normalizeTr(rawQuery);
        if (trQuery.isEmpty()) {
            return candidates;
        }
        String asciiQuery = foldAscii(rawQuery);
        // Kısa sorgularda (<=2 harf: "su", "et") aksan katlama kapalı tutulur ("su" araması "süt"ü yakalamaz).
        boolean allowAsciiFallback = trQuery.equals(asciiQuery) && asciiQuery.length() >= 3;

        List<ScoredFood> scored = new ArrayList<>();
        for (Food food : candidates) {
            if (food == null || food.getName() == null) {
                continue;
            }
            int score = computeRelevanceScore(food, trQuery, asciiQuery, allowAsciiFallback);
            if (score > 0) {
                scored.add(new ScoredFood(food, score));
            }
        }

        scored.sort(
                Comparator.comparingInt((ScoredFood s) -> s.score).reversed()
                        .thenComparing(Comparator.comparingInt((ScoredFood s) -> qualityRank(s.food.getQualityRating())).reversed())
                        .thenComparingInt(s -> s.food.getName() != null ? s.food.getName().length() : Integer.MAX_VALUE)
                        .thenComparingLong(s -> s.food.getId() != null ? s.food.getId() : Long.MAX_VALUE)
        );

        List<Food> ranked = new ArrayList<>(scored.size());
        for (ScoredFood sf : scored) {
            ranked.add(sf.food);
        }
        return ranked;
    }

    private int computeRelevanceScore(Food food, String trQuery, String asciiQuery, boolean allowAsciiFallback) {
        String trName = normalizeTr(food.getName());
        String trCat = normalizeTr(food.getCategory());
        int score = scoreSingleScript(trName, trCat, trQuery, false);

        if (allowAsciiFallback) {
            String asciiName = foldAscii(food.getName());
            String asciiCat = foldAscii(food.getCategory());
            int asciiScore = scoreSingleScript(asciiName, asciiCat, asciiQuery, true);
            if (asciiScore > score) {
                score = Math.max(1, asciiScore - 1);
            }
        }
        return score;
    }

    private int scoreSingleScript(String name, String category, String q, boolean isAscii) {
        if (name.isEmpty() || q.isEmpty()) {
            return 0;
        }
        // Öncelik 1 (1000 puan): Besin adı sorguyla birebir eşleşiyor.
        if (name.equals(q)) {
            return 1000;
        }

        String baseName = stripParentheses(name);
        if (baseName.equals(q)) {
            return 960;
        }

        List<String> baseWords = extractWords(baseName, isAscii);
        List<String> allWords = extractWords(name, isAscii);

        if (q.contains(" ")) {
            if (baseName.startsWith(q) || name.startsWith(q)) {
                return 820;
            }
            List<String> qTokens = extractWords(q, isAscii);
            if (!qTokens.isEmpty() && allWordsContainQueries(baseWords, qTokens, isAscii)) {
                return 680;
            }
            if (name.contains(q)) {
                return 600;
            }
            if (!qTokens.isEmpty() && allWordsContainQueries(allWords, qTokens, isAscii)) {
                return 450;
            }
            if (category.contains(q)) {
                return 50;
            }
            return 0;
        }

        int firstKind = !baseWords.isEmpty() ? wordMatchKind(baseWords.get(0), q, isAscii) : 0;
        int headKind = !baseWords.isEmpty() ? wordMatchKind(baseWords.get(baseWords.size() - 1), q, isAscii) : 0;

        int bestBaseKind = 0;
        for (String w : baseWords) {
            bestBaseKind = Math.max(bestBaseKind, wordMatchKind(w, q, isAscii));
        }
        int bestAllKind = 0;
        for (String w : allWords) {
            bestAllKind = Math.max(bestAllKind, wordMatchKind(w, q, isAscii));
        }

        // Öncelik 2 (800-850 puan): Besin adı sorguyla (tam/isim kökü olarak) başlıyor ("Tavuk Göğsü", "Yulaf Ezmesi", "Yumurta Akı", "Et Sote").
        if (firstKind >= 2) {
            return headKind >= 2 ? 850 : 820;
        }

        // Öncelik 3A (750 puan): Besinin ana adı (son başat kelimesi) aranan besinle tam/iyelik ekiyle eşleşiyor ("Tam Yağlı İnek Sütü", "İçme Suyu", "Tam Buğday Ekmeği").
        if (headKind >= 2) {
            return 750;
        }

        // Öncelik 2B (700 puan): Besin adı aranan besinin sıfat/yapım haliyle başlıyor ("Sütlü Latte", "Etli Nohut", "Yulaflı Bisküvi").
        if (firstKind == 1) {
            return 700;
        }

        // Öncelik 3B (600-640 puan): Besin adının içinde tam kelime veya çekimli kelime olarak geçiyor.
        if (bestBaseKind >= 2) {
            return 640;
        }
        if (bestAllKind >= 2) {
            return 620;
        }
        if (bestAllKind == 1) {
            return 600;
        }

        // Yazım sırasında ilk kelimenin >=4 harflik öneki ("portak" -> "Portakal").
        if (q.length() >= 4 && !baseWords.isEmpty() && baseWords.get(0).startsWith(q)) {
            return 520;
        }

        // Öncelik 4 (350 puan): Besin adında alt dize (substring) olarak geçiyor ("Fırın Sütlaç", "Omlet").
        if (name.contains(q)) {
            return 350;
        }

        // Öncelik 5 (50 puan - EN SONA): Yalnızca kategori adı eşleşiyor, besin adında geçmiyor.
        if (category.contains(q)) {
            return 50;
        }
        return 0;
    }

    private boolean allWordsContainQueries(List<String> words, List<String> qTokens, boolean isAscii) {
        for (String qt : qTokens) {
            boolean matched = false;
            for (String w : words) {
                if (wordMatchKind(w, qt, isAscii) > 0 || (qt.length() >= 3 && w.startsWith(qt))) {
                    matched = true;
                    break;
                }
            }
            if (!matched) {
                return false;
            }
        }
        return true;
    }

    // 3 = birebir kelime, 2 = isim/iyelik çekimi (sütü, ekmeği, suyu), 1 = yapım/hal eki (sütlü, etli), 0 = eşleşmedi.
    private int wordMatchKind(String word, String q, boolean isAscii) {
        if (word.equals(q)) {
            return 3;
        }
        if (q.length() <= 2) {
            if ("su".equals(q)) {
                if ("suyu".equals(word) || "suyun".equals(word)) return 2;
                if ("sulu".equals(word) || "suda".equals(word)) return 1;
                return 0;
            }
            if ("et".equals(q)) {
                if ("eti".equals(word) || "etin".equals(word) || "etler".equals(word) || "etleri".equals(word)) return 2;
                if ("etli".equals(word) || "etsiz".equals(word)) return 1;
                return 0;
            }
            return 0;
        }

        Set<String> nounSuffixes = isAscii ? NOUN_SUFFIXES_ASCII : NOUN_SUFFIXES_TR;
        Set<String> adjSuffixes = isAscii ? ADJ_SUFFIXES_ASCII : ADJ_SUFFIXES_TR;

        List<String> stems = new ArrayList<>(2);
        stems.add(q);
        if (q.length() >= 4) {
            char last = q.charAt(q.length() - 1);
            String body = q.substring(0, q.length() - 1);
            if (last == 'k') {
                stems.add(body + (isAscii ? 'g' : 'ğ'));
            } else if (last == 't') {
                stems.add(body + 'd');
            } else if (last == 'p') {
                stems.add(body + 'b');
            } else if (last == 'ç' || (isAscii && last == 'c')) {
                stems.add(body + 'c');
            }
        }

        for (String stem : stems) {
            if (word.startsWith(stem)) {
                String rem = word.substring(stem.length());
                if (nounSuffixes.contains(rem)) {
                    return 2;
                }
                if (adjSuffixes.contains(rem)) {
                    return 1;
                }
            }
        }
        return 0;
    }

    private String stripParentheses(String text) {
        String stripped = PAREN_PATTERN.matcher(text).replaceAll(" ");
        return WHITESPACE_PATTERN.matcher(stripped).replaceAll(" ").trim();
    }

    private List<String> extractWords(String text, boolean isAscii) {
        List<String> words = new ArrayList<>();
        Matcher matcher = (isAscii ? TOKEN_ASCII_PATTERN : TOKEN_TR_PATTERN).matcher(text);
        while (matcher.find()) {
            words.add(matcher.group());
        }
        return words;
    }

    private int qualityRank(QualityRating rating) {
        if (rating == null) {
            return 3;
        }
        return switch (rating) {
            case COK_IYI -> 5;
            case IYI -> 4;
            case ORTA -> 3;
            case KOTU -> 2;
            case COK_KOTU -> 1;
        };
    }

    private static Set<String> foldSet(Set<String> source) {
        Set<String> folded = new HashSet<>();
        for (String s : source) {
            folded.add(s.replace('ı', 'i')
                    .replace('ş', 's')
                    .replace('ğ', 'g')
                    .replace('ü', 'u')
                    .replace('ö', 'o')
                    .replace('ç', 'c'));
        }
        return Collections.unmodifiableSet(folded);
    }

    private static class ScoredFood {
        final Food food;
        final int score;

        ScoredFood(Food food, int score) {
            this.food = food;
            this.score = score;
        }
    }
}

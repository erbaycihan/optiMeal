package com.optimeal.service;

import com.optimeal.entity.Food;
import com.optimeal.entity.PortionOption;

import java.util.List;

// Öneri motoru (RecommendationService) ve Akıllı Öğün Tamamlayıcı (SmartComboService) için kategori/ürün bazlı gerçekçi porsiyon sınırlarını ve etiketlerini belirleyen ortak politika yardımcı sınıfıdır.
final class FoodPortionPolicy {

    private FoodPortionPolicy() {
    }

    static final class PortionBounds {
        final double minGrams;
        final double maxGrams;
        final double naturalGrams;
        final boolean isPackagedSnackOrBar;
        final boolean isWholeFoodMeal;

        PortionBounds(double minGrams, double maxGrams, double naturalGrams,
                      boolean isPackagedSnackOrBar, boolean isWholeFoodMeal) {
            this.minGrams = minGrams;
            this.maxGrams = maxGrams;
            this.naturalGrams = naturalGrams;
            this.isPackagedSnackOrBar = isPackagedSnackOrBar;
            this.isWholeFoodMeal = isWholeFoodMeal;
        }
    }

    // Besinin adına, kategorisine, kalori yoğunluğuna ve standart porsiyon seçeneklerine göre gerçekçi gramaj sınırlarını hesaplar.
    static PortionBounds resolveBounds(Food food, HealthGuardService healthGuardService) {
        String name = healthGuardService.foldTurkish(food.getName());
        String cat = healthGuardService.foldTurkish(food.getCategory());
        double kcal = food.getKcal() != null ? food.getKcal() : 0.0;
        double prot = food.getProtein() != null ? food.getProtein() : 0.0;
        double carb = food.getCarbs() != null ? food.getCarbs() : 0.0;

        double naturalGrams = resolveNaturalPortionGrams(food);

        // 1. Saf yağlar (zeytinyağı, tereyağı, ghee, hindistan cevizi yağı vb. — yemek/kumpir içindeki "tereyağlı" ifadelerini yanlışlıkla kesmez) -> max 20g
        boolean isOil = (kcal >= 550.0 && prot < 3.0 && carb < 5.0)
                && (kcal >= 720.0
                || name.contains("yagi") || name.contains("tereyag") || name.contains("margarin")
                || name.contains("sade yag") || name.contains("ghee"));
        if (isOil) {
            double nat = naturalGrams > 0 ? Math.min(20.0, naturalGrams) : 10.0;
            double maxG = Math.min(20.0, Math.max(nat, nat * 2.0));
            return new PortionBounds(10.0, Math.max(10.0, maxG), nat, false, false);
        }

        // 2. Protein bar, çikolata, gofret, bisküvi, cips, tatlı, atıştırmalık -> bar max 70g (1-1.5 adet), diğerleri max 80g
        boolean isBar = name.contains("protein bar") || name.contains("enerji bar")
                || name.contains("yulaf bar") || name.contains("meyve bar") || name.contains(" bar");
        boolean isPackagedSnack = (isBar
                || cat.contains("atistirmalik") || cat.contains("tatli")
                || name.contains("cikolata") || name.contains("gofret") || name.contains("biskuvi")
                || name.contains("kraker") || name.contains("cips") || name.contains("kurabiye")
                || name.contains("kek") || name.contains("brownie") || name.contains("pasta")
                || name.contains("baklava") || name.contains("helva") || name.contains("lokum")
                || name.contains("dondurma") || name.contains("puding") || name.contains("waffle")
                || name.contains("donut") || name.contains("kruvasan"))
                && !name.contains("ezmesi") && !name.contains("kremasi");
        if (isPackagedSnack) {
            double hardCap = isBar ? 70.0 : 80.0;
            double multiplier = isBar ? 1.5 : 1.8;
            double nat = naturalGrams > 0 ? Math.min(hardCap, naturalGrams) : (isBar ? 50.0 : 40.0);
            double maxG = Math.min(hardCap, Math.max(nat, Math.round((nat * multiplier) / 10.0) * 10.0));
            double minG = Math.min(nat, 30.0);
            return new PortionBounds(Math.max(20.0, minG), Math.max(minG, maxG), nat, true, false);
        }

        // 3. Kuruyemiş, tohum, fıstık/fındık ezmesi, tahin, bal, reçel, pekmez, sos, protein tozu -> max 40g
        boolean isNutSpreadPowder = name.contains("ezmesi") || name.contains("kremasi")
                || name.contains("tahin") || name.contains("pekmez") || name.contains("bal")
                || name.contains("recel") || name.contains("marmelat")
                || name.contains("badem") || name.contains("ceviz") || name.contains("findik")
                || name.contains("fistik") || name.contains("kaju") || name.contains("antep")
                || name.contains("tohumu") || name.contains("cekirdegi") || name.contains("chia")
                || name.contains("keten") || name.contains("susam")
                || name.contains("whey") || name.contains("kazein") || name.contains("protein tozu")
                || name.contains("kolajen") || name.contains("kreatin") || name.contains("kakao")
                || name.contains("mayonez") || name.contains("ketcap") || name.contains("sos")
                || name.contains("salca") || name.contains("tatlandirici");
        if (isNutSpreadPowder && !name.contains("granola") && !name.contains("bar")
                && !name.contains("ekme") && !name.contains("sut") && !name.contains("yogurt")
                && !name.contains("salata") && !name.contains("corba")) {
            double nat = naturalGrams > 0 ? Math.min(40.0, naturalGrams) : 25.0;
            double maxG = Math.min(40.0, Math.max(nat, Math.round((nat * 2.0) / 5.0) * 5.0));
            return new PortionBounds(15.0, Math.max(15.0, maxG), nat, false, false);
        }

        // 4. Granola, yulaf, müsli, kahvaltılık gevrek -> max 80g
        boolean isGranolaOrOats = name.contains("granola") || name.contains("yulaf")
                || name.contains("musli") || name.contains("gevrek") || name.contains("cornflakes")
                || name.contains("pirinc patlagi") || name.contains("galeta") || name.contains("grissini");
        if (isGranolaOrOats && !name.contains("ekme") && !name.contains("sut")) {
            double nat = naturalGrams > 0 ? Math.min(80.0, naturalGrams) : 45.0;
            // Granola/yulafta 2x doğal porsiyon, sert tavan 80g
            double maxG = Math.min(80.0, Math.max(nat, Math.round((nat * 2.0) / 10.0) * 10.0));
            return new PortionBounds(30.0, Math.max(30.0, maxG), nat, name.contains("granola") || name.contains("gevrek"), name.contains("yulaf"));
        }

        // 5. Ekmek ve unlu mamuller -> max 90g (2-3 dilim), peynir ve şarküteri -> max 100g
        boolean isBreadOrBakery = name.contains("ekmek") || name.contains("ekmegi")
                || name.contains("lavas") || name.contains("simit") || name.contains("pogaca")
                || name.contains("acma") || name.contains("pide") || name.contains("bazlama")
                || name.contains("borek") || name.contains("tortilla");
        if (isBreadOrBakery) {
            double hardCap = (name.contains("ekmek") || name.contains("ekmegi")) ? 90.0 : 100.0;
            double nat = naturalGrams > 0 ? Math.min(hardCap, naturalGrams) : 50.0;
            double maxG = Math.min(hardCap, Math.max(nat, Math.round((nat * 2.0) / 10.0) * 10.0));
            return new PortionBounds(30.0, Math.max(30.0, maxG), nat, false, true);
        }

        boolean isCheeseOrDeli = name.contains("peynir") || name.contains("kasar") || name.contains("lor")
                || name.contains("labne") || name.contains("tulum") || name.contains("hellim")
                || name.contains("cottage") || name.contains("mozzarella") || name.contains("parmesan")
                || name.contains("sucuk") || name.contains("salam") || name.contains("sosis")
                || name.contains("pastirma") || name.contains("fume") || name.contains("jambon")
                || name.contains("zeytin");
        if (isCheeseOrDeli && !name.contains("borek") && !name.contains("pizza") && !name.contains("tost") && !name.contains("makarna")) {
            double hardCap = name.contains("zeytin") ? 50.0 : 100.0;
            double nat = naturalGrams > 0 ? Math.min(hardCap, naturalGrams) : 40.0;
            double maxG = Math.min(hardCap, Math.max(nat, Math.round((nat * 2.0) / 10.0) * 10.0));
            return new PortionBounds(20.0, Math.max(20.0, maxG), nat, false, true);
        }

        // 6. Et, tavuk, balık, yumurta, tofu -> max 220g (yumurta max 200g)
        boolean isEgg = name.contains("yumurta") || name.contains("omlet") || name.contains("menemen") || name.contains("cilbir");
        if (isEgg) {
            double hardCap = 200.0;
            double nat = naturalGrams > 0 ? Math.min(hardCap, naturalGrams) : 100.0;
            double maxG = Math.min(hardCap, Math.max(nat, Math.round((nat * 2.0) / 10.0) * 10.0));
            return new PortionBounds(50.0, Math.max(50.0, maxG), nat, false, true);
        }

        boolean isMeatFishPoultry = cat.contains("et, tavuk") || name.contains("tavuk") || name.contains("hindi")
                || name.contains("dana") || name.contains("kuzu") || name.contains("kofte")
                || name.contains("somon") || name.contains("ton baligi") || name.contains("levrek")
                || name.contains("cipura") || name.contains("hamsi") || name.contains("palamut")
                || name.contains("karides") || name.contains("tofu") || name.contains("biftek");
        if (isMeatFishPoultry && !cat.contains("turk ev yemekleri") && !cat.contains("fast food")) {
            double hardCap = 220.0;
            double nat = naturalGrams > 0 ? Math.min(hardCap, naturalGrams) : 150.0;
            double maxG = Math.min(hardCap, Math.max(nat, Math.round((nat * 2.0) / 10.0) * 10.0));
            return new PortionBounds(60.0, Math.max(60.0, maxG), nat, false, true);
        }

        // 7. İçecekler, süt, ayran, kefir -> max 330ml
        boolean isBeverage = cat.contains("icecek") || name.contains("sutu") || name.contains("sut ")
                || name.endsWith("sut") || name.contains("ayran") || name.contains("kefir") || name.contains("suyu")
                || name.contains("rtd");
        if (isBeverage) {
            double hardCap = 330.0;
            double nat = naturalGrams > 0 ? Math.min(hardCap, naturalGrams) : 200.0;
            double maxG = Math.min(hardCap, Math.max(nat, Math.round((nat * 2.0) / 10.0) * 10.0));
            boolean isPackagedRtd = name.contains("rtd") || name.contains("aromali") || name.contains("vanilyali")
                    || name.contains("cilekli") || name.contains("cikolatali") || name.contains("kakaolu");
            return new PortionBounds(100.0, Math.max(100.0, maxG), nat, isPackagedRtd, false);
        }

        // 8. Ev yemekleri, çorbalar, sebze, salata, yoğurt, meyve, pişmiş tahıl/bakliyat, fast food -> max 300-350g
        boolean isSoupOrStew = cat.contains("turk ev yemekleri") || name.contains("corba")
                || cat.contains("sebze, salata") || name.contains("yogurt") || name.contains("skyr");
        double hardCap = isSoupOrStew ? 320.0 : 280.0;
        if (cat.contains("fast food")) {
            hardCap = 260.0;
        }
        double nat = naturalGrams > 0 ? Math.min(hardCap, naturalGrams) : 150.0;
        double maxG = Math.min(hardCap, Math.max(nat, Math.round((nat * 2.0) / 10.0) * 10.0));
        boolean wholeFood = cat.contains("turk ev yemekleri")
                || cat.contains("ekmek, tahil")
                || cat.contains("sebze, salata")
                || cat.contains("kahvaltilik")
                || cat.contains("meyve");
        return new PortionBounds(50.0, Math.max(50.0, maxG), nat, false, wholeFood);
    }

    // Besinin portionOptions listesindeki ilk standart (doğal) porsiyon gramajını döndürür.
    static double resolveNaturalPortionGrams(Food food) {
        List<PortionOption> opts = food.getPortionOptions();
        if (opts == null || opts.isEmpty()) {
            return 100.0;
        }
        for (PortionOption opt : opts) {
            if (opt.getGramWeight() != null && opt.getGramWeight() > 0) {
                return opt.getGramWeight();
            }
        }
        return 100.0;
    }

    // Tekrarlı "(Önerilen Porsiyon)" ifadesi olmadan temiz, doğal porsiyon etiketi üretir.
    static String formatCleanPortionLabel(Food food, double grams) {
        List<PortionOption> opts = food.getPortionOptions();
        if (opts != null) {
            PortionOption closest = null;
            double closestDiff = Double.MAX_VALUE;
            for (PortionOption opt : opts) {
                if (opt.getGramWeight() == null || opt.getGramWeight() <= 0) continue;
                double diff = Math.abs(opt.getGramWeight() - grams);
                if (diff <= 5.0 && diff < closestDiff) {
                    closestDiff = diff;
                    closest = opt;
                }
            }
            if (closest != null && closest.getLabel() != null && !closest.getLabel().isBlank()) {
                return closest.getLabel().trim();
            }
        }
        return Math.round(grams) + "g";
    }
}

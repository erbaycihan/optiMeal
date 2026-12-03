package com.optimeal.service;

import com.optimeal.dto.DailyTotalsDto;
import com.optimeal.dto.MicronutrientItemSummaryDto;
import com.optimeal.enums.Gender;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Kullanıcının cinsiyetine göre 12 temel vitamin & mineral + diyet lifi için günlük referans (RDA) hedeflerini ve karşılama yüzdelerini hesaplayan yardımcı bileşendir.
@Component
public class MicronutrientReferenceHelper {

    // Cinsiyete uygun RDA hedeflerini DailyTotalsDto üzerine işler.
    public void populateRdaTargets(DailyTotalsDto targets, Gender gender, Double fiberTargetGrams) {
        if (targets == null) {
            return;
        }
        boolean isFemale = gender == Gender.FEMALE;

        double fiberTarget = (fiberTargetGrams != null && fiberTargetGrams > 0) ? fiberTargetGrams : 28.0;
        targets.setFiber(round1(fiberTarget));
        targets.setVitaminA(isFemale ? 700.0 : 900.0);
        targets.setVitaminC(isFemale ? 75.0 : 90.0);
        targets.setVitaminD(15.0);
        targets.setVitaminE(15.0);
        targets.setVitaminB12(2.4);
        targets.setFolate(400.0);
        targets.setCalcium(1000.0);
        targets.setIron(isFemale ? 18.0 : 8.0);
        targets.setMagnesium(isFemale ? 310.0 : 400.0);
        targets.setPotassium(isFemale ? 2600.0 : 3400.0);
        targets.setZinc(isFemale ? 8.0 : 11.0);
        targets.setSodium(2300.0);
    }

    // Alınan/ölçeklenen miktarlar ile RDA hedeflerini karşılaştırarak anahtar bazlı yüzde haritası üretir.
    public Map<String, Double> computeRdaPercentages(DailyTotalsDto amounts, DailyTotalsDto rdaTargets) {
        Map<String, Double> map = new LinkedHashMap<>();
        if (amounts == null || rdaTargets == null) {
            return map;
        }

        map.put("vitaminA", calcPercent(amounts.getVitaminA(), rdaTargets.getVitaminA()));
        map.put("vitaminC", calcPercent(amounts.getVitaminC(), rdaTargets.getVitaminC()));
        map.put("vitaminD", calcPercent(amounts.getVitaminD(), rdaTargets.getVitaminD()));
        map.put("vitaminE", calcPercent(amounts.getVitaminE(), rdaTargets.getVitaminE()));
        map.put("vitaminB12", calcPercent(amounts.getVitaminB12(), rdaTargets.getVitaminB12()));
        map.put("folate", calcPercent(amounts.getFolate(), rdaTargets.getFolate()));
        map.put("calcium", calcPercent(amounts.getCalcium(), rdaTargets.getCalcium()));
        map.put("iron", calcPercent(amounts.getIron(), rdaTargets.getIron()));
        map.put("magnesium", calcPercent(amounts.getMagnesium(), rdaTargets.getMagnesium()));
        map.put("potassium", calcPercent(amounts.getPotassium(), rdaTargets.getPotassium()));
        map.put("zinc", calcPercent(amounts.getZinc(), rdaTargets.getZinc()));
        map.put("sodium", calcPercent(amounts.getSodium(), rdaTargets.getSodium()));
        map.put("fiber", calcPercent(amounts.getFiber(), rdaTargets.getFiber()));
        return map;
    }

    // 12 vitamin/mineral + lif kalemini Türkçe ad, birim, grup ve RDA yüzdesiyle sıralı liste olarak döndürür.
    public List<MicronutrientItemSummaryDto> buildSummaryList(DailyTotalsDto amounts, DailyTotalsDto rdaTargets) {
        DailyTotalsDto safeAmounts = amounts != null ? amounts : new DailyTotalsDto();
        DailyTotalsDto safeTargets = rdaTargets != null ? rdaTargets : new DailyTotalsDto();

        List<MicronutrientItemSummaryDto> list = new ArrayList<>();
        list.add(item("vitaminA", "A Vitamini", "µg", "VITAMIN", safeAmounts.getVitaminA(), safeTargets.getVitaminA(), false));
        list.add(item("vitaminC", "C Vitamini", "mg", "VITAMIN", safeAmounts.getVitaminC(), safeTargets.getVitaminC(), false));
        list.add(item("vitaminD", "D Vitamini", "µg", "VITAMIN", safeAmounts.getVitaminD(), safeTargets.getVitaminD(), false));
        list.add(item("vitaminE", "E Vitamini", "mg", "VITAMIN", safeAmounts.getVitaminE(), safeTargets.getVitaminE(), false));
        list.add(item("vitaminB12", "B12 Vitamini", "µg", "VITAMIN", safeAmounts.getVitaminB12(), safeTargets.getVitaminB12(), false));
        list.add(item("folate", "Folat (B9)", "µg", "VITAMIN", safeAmounts.getFolate(), safeTargets.getFolate(), false));

        list.add(item("calcium", "Kalsiyum", "mg", "MINERAL", safeAmounts.getCalcium(), safeTargets.getCalcium(), false));
        list.add(item("iron", "Demir", "mg", "MINERAL", safeAmounts.getIron(), safeTargets.getIron(), false));
        list.add(item("magnesium", "Magnezyum", "mg", "MINERAL", safeAmounts.getMagnesium(), safeTargets.getMagnesium(), false));
        list.add(item("potassium", "Potasyum", "mg", "MINERAL", safeAmounts.getPotassium(), safeTargets.getPotassium(), false));
        list.add(item("zinc", "Çinko", "mg", "MINERAL", safeAmounts.getZinc(), safeTargets.getZinc(), false));
        list.add(item("sodium", "Sodyum", "mg", "MINERAL", safeAmounts.getSodium(), safeTargets.getSodium(), true));

        list.add(item("fiber", "Diyet Lifi", "g", "FIBER", safeAmounts.getFiber(), safeTargets.getFiber(), false));
        return list;
    }

    private MicronutrientItemSummaryDto item(String code,
                                             String label,
                                             String unit,
                                             String group,
                                             Double amount,
                                             Double target,
                                             boolean upperLimit) {
        double safeAmt = round1(amount != null ? amount : 0.0);
        double safeTgt = round1(target != null ? target : 0.0);
        double pct = calcPercent(safeAmt, safeTgt);
        return new MicronutrientItemSummaryDto(code, label, unit, group, safeAmt, safeTgt, pct, upperLimit);
    }

    private double calcPercent(Double amount, Double target) {
        double a = amount != null ? amount : 0.0;
        double t = target != null ? target : 0.0;
        if (t <= 0.0) {
            return 0.0;
        }
        return round1((a / t) * 100.0);
    }

    private double round1(double val) {
        return Math.round(val * 10.0) / 10.0;
    }
}

package com.optimeal.enums;

// Öğüne eklenen besinin miktar hesaplama türünü temsil eden sabit değerler kümesidir.
public enum PortionType {
    // Doğrudan gramaj ağırlığına göre hesaplama yapılacağını ifade eder.
    GRAMS,
    // Küçük porsiyon (0.75x) çarpanıyla hesaplama yapılacağını ifade eder.
    SMALL,
    // Orta porsiyon (1.0x) çarpanıyla hesaplama yapılacağını ifade eder.
    MEDIUM,
    // Büyük porsiyon (1.5x) çarpanıyla hesaplama yapılacağını ifade eder.
    LARGE,
    // Standart tekil porsiyon (1.0x) çarpanıyla hesaplama yapılacağını ifade eder.
    PORTION
}

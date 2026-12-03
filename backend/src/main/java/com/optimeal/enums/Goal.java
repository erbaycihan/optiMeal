package com.optimeal.enums;

// Kullanıcının temel beslenme ve vücut kompozisyonu hedefini temsil eden sabit değerler kümesidir.
public enum Goal {
    // Kalori açığı oluşturarak kilo verme ve yağ yakma hedefini ifade eder.
    LOSE_WEIGHT,
    // Yüksek protein desteğiyle kas kütlesini artırırken yağ oranını düşürme (recomposition) hedefini ifade eder.
    BUILD_MUSCLE_LOSE_FAT,
    // Mevcut kiloyu ve metabolik sağlığı koruma hedefini ifade eder.
    MAINTAIN_HEALTHY,
    // Kalori fazlası oluşturarak kilo ve kas hacmi kazanma (bulk) hedefini ifade eder.
    GAIN_WEIGHT
}

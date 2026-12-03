package com.optimeal.enums;

// Besinin uygulama içerisindeki yayınlanma durumunu temsil eden sabit değerler kümesidir.
public enum FoodStatus {
    // Kullanıcıların arama, öneri ve öğün ekleme ekranlarında aktif olarak görebildiği yayındaki besinleri ifade eder.
    PUBLISHED,
    // Yalnızca yöneticinin (ADMIN) katalog havuzunda görebildiği, henüz yayına alınmamış hazır besinleri ifade eder.
    CATALOG
}

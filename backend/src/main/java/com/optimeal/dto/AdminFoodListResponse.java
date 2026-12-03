package com.optimeal.dto;

import com.optimeal.entity.Food;

import java.util.ArrayList;
import java.util.List;

// Yönetici besin listeleme ve katalog arama uç noktalarında sayfalı veri ve durum sayaçlarını döndüren yanıt DTO sınıfıdır.
public class AdminFoodListResponse {

    // Geçerli sayfadaki besin kayıtlarının listesidir.
    private List<Food> items = new ArrayList<>();
    // Mevcut filtreye uyan toplam kayıt sayısıdır.
    private long totalElements;
    // Mevcut filtreye göre toplam sayfa sayısıdır.
    private int totalPages;
    // Sıfır tabanlı mevcut sayfa numarasıdır.
    private int page;
    // Sayfa başına kayıt boyutudur.
    private int size;
    // Veritabanında yayında (PUBLISHED) olan toplam besin sayısıdır.
    private long publishedCount;
    // Veritabanında katalog havuzunda (CATALOG) bekleyen toplam besin sayısıdır.
    private long catalogCount;
    // Veritabanındaki benzersiz kategori listesi.
    private List<String> categories = new ArrayList<>();

    // JSON serileştirme için parametresiz varsayılan yapıcı metottur.
    public AdminFoodListResponse() {
    }

    // Besin listesini döndürür.
    public List<Food> getItems() {
        return items;
    }

    // Besin listesini günceller.
    public void setItems(List<Food> items) {
        this.items = items != null ? items : new ArrayList<>();
    }

    // Toplam eşleşen kayıt sayısını döndürür.
    public long getTotalElements() {
        return totalElements;
    }

    // Toplam eşleşen kayıt sayısını günceller.
    public void setTotalElements(long totalElements) {
        this.totalElements = totalElements;
    }

    // Toplam sayfa sayısını döndürür.
    public int getTotalPages() {
        return totalPages;
    }

    // Toplam sayfa sayısını günceller.
    public void setTotalPages(int totalPages) {
        this.totalPages = totalPages;
    }

    // Mevcut sayfa numarasını döndürür.
    public int getPage() {
        return page;
    }

    // Mevcut sayfa numarasını günceller.
    public void setPage(int page) {
        this.page = page;
    }

    // Sayfa boyutunu döndürür.
    public int getSize() {
        return size;
    }

    // Sayfa boyutunu günceller.
    public void setSize(int size) {
        this.size = size;
    }

    // Yayındaki toplam besin sayısını döndürür.
    public long getPublishedCount() {
        return publishedCount;
    }

    // Yayındaki toplam besin sayısını günceller.
    public void setPublishedCount(long publishedCount) {
        this.publishedCount = publishedCount;
    }

    // Katalog havuzundaki toplam besin sayısını döndürür.
    public long getCatalogCount() {
        return catalogCount;
    }

    // Katalog havuzundaki toplam besin sayısını günceller.
    public void setCatalogCount(long catalogCount) {
        this.catalogCount = catalogCount;
    }

    // Kategori listesini döndürür.
    public List<String> getCategories() {
        return categories;
    }

    // Kategori listesini günceller.
    public void setCategories(List<String> categories) {
        this.categories = categories != null ? categories : new ArrayList<>();
    }
}

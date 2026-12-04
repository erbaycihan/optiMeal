# OptiMeal — Kişiselleştirilmiş Beslenme, Makro Optimizasyonu ve Karar Destek Sistemi

OptiMeal; bireysel metabolizma verilerini (Mifflin-St Jeor BMR ve TDEE), fiziksel hedefleri ve sağlık kısıtlamalarını (alerjiler ve kronik rahatsızlıklar) analiz ederek kişiye özel günlük kalori, makro (protein, karbonhidrat, yağ, lif), 12 vitamin/mineral (RDA) ve su hedefleri hesaplayan **Spring Boot + React Native (Expo Web & Mobil)** tabanlı bir Full-Stack uygulamadır.

---

## Ekran Görüntüleri

| Günlük Takip | Beslenme Skoru & Koç | Akıllı Tamamlayıcı | Haftalık Analiz & Telafi | Profil & Metabolizma |
| :---: | :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/01-gunluk-takip.png" width="165" alt="Günlük Takip" /> | <img src="docs/screenshots/02-beslenme-skoru-koc.png" width="165" alt="Beslenme Skoru ve Koç" /> | <img src="docs/screenshots/03-akilli-tamamlayici.png" width="165" alt="Akıllı Öğün Tamamlayıcı" /> | <img src="docs/screenshots/04-haftalik-analiz.png" width="165" alt="Haftalık Analiz ve Telafi" /> | <img src="docs/screenshots/05-profil-metabolizma.png" width="165" alt="Profil ve Metabolizma" /> |

---

## Öne Çıkan Özellikler

- **Kişiselleştirilmiş Metabolik Planlama (Onboarding):** Yaş, boy, kilo, cinsiyet, hedef (kilo verme, kas kazanma / yağ yakımı, koruma, kilo alma), tempo ve aktivite profiline göre BMR, TDEE, makro, lif, su ve tahmini hedef tarihi hesaplaması.
- **1092 Besinlik Türk Mutfağı & Sporcu Kataloğu:** 10 kategoride `PUBLISHED` (300 aktif besin) ve `CATALOG` (792 yönetici havuzu besini) ayrımıyla sunulan zengin besin veritabanı; gramaj ve porsiyon bazlı anlık ölçekleme.
- **Dinamik Öğün Kategorileri:** Varsayılan 4 öğüne ek olarak kullanıcıya özel öğün kategorileri ekleme, sıralama, yeniden adlandırma ve geçmişi koruyan soft-delete desteği.
- **Akıllı Karar Destek Motorları:**
  - **Önerilenler (`GET /api/recommendations/daily`):** Günlük kalan kalori ve makro açığına göre alerjen/kronik filtreli akıllı besin önerileri.
  - **Akıllı Öğün Tamamlayıcı (`Smart Combo`):** Kalan makro açığını 2–3 uyumlu besin kombinasyonuyla tek dokunuşta tamamlar.
  - **Bunun Yerine Ne Yesem? (`Smart Swap`):** Seçilen besin için mutfak rolüne uygun, daha sağlıklı alternatifler ve salt-okunur besin inceleme ekranı.
  - **Sağlık Koruma (`HealthGuardService`):** Laktoz, gluten, yumurta, kuruyemiş, soya, susam, deniz ürünleri alerjenleri ve diyabet, hipertansiyon, kolesterol, çölyak, böbrek hassasiyeti uyarıları.
- **Günlük Beslenme Skoru & Beslenme Koçu:** 0–100 puanlama (Kalori Uyumu, Makro Dengesi, Kalite ve Lif, Hidrasyon), belirgin limit aşımı uyarıları, mikro besin destek önerileri ve tek tıkla incelenebilir besin çipleri.
- **Haftalık Analiz & Calorie Banking (Kalori Telafisi):** Pazartesi–Pazar takvim haftası bazında 7 günlük performans, kilo geçmişi grafiği ve önceki günlerin sapmasını kalan günlere dağıtan güvenlik tabanlı (BMR / min 1200–1500 kcal) telafi modu.
- **Çoklu Platform Desteği:** Web tarayıcı (`460px` mobil görünüm çerçevesi) ve iOS / Android (Expo Go) üzerinde tek kod tabanıyla çalışır.

---

## Kurulum ve Çalıştırma

### Gereksinimler
- **Java 21** (Backend için; Maven Wrapper `mvnw` / `mvnw.cmd` proje içinde hazırdır)
- **Node.js 18+** ve **npm** (Frontend için)

### 1. Backend'i Çalıştırma (Spring Boot 3.3.4)
```bash
cd backend

# Windows:
.\mvnw.cmd spring-boot:run

# macOS / Linux:
./mvnw spring-boot:run
```
Backend `http://localhost:8080` adresinde başlar. İlk açılışta gömülü H2 veritabanı (`./data/optimeal`) otomatik oluşturulur, 1092 besinlik katalog yüklenir ve sunuma hazır 7 günlük demo verileri eklenir.

- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **H2 Veritabanı Konsolu:** `http://localhost:8080/h2-console` (`jdbc:h2:file:./data/optimeal`, kullanıcı: `sa`, parola boş)

### 2. Frontend'i Çalıştırma (Expo Web & Mobil)
```bash
cd frontend
npm install
npx expo start
```
- **Web tarayıcıda açmak için:** Terminalde `w` tuşuna basın veya `npx expo start --web` çalıştırın (`http://localhost:8081`).
- **Telefonda (Expo Go) açmak için:** Bilgisayar ve telefon aynı Wi-Fi ağındayken terminaldeki QR kodu okutun; giriş veya profil ekranındaki **API Ayarları** üzerinden yerel IP adresinizi (`http://<BILGISAYAR_IP>:8080/api`) test edip kaydedebilirsiniz.

---

## Hazır Demo Hesaplar

Uygulama ilk başlatıldığında `DataInitializer` tarafından otomatik oluşturulur; giriş ekranındaki tek dokunuşlu demo butonlarıyla da kullanılabilir:

| Rol | E-Posta | Parola | Profil Özeti |
|---|---|---|---|
| **Demo Kullanıcı** | `demo@optimeal.com` *(veya `user@optimeal.com`)* | `demo123` *(veya `user123`)* | Yağ yakımı hedefi, `LAKTOZ` alerjisi, Calorie Banking açık, 7 günlük laktozsuz menü & 4 haftalık kilo geçmişi |
| **Demo Yönetici** | `admin@optimeal.com` | `admin123` | Hacim kazanma (Bulk) hedefi, `YUKSEK_TANSIYON` sağlık profili, özel `Antrenman Sonrası` öğün kategorisi & admin katalog yönetimi |

---

## Mimari ve Teknoloji Yığını

- **Backend:** Java 21, Spring Boot 3.3.4, Spring Security 6 + JWT (`JJWT`), Spring Data JPA / Hibernate, H2 (Dev) & PostgreSQL (Prod profili), Springdoc OpenAPI (Swagger)
- **Frontend:** React Native 0.74.5, Expo SDK 51 (`~51.0.28`), React Navigation 6 (Native Stack + Bottom Tabs), Axios, AsyncStorage, `@expo/vector-icons`

---

## REST API Uç Noktaları

- **Kimlik Doğrulama (`/api/auth`):** `POST /register`, `POST /login`, `GET /me`
- **Profil & Kilo Geçmişi (`/api/profile`):** `POST /onboarding`, `GET /`, `PUT /`, `GET /weight-history`, `POST /weight-log`
- **Dinamik Öğün Kategorileri (`/api/meal-categories`):** `GET /`, `POST /`, `PUT /{id}`, `PUT /reorder`, `DELETE /{id}`
- **Günlük Öğünler & Akıllı Tamamlayıcı (`/api/meals`):** `GET /daily`, `POST /items`, `POST /items/batch`, `PUT /items/{itemId}`, `DELETE /items/{id}`, `POST /copy-yesterday`, `GET /smart-combo`
- **Besin Kataloğu, İnceleme & Swap (`/api/foods`):** `GET /search`, `GET /recommended`, `GET /favorites`, `POST /{id}/favorite`, `DELETE /{id}/favorite`, `GET /{id}/alternatives`, `GET /{id}/inspect`, `GET /`, `GET /{id}`
- **Öneri Motoru (`/api/recommendations`):** `GET /daily`
- **Analitik & Kalori Telafisi (`/api/analytics`):** `GET /daily-score`, `GET /weekly`, `GET /calorie-banking`, `PATCH /calorie-banking/toggle`
- **Su Takibi (`/api/water`):** `GET /`, `POST /add`, `POST /remove`
- **Yönetici Katalog Yönetimi (`/api/admin/foods`, `ADMIN` rolü):** `GET /`, `GET /catalog`, `GET /{id}`, `POST /`, `PUT /{id}`, `PATCH /{id}/publish`, `PATCH /{id}/unpublish`, `POST /publish-batch`, `DELETE /{id}`

---

## Testleri Çalıştırma

Backend entegrasyon ve algoritma test paketini çalıştırmak için:
```bash
cd backend
.\mvnw.cmd clean test
```
Testler bellek içi H2 veritabanında (`create-drop`) izole olarak çalışır.

# OptiMeal - Kişiselleştirilmiş Kalori, Makro & Mikro Besin Takip Sistemi

OptiMeal; bireysel metabolizma verilerini (Mifflin-St Jeor BMR ve TDEE), fiziksel hedefleri, sağlık kısıtlamalarını (alerji ve kronik durumlar) ve aktivite düzeyini analiz ederek kullanıcıya özel günlük kalori, makro (protein, karbonhidrat, yağ, lif), mikro (A vitamini, C vitamini, kalsiyum, demir) ve su tüketim hedefleri sunan modern bir Full-Stack web uygulamasıdır.

---

## 🚀 Hızlı Başlangıç (Tek Komutla Çalıştırma)

### Windows Kullanıcıları:
Proje ana dizinindeki `start.bat` dosyasını çift tıklayarak veya komut satırından çalıştırabilirsiniz:
```cmd
start.bat
```
Bu betik:
1. Spring Boot backend servisini (Port 8080) ayağa kaldırır.
2. Expo Metro Bundler servisini başlatır ve terminalde QR kodunu üretir.
3. Telefonunuzdaki **Expo Go** uygulaması ile QR kodu tarayarak uygulamayı anında açabilirsiniz!

### Manuel veya Ayrı Ayrı Çalıştırma:

#### 1. Backend:
```bash
cd backend
java -jar target/optimeal-backend-0.0.1-SNAPSHOT.jar
# Veya kaynak koddan çalıştırmak için:
# .\mvnw.cmd spring-boot:run   (Windows)
# ./mvnw spring-boot:run        (Linux/macOS)
```
Backend `http://localhost:8080` adresinde çalışır.

#### 2. Mobil Uygulama (Frontend - React Native Expo):
```bash
cd frontend
npx expo start
```
Terminalde çıkan QR kodu telefonunuzdaki **Expo Go** uygulaması ile taratınız:
- **Android:** Expo Go uygulamasını açıp "Scan QR code" butonuna dokunun.
- **iOS:** Standart Kamera uygulamasını açıp QR koduna odaklanın ve "Expo Go ile Aç" bildirimine dokunun.

---

## 📱 Yerel Ağ (Wi-Fi) ve Fiziksel Telefon Bağlantısı

Fiziksel cihazınızın bilgisayardaki Spring Boot backend'e erişebilmesi için:
1. Telefonunuz ve bilgisayarınız **aynı Wi-Fi ağına** bağlı olmalıdır.
2. Mobil uygulama ilk açıldığında otomatik olarak bilgisayarınızın yerel IP adresine (`http://<PC_IP>:8080/api`) bağlanacak şekilde yapılandırılmıştır.
3. Giriş ekranındaki veya Profil ekranındaki **"⚙️ API IP Ayarları"** butonuna dokunarak sunucu adresini anında test edebilir (Ping Test) ve değiştirebilirsiniz. Değişiklikler telefonun hafızasına (`AsyncStorage`) kaydedilir.

---

## 🔑 Hazır Demo Hesaplar (Data Seeding)

Uygulama ilk açıldığında `DataInitializer` ile aşağıdaki hesaplar ve 22'den fazla besin veritabanına otomatik yüklenir. Giriş ekranındaki **"⚡ Demo Kullanıcı Girişi"** veya **"👑 Demo Yönetici Girişi"** butonları ile şifre yazmadan tek dokunuşla test edebilirsiniz:

| Rol | E-Posta | Parola | Açıklama |
|---|---|---|---|
| **Standart Kullanıcı** | `user@optimeal.com` | `user123` | Örnek profil, makro hedefleri ve laktoz alerjisi tanımlı hazır kullanıcı |
| **Yönetici (Admin)** | `admin@optimeal.com` | `admin123` | Besin ekleme/güncelleme/silme yetkisine sahip yönetici hesabı |

---

## 🛠️ Mimari ve Teknoloji Yığını

- **Backend:** Java 21, Spring Boot 3.3.4
  - **Güvenlik:** Spring Security 6 & JWT (io.jsonwebtoken / JJWT 0.12.5), BCrypt parola şifreleme
  - **Veritabanı:** Spring Data JPA, Hibernate ORM
  - **Veritabanı Profilleri:**
    - `dev` profili: Sıfır harici kurulum için gömülü/dosya tabanlı H2 Database (`./data/optimeal`). H2 Web Konsolu: `http://localhost:8080/h2-console`
    - `prod` profili: PostgreSQL bağlantı konfigürasyonu (`application-prod.properties`)
- **Frontend (Mobil):** React Native (Expo SDK 51)
  - **Navigasyon:** React Navigation 6 (Native Stack + Bottom Tabs)
  - **İkonlar:** Expo Vector Icons (Ionicons)
  - **Durum & Saklama:** React Context API + `@react-native-async-storage/async-storage`
  - **HTTP:** Axios (JWT Interceptor, dinamik Base URL yönetimi)
- **Mimari Deseni:** Controller -> Service -> Repository -> Entity katmanlı REST mimarisi.

---

## 🧮 Hesaplama Formülleri & İş Mantığı

Backend `UserProfileService` sınıfında şu kurallar işletilmektedir:

1. **BMR (Mifflin-St Jeor Formülü):**
   - **Erkek:** `(10 × kilo) + (6.25 × boy) - (5 × yaş) + 5`
   - **Kadın:** `(10 × kilo) + (6.25 × boy) - (5 × yaş) - 161`
2. **TDEE (Aktivite Katsayısı):**
   - Egzersiz sıklığı (Hareketsiz: 1.20, 1-2 Gün: 1.35, 3-5 Gün: 1.55, 6-7 Gün: 1.75) ve egzersiz yoğunluğu matrisine göre katsayı 1.20 ile 1.90 arasında belirlenir.
   - `TDEE = BMR × Katsayı`
3. **Hedef Kalori:**
   - `LOSE_WEIGHT`: Hıza göre SLOW (-300 kcal), BALANCED (-500 kcal), AGGRESSIVE (-750 kcal)
   - `BUILD_MUSCLE_LOSE_FAT`: TDEE - 200 kcal
   - `MAINTAIN_HEALTHY`: TDEE
   - `GAIN_WEIGHT`: TDEE + 400 kcal
   - Güvenlik sınırı: Kadınlar için min 1200 kcal, Erkekler için min 1500 kcal.
4. **Makro & Lif Dağılımı:**
   - **Protein:** Kilo başına 1.6g - 2.2g (Kas yapımında 2.2g/kg, kilo vermede 2.0g/kg, kilo almada 1.8g/kg, korumada 1.6g/kg).
   - **Yağ:** Günlük kalori ihtiyacının %25'i (`(Hedef Kalori × 0.25) / 9`).
   - **Karbonhidrat:** Kalan kalorinin tamamı (`(Hedef Kalori - Protein kcal - Yağ kcal) / 4`).
   - **Lif:** Her 1000 kcal için en az 14g lif (`(Hedef Kalori / 1000) × 14`).
5. **Tahmini Hedefe Ulaşma Tarihi (Target Date):**
   - 1 kg yağ kaybı/kazancı ≈ 7700 kcal.
   - `Gereken Gün = (|Mevcut Kilo - Hedef Kilo| × 7700) / Günlük Kalori Açığı veya Fazlası`.
   - Bugüne hesaplanan gün sayısı eklenerek hedef tarih dinamik belirlenir ("18 Ağustos 2026 tarihinde hedefine varacaksın!").
6. **Günlük Su Hedefi:**
   - `Su (ml) = (Kilo × 35) + Egzersiz Yoğunluğu Ek Payı (250ml - 750ml)`.

---

## 📡 REST API Uç Noktaları

### Kimlik Doğrulama (Auth)
- `POST /api/auth/register` : Yeni kullanıcı kaydı
- `POST /api/auth/login` : Giriş ve JWT Token dönüşü
- `GET /api/auth/me` : Aktif kullanıcı bilgisi

### Profil & Onboarding
- `POST /api/profile/onboarding` : 5 adımlı sihirbaz verilerinin kaydedilmesi ve metabolik hedeflerin hesaplanması
- `GET /api/profile` : Kullanıcının güncel profili, BMR, TDEE, kalori, makro ve hedef tarihi
- `PUT /api/profile` : Fiziksel verileri veya hedefi güncelleme (hedefler anında yeniden hesaplanır)

### Günlük Takip & Öğünler
- `GET /api/meals/daily?date=YYYY-MM-DD` : Belirtilen günün 4 öğünü (Kahvaltı, Öğle, Akşam, Ara Öğün), alınan toplamlar ve hedefler
- `POST /api/meals/items` : Öğüne besin ekleme (porsiyon / gramaj desteği)
- `DELETE /api/meals/items/{id}` : Öğünden besin çıkarma

### Su Takibi
- `POST /api/water/add` : 1 bardak (+250 ml) ekleme
- `POST /api/water/remove` : 1 bardak (-250 ml) çıkarma
- `GET /api/water?date=YYYY-MM-DD` : Günlük su durumu

### Besin Kütüphanesi
- `GET /api/foods/search?q={query}` : Canlı besin ve yemek araması
- `GET /api/foods/recommended` : Tavsiye edilen temel besinler
- `GET /api/foods` : Tüm besin listesi

### Admin Yönetimi (`ADMIN` Rolü Zorunlu)
- `POST /api/admin/foods` : Tekil veya kompozit ev yemeği ekleme
- `PUT /api/admin/foods/{id}` : Yemek güncelleme
- `DELETE /api/admin/foods/{id}` : Yemek silme

---

## 🌟 Öne Çıkan Mobil Uygulama (React Native Expo) Özellikleri

1. **Adım Adım Onboarding Sihirbazı (Wizard):** Vücut ölçüleri, hedefler, alerji seçimleri ve yaşam tarzı girdileri ardından hedef kutlama ve makro sonuç ekranı.
2. **Canlı Alerji Uyarısı:** Kullanıcının sağlık profilinde laktoz, gluten, fıstık vb. alerjisi varsa ve bu alerjeni içeren bir besin seçerse modal üzerinde kırmızı ikaz banner'ı (`⚠️ DİKKAT: Bu besin profilinizdeki [Alerjen] alerjinizle uyuşmaktadır!`).
3. **Akıllı Porsiyon Hesaplayıcı:** Küçük (0.75x), Orta (1.0x), Büyük (1.5x), Standart Porsiyon veya serbest gramaj girişi ile canlı kalori, makro ve mikro besin önizlemesi.
4. **İnteraktif Su Takibi:** Hedeflenen litreye göre dinamik bardak simgeleri, animasyonlu dolum ve tek tıkla tüketim kaydı.
5. **Admin Paneli:** Kompozit ev yemekleri (Kuru Fasulye, Karnıyarık vb.) ve tekil besinler için lif, vitamin ve alerjen tanımlı yönetim arayüzü.

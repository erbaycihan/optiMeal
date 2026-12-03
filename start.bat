@echo off
chcp 65001 > nul
echo ========================================================
echo       OptiMeal - Akıllı Besin & Kalori Takip Sistemi
echo ========================================================
echo.

echo [1/2] Backend (Spring Boot 3) başlatılıyor... (Port: 8080)
start "OptiMeal Backend (Spring Boot)" cmd /k "cd backend && java -jar target\optimeal-backend-0.0.1-SNAPSHOT.jar"

echo [2/2] Frontend (React Native - Expo) başlatılıyor... (Metro: 8081)
start "OptiMeal Frontend (Expo Mobile)" cmd /k "cd frontend && npx.cmd expo start"

echo.
echo ========================================================
echo  OptiMeal Başarıyla Başlatıldı!
echo  Backend:           http://localhost:8080
echo  H2 Konsol:         http://localhost:8080/h2-console
echo.
echo  MOBİL UYGULAMA (EXPO GO):
echo  - Açılan terminaldeki QR kodu telefonunuzdaki
echo    "Expo Go" uygulamasıyla (iOS Kamera / Android Expo) taratınız.
echo  - Uygulama içinde API sunucusu varsayılan olarak yerel IP'ye
echo    bağlanır. Giriş ekranındaki IP Ayarları ile IP'yi
echo    istediğiniz zaman güncelleyebilir ve test edebilirsiniz.
echo.
echo  Demo Hesaplar:
echo   - Kullanıcı: user@optimeal.com / user123
echo   - Yönetici:  admin@optimeal.com / admin123
echo ========================================================
pause


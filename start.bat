@echo off
chcp 65001 > nul
echo ========================================================
echo   OptiMeal - Kişiselleştirilmiş Beslenme Takip Sistemi
echo ========================================================
echo.

echo [1/2] Backend (Spring Boot 3) başlatılıyor... (Port: 8080)
start "OptiMeal Backend (Spring Boot)" cmd /k "cd backend && call .\mvnw.cmd spring-boot:run"

echo [2/2] Frontend (React Native - Expo) başlatılıyor... (Port: 8081)
start "OptiMeal Frontend (Expo)" cmd /k "cd frontend && (if not exist node_modules call npm install) && npx expo start"

echo.
echo ========================================================
echo  OptiMeal Servisleri Başlatıldı!
echo  Backend API:       http://localhost:8080
echo  Swagger UI:        http://localhost:8080/swagger-ui.html
echo  H2 Konsol:         http://localhost:8080/h2-console
echo  Expo (Web/Metro):  http://localhost:8081
echo.
echo  Hazır Demo Hesaplar:
echo   - Kullanıcı: demo@optimeal.com / demo123
echo   - Yönetici:  admin@optimeal.com / admin123
echo ========================================================
pause


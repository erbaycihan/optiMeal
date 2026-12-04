#!/usr/bin/env bash
set -e

echo "========================================================"
echo "  OptiMeal - Kişiselleştirilmiş Beslenme Takip Sistemi"
echo "========================================================"
echo ""

echo "[1/2] Backend başlatılıyor (Port: 8080)..."
(cd backend && ./mvnw spring-boot:run) &
BACKEND_PID=$!

echo "[2/2] Frontend başlatılıyor (Port: 8081)..."
(cd frontend && { [ -d node_modules ] || npm install; } && npx expo start --web) &
FRONTEND_PID=$!

echo ""
echo "OptiMeal servisleri başlatıldı."
echo "Frontend (Web): http://localhost:8081"
echo "Backend API:    http://localhost:8080"
echo "Swagger UI:     http://localhost:8080/swagger-ui.html"
echo ""
echo "Durdurmak için CTRL+C tuşlayın."

trap "kill $BACKEND_PID $FRONTEND_PID 2>/dev/null || true" EXIT
wait

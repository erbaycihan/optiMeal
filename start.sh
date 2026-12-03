#!/usr/bin/env bash
echo "========================================================"
echo "      OptiMeal - Akıllı Besin & Kalori Takip Sistemi"
echo "========================================================"
echo ""

echo "[1/2] Backend başlatılıyor (Port: 8080)..."
(cd backend && java -jar target/optimeal-backend-0.0.1-SNAPSHOT.jar) &
BACKEND_PID=$!

echo "[2/2] Frontend başlatılıyor (Port: 5173)..."
(cd frontend && npm run dev) &
FRONTEND_PID=$!

echo ""
echo "OptiMeal servisleri başlatıldı."
echo "Frontend: http://localhost:5173"
echo "Backend:  http://localhost:8080"
echo ""
echo "Durdurmak için CTRL+C tuşlayın."

trap "kill $BACKEND_PID $FRONTEND_PID" EXIT
wait

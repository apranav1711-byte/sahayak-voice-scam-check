@echo off
cd /d "%~dp0"
docker compose up -d --build sahayak
if errorlevel 1 (
  echo Start Docker Desktop and try again.
  pause
  exit /b 1
)
echo Open http://localhost:3000/app.html#live and leave this window open.
python demo.py
if errorlevel 1 pause

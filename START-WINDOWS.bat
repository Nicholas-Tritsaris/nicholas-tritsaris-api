@echo off
setlocal
cd /d "%~dp0"
echo ========================================
echo      HANSHow NEBULA LAB - LOCAL SERVER
echo ========================================
where py >nul 2>nul
if errorlevel 1 (
  echo Python was not found. Install Python 3.10+ from https://www.python.org/downloads/ and enable Add Python to PATH.
  pause
  exit /b 1
)
if not exist .venv\Scripts\python.exe py -3 -m venv .venv
call .venv\Scripts\activate.bat
python -m pip install --upgrade pip
python -m pip install -r requirements.txt
echo.
echo Open on this laptop: http://127.0.0.1:8000
echo Find your Wi-Fi IPv4 address with: ipconfig
echo On your phone use: http://YOUR-LAPTOP-IP:8000
echo Keep this window open while testing.
echo.
python -m uvicorn app:app --host 0.0.0.0 --port 8000
pause

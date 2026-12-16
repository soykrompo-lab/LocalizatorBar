@echo off
cd /d "%~dp0"
call gradlew.bat build
if errorlevel 1 (
  echo.
  echo ERROR: la compilacion fallo. Revisa que java -version indique 25.
  pause
  exit /b 1
)
echo.
echo Listo. Tu mod esta en: build\libs\localizatorbar-1.0.0.jar
pause

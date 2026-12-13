@echo off
cd /d "%~dp0"

echo ==================================================
echo   Warehouse Management - Backend & Frontend Tests
echo ==================================================
echo.

echo [1/2] Running Backend Maven Tests...
pushd "%~dp0backend"
call mvn test
if errorlevel 1 (
    echo [WARN] Backend tests reported errors or Maven is not on PATH.
)
popd

echo.
echo [2/2] Running Frontend Vitest Tests...
pushd "%~dp0frontend"
call npm test
if errorlevel 1 (
    echo [WARN] Frontend tests reported errors or npm is not on PATH.
)
popd

echo.
pause

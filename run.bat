@echo off
setlocal EnableExtensions
rem Compile + run GrandStay with a console window that shows every error.
rem The JavaFX / MySQL paths come from paths.bat (it finds JavaFX by itself).

call "%~dp0paths.bat"
cd /d "%~dp0"
if not exist db.properties copy db.properties.example db.properties >nul

if defined FX goto :have_fx
echo.
echo  ==========================================================
echo   JavaFX SDK was not found on this computer.
echo  ==========================================================
echo.
echo   1) Open  https://gluonhq.com/products/javafx/
echo   2) Choose  JavaFX 25 / Windows / SDK / x64  and download the .zip
echo   3) Unzip it to  C:\javafx-sdk-25  so that this file exists:
echo        C:\javafx-sdk-25\lib\javafx.controls.jar
echo      (if you get  C:\javafx-sdk-25\javafx-sdk-25.0.1\lib  move the inner
echo       folder up one level)
echo   4) Double-click run.bat again.
echo.
echo   Already unzipped somewhere else? Paste that folder below
echo   (or drag it into this window) and press Enter - GrandStay
echo   will remember it in paths.local.bat.
echo.
set "P="
set /p "P=JavaFX folder: "
if defined P call :save_fx
if not defined FX goto :no_fx

:have_fx
set "JV=?"
for /f "tokens=2" %%v in ('javac -version 2^>^&1') do set "JV=%%v"
if "%JV%"=="?" goto :no_jdk
echo.
echo  JavaFX: %FX%
echo  JDK:    %JV%
if not exist "%MYSQL%" echo  NOTE: lib\mysql-connector-j.jar is missing - the app opens but cannot reach MySQL.
echo.
if exist out rmdir /s /q out
mkdir out
dir /s /b src\main\java\*.java > sources.txt
javac -encoding UTF-8 --module-path "%FX%" --add-modules javafx.controls,javafx.fxml -cp "%MYSQL%" -d out @sources.txt
if errorlevel 1 goto :compile_failed
xcopy /E /I /Y src\main\resources out >nul
java --module-path "%FX%" --add-modules javafx.controls,javafx.fxml -cp "out;%MYSQL%" com.grandstay.App
echo.
pause
exit /b 0

:compile_failed
echo.
echo  ===== COMPILE ERROR - copy the message above and send it to your AI / team =====
echo  JavaFX path: %FX%
echo  JDK:         %JV%
echo  (GrandStay needs JDK 25 and JavaFX 25 for Windows x64.)
echo.
pause
exit /b 1

:no_jdk
echo.
echo  javac was not found. Install JDK 25 (Adoptium or Oracle), tick
echo  "Add to PATH" in the installer, then run run.bat again.
echo.
pause
exit /b 1

:no_fx
echo.
echo  JavaFX is still not found. Install it first (steps above), then run run.bat again.
echo.
pause
exit /b 1

rem ---------- save the folder the user typed, so we never ask again ----------
:save_fx
set "CAND=%P%"
set CAND=%CAND:"=%
pushd "%CAND%" 2>nul
if errorlevel 1 goto :bad_fx
set "CAND=%CD%"
popd
if exist "%CAND%\lib\javafx.controls.jar" set "CAND=%CAND%\lib"
if not exist "%CAND%\javafx.controls.jar" goto :bad_fx
set "FX=%CAND%"
> "%~dp0paths.local.bat" echo set "FX=%CAND%"
echo   Saved in paths.local.bat - GrandStay will use this folder from now on.
exit /b

:bad_fx
echo.
echo   That folder does not contain javafx.controls.jar:
echo     "%CAND%"
echo   Give the folder that has javafx.controls.jar inside it (usually ...\lib).
exit /b

@echo off
rem Quiet launcher used by the desktop icon (GrandStay.lnk).
rem Compiles only when the code changed since the last build, then starts the app.
rem The folder goes to PowerShell in GS_ROOT, never as an argument.
call "%~dp0paths.bat"
cd /d "%~dp0"
set "GS_ROOT=%~dp0"
if not exist db.properties copy db.properties.example db.properties >nul
if not exist "%~dp0launcher\launcher.ps1" goto simple

powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0launcher\launcher.ps1" -Mode check
if not errorlevel 1 goto run

:build
if exist out rmdir /s /q out
mkdir out
dir /s /b src\main\java\*.java > sources.txt
javac -encoding UTF-8 --module-path "%FX%" --add-modules javafx.controls,javafx.fxml -cp "%MYSQL%" -d out @sources.txt
if errorlevel 1 goto failed
xcopy /E /I /Y src\main\resources out >nul

:run
rem Push the code to GitHub in the background: it never waits, and a failed push
rem never stops the app from opening. Anything that goes wrong lands in GrandStay-Error.txt.
if exist "%~dp0launcher\push.ps1" start "" /min powershell -NoProfile -WindowStyle Hidden -ExecutionPolicy Bypass -File "%~dp0launcher\push.ps1" -Quiet
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0launcher\launcher.ps1" -Mode run -Fx "%FX%" -Jar "%MYSQL%"
exit /b 0

:failed
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0launcher\launcher.ps1" -Mode failed
exit /b 1

:simple
if not exist out\com\grandstay\App.class goto simplebuild
goto simplerun

:simplebuild
if exist out rmdir /s /q out
mkdir out
dir /s /b src\main\java\*.java > sources.txt
javac -encoding UTF-8 --module-path "%FX%" --add-modules javafx.controls,javafx.fxml -cp "%MYSQL%" -d out @sources.txt
if errorlevel 1 exit /b 1
xcopy /E /I /Y src\main\resources out >nul

:simplerun
if exist "%~dp0launcher\push.ps1" start "" /min powershell -NoProfile -WindowStyle Hidden -ExecutionPolicy Bypass -File "%~dp0launcher\push.ps1" -Quiet
start "" javaw --module-path "%FX%" --add-modules javafx.controls,javafx.fxml -cp "out;%MYSQL%" com.grandstay.App
exit /b 0

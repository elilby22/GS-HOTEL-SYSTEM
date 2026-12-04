@echo off
rem Quiet launcher used by GrandStay.vbs / the desktop icon.
rem Recompiles every time, so an updated .java or .css file is always picked up.
call "%~dp0paths.bat"
cd /d "%~dp0"
if not exist db.properties copy db.properties.example db.properties >nul

if defined FX goto :build
mshta "javascript:alert('GrandStay needs the JavaFX 25 SDK for Windows and it was not found. A window will open with the steps.');close()"
start "" "%~dp0run.bat"
exit /b 1

:build
if exist out rmdir /s /q out
mkdir out
dir /s /b src\main\java\*.java > sources.txt
javac -encoding UTF-8 --module-path "%FX%" --add-modules javafx.controls,javafx.fxml -cp "%MYSQL%" -d out @sources.txt
if errorlevel 1 goto :failed
xcopy /E /I /Y src\main\resources out >nul
goto :start

:failed
mshta "javascript:alert('Compile error. A window will open with the details - send them to your AI / team.');close()"
start "" "%~dp0run.bat"
exit /b 1

:start
start "" javaw --module-path "%FX%" --add-modules javafx.controls,javafx.fxml -cp "out;%MYSQL%" com.grandstay.App
exit /b 0

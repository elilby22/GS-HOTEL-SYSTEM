@echo off
rem OPTIONAL: builds a real GrandStay.exe app folder (hotel icon, no Java needed on the other PC) with jpackage.
rem Needs JDK 25 (jpackage) and, for an .exe installer, the WiX Toolset. Result: dist\GrandStay\GrandStay.exe
call "%~dp0paths.bat"
cd /d "%~dp0"
if exist out rmdir /s /q out
if exist build rmdir /s /q build
mkdir out
mkdir build
dir /s /b src\main\java\*.java > sources.txt
javac -encoding UTF-8 --module-path "%FX%" --add-modules javafx.controls,javafx.fxml -cp "%MYSQL%" -d out @sources.txt || (pause & exit /b 1)
xcopy /E /I /Y src\main\resources out >nul
jar --create --file build\grandstay.jar --main-class com.grandstay.App -C out .
copy "%MYSQL%" build\ >nul
if exist dist rmdir /s /q dist
jpackage --type app-image --name GrandStay --input build --main-jar grandstay.jar --main-class com.grandstay.App --module-path "%FX%" --add-modules javafx.controls,javafx.fxml --icon grandstay.ico --dest dist --java-options "-Dfile.encoding=UTF-8"
copy db.properties dist\GrandStay\ >nul 2>nul
echo Done: dist\GrandStay\GrandStay.exe  (keep db.properties next to it)
pause

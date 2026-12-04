@echo off
rem ===== GrandStay: where JavaFX and the MySQL driver live =====
rem You normally do NOT need to edit this file: it looks for the JavaFX SDK by itself.
rem run.bat can ask you for the folder once and remembers it in paths.local.bat.
rem To force a path by hand, create paths.local.bat next to this file containing:
rem     set "FX=D:\javafx-sdk-25\lib"

rem 1) A path saved earlier wins.
if exist "%~dp0paths.local.bat" call "%~dp0paths.local.bat"

rem 2) MySQL JDBC driver jar (only needed at run time).
if not defined MYSQL set "MYSQL=%~dp0lib\mysql-connector-j.jar"
if not exist "%MYSQL%" for %%J in ("%~dp0lib\mysql-connector-j*.jar") do if exist "%%~J" set "MYSQL=%%~J"
if not exist "%MYSQL%" for %%J in ("%~dp0lib\*.jar") do if exist "%%~J" set "MYSQL=%%~J"

rem 3) JavaFX SDK: keep a valid FX, otherwise search the usual places.
if defined FX if exist "%FX%\javafx.controls.jar" goto :paths_done
set "FX="
call :try "%~dp0javafx-sdk"
call :try "%~dp0..\javafx-sdk"
call :try "C:\javafx-sdk"
call :try "C:\Program Files\Java\javafx-sdk"
call :try "C:\Program Files\javafx-sdk"
call :try "C:\Program Files (x86)\javafx-sdk"
call :try "%USERPROFILE%\javafx-sdk"
call :try "%USERPROFILE%\Downloads\javafx-sdk"
call :try "%USERPROFILE%\Desktop\javafx-sdk"
call :try "%USERPROFILE%\OneDrive\Desktop\javafx-sdk"
call :try "%USERPROFILE%\OneDrive\Downloads\javafx-sdk"
call :try "%LOCALAPPDATA%\javafx-sdk"
call :try "%ProgramData%\javafx-sdk"
call :try "D:\javafx-sdk"
call :try "E:\javafx-sdk"
call :try "F:\javafx-sdk"
if defined FX goto :paths_done

rem 4) One folder deeper: Downloads\<folder>\javafx-sdk-25.0.1, Desktop\<folder>\..., project folder
for /d %%A in ("%USERPROFILE%\Downloads\*") do if not defined FX call :try "%%~A\javafx-sdk"
for /d %%A in ("%USERPROFILE%\Desktop\*") do if not defined FX call :try "%%~A\javafx-sdk"
for /d %%A in ("%~dp0*") do if not defined FX call :try "%%~A"
for /d %%A in ("%~dp0..\*") do if not defined FX call :try "%%~A"

:paths_done
exit /b 0

rem ---------- helpers: do not edit ----------
:try
rem %1 = folder name without the version, e.g. C:\javafx-sdk
if defined FX exit /b
call :check "%~1"
for /d %%D in ("%~1*") do call :check "%%~D"
for /d %%D in ("%~1*\*") do call :check "%%~D"
exit /b

:check
rem %1 = a folder that may be the SDK root or its lib folder
if defined FX exit /b
if exist "%~1\javafx.controls.jar" if exist "%~1\javafx.fxml.jar" set "FX=%~1"
if exist "%~1\lib\javafx.controls.jar" if exist "%~1\lib\javafx.fxml.jar" set "FX=%~1\lib"
exit /b

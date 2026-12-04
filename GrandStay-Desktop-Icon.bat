@echo off
rem One-time setup: puts a "GrandStay" icon on your Desktop that starts the app.
rem Needs nothing installed: Windows PowerShell is part of Windows.
rem The folder is handed over in an environment variable, never as an argument, so a
rem trailing backslash or a space can not be turned into a quote character on the way in.
setlocal
set "ROOT=%~dp0"
set "GS_ROOT=%~dp0"
if not exist "%ROOT%launch.bat" goto nobat
if not exist "%ROOT%launcher\make-desktop-icon.ps1" goto nops
powershell -NoProfile -ExecutionPolicy Bypass -File "%ROOT%launcher\make-desktop-icon.ps1"
if errorlevel 1 goto failed
exit /b 0

:nobat
echo launch.bat is missing next to this file.
echo Extract the whole zip into the GrandStay folder first, then run this again.
pause
exit /b 1

:nops
echo launcher\make-desktop-icon.ps1 is missing next to this file.
echo Extract the whole zip into the GrandStay folder first, then run this again.
pause
exit /b 1

:failed
echo.
echo The icon could not be created.
echo The dialog lists the folder it failed on, and GrandStay-Error.txt next to run.bat has the details.
echo Take a photo of this window and send the file.
echo.
echo Another way, if you just want the icon now: double-click Create_Desktop_Icon.vbs (it is in this folder).
pause
exit /b 1

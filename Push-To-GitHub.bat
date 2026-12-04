@echo off
rem Manual backup for the automatic GitHub push: commits the project and pushes it.
setlocal
set "ROOT=%~dp0"
set "GS_ROOT=%~dp0"
if not exist "%ROOT%launcher\push.ps1" goto nops
powershell -NoProfile -ExecutionPolicy Bypass -File "%ROOT%launcher\push.ps1"
if errorlevel 1 goto failed
exit /b 0

:nops
echo launcher\push.ps1 is missing next to this file.
echo Extract the whole zip into the GrandStay folder first, then run this again.
pause
exit /b 1

:failed
echo.
echo The push did not finish. The dialog says why, and GrandStay-Error.txt next to run.bat has the details.
pause
exit /b 1

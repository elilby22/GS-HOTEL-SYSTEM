@echo off
rem Uploads this project to YOUR new empty GitHub repository (run once, by the team leader).
rem 1) On github.com create a new repository named GrandStay (Private, no README).  2) Copy its URL.  3) Run this file.
cd /d "%~dp0"
set /p URL=Paste the repository URL (https://github.com/USER/GrandStay.git): 
git init
git add .
git commit -m "Initial commit: GrandStay hotel management system (Java 25 + JavaFX 25)"
git branch -M main
git remote add origin %URL%
git push -u origin main
echo.
echo Done. Now invite your teammates: GitHub repo ^> Settings ^> Collaborators.
pause

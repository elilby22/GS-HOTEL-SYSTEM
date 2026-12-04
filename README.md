# GrandStay – Hotel Management System (Java 25 + JavaFX 25 + MySQL)

Login -> role-based dashboard -> every department has a working screen connected to MySQL.
English / Arabic (RTL) on every screen. Palette: Navy #17243A, Gold #C6A15B, background #F5F6F8.

* Full guide in Arabic (features, every file, tables, steps, troubleshooting): **docs/PROJECT_GUIDE_AR.md**
* GitHub + teamwork: **docs/GITHUB_STEPS_AR.md** and **CONTRIBUTING.md**
* Full explanation (screens, staff vs system users, multi-device live sync, icon): **docs/PROJECT_EXPLANATION_AR.md**
* Hand the project to another AI assistant: **AI_HANDOFF_PROMPT.md**

> Compiles cleanly with JDK 25 + JavaFX 25.0.1 (checked Dec 2026). Not yet click-tested on Windows / real MySQL 8: if something fails, send the message to your AI / team.
> Push to GitHub: the **Build** workflow compiles it with Java 25 and shows the exact errors (Actions tab).

## Quick start
1. Install **JDK 25**, **JavaFX SDK 25**, **MySQL 8**, and download the **MySQL Connector/J** jar (rename to `lib/mysql-connector-j.jar`).
2. Edit the two paths in `paths.bat`, then double-click `run.bat`. (Or `mvn javafx:run`.)
   For a desktop hotel icon: double-click `Create_Desktop_Icon.vbs` once, then start the app from the Desktop icon.
3. On the login screen the app checks MySQL. If the database is missing press **"Create the database now"**
   (it runs `database/grandstay.sql` for you). Your MySQL user/password go in `db.properties` (copy of `db.properties.example`).
4. Sign in, e.g. `ahmed.mostafa@grandstay.com` / `2420228` (password = university ID).

If MySQL is down the app still opens (built-in team accounts) and shows a clear "database not connected" message.

## Team accounts (password = university ID)
| Email | Password | Role |
|---|---|---|
| ahmed.mostafa@grandstay.com | 2420228 | Super Admin (all 12 departments) |
| ahmed.abdelmoneam@grandstay.com | 2420081 | Receptionist |
| shahd.ahmed@grandstay.com | 2420594 | Accountant |
| nourhan.abdelrahman@grandstay.com | 2421361 | Housekeeping Staff |
| mayada.saber@grandstay.com | 2421284 | Maintenance Staff |
| menna.talaat@grandstay.com | 2422039 | Restaurant Staff |
| mennaallah.mahmoud@grandstay.com | 2421249 | Tourism Staff |
| shahd.mahmoud@grandstay.com | 2420912 | Inventory Manager |
| shorouk.samir@grandstay.com | 2420578 | HR Manager |
| shaimaa.awad@grandstay.com | 2420625 | Reservations Agent |

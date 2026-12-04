# Prompt for another AI assistant (copy everything below the line and paste it as your FIRST message, then attach the project zip)

---

You are continuing a university project: **GrandStay – Hotel Management System**, a desktop app in **Java 25 + JavaFX 25** (plain JavaFX, FXML + JavaFX CSS, no web views, no Spring) with **MySQL 8** over JDBC.
The student writes to you in **Egyptian Arabic**. Reply in Egyptian Arabic, keep code, comments and identifiers in English.
I am attaching the full project zip. Read `README.md`, `docs/PROJECT_EXPLANATION_AR.md` and this brief first. Work in small, safe steps. After every change tell me which files changed and how to run it.

## 1. Hard constraints (never break)
- Java 25, JavaFX 25.0.1, Maven (`pom.xml`) or `run.bat` / `launch.bat` (javac + JavaFX SDK + mysql-connector jar; paths live only in `paths.bat`).
- Brand is fixed: Navy `#17243A`, Secondary Navy `#24344D`, Gold `#C6A15B`, Background `#F5F6F8`, Card `#FFFFFF`, Text `#202B3C`, Muted `#7A8493`, Border `#E5E8ED`, Success `#2E9D72`, Warning `#E6A23C`, Danger `#D9534F`. Fonts: Inter (EN), Cairo (AR). Design size 1440x900. Never change palette or fonts.
- Only effects JavaFX can do. Animations stay subtle and use the Animation API (`ui/Anim.java`).
- **Bilingual everywhere (EN + AR, RTL):** every visible string in both languages (`I18n.tr("English","عربي")`, or `i18n/messages_*.properties` for FXML/department keys). Status/type/role values are stored in MySQL in English and shown through `I18n.val(value)`. Language switch reloads the screen (`SceneManager.reload()`); root gets `NodeOrientation.RIGHT_TO_LEFT` in Arabic.
- Database: **PreparedStatement only** (`db/Dao.java`), always off the FX thread (`Ui.async(...)`). Connection settings only from `db.properties` (never hard-code passwords).
- Text colours are set explicitly in `grandstay.css` (`.root`, `.text-input`, `.stat-value2`). Do not remove them (on Windows dark mode the default text was white on white).
- Role-based access: an employee sees only the departments allowed by `model/Role.java`; other sections are not even built.
- Currency is **EGP** everywhere. Use the word **Price** (not "Total") for money fields of reservations/orders/bookings.
- Keep `database/grandstay.sql` and `src/main/resources/database/grandstay.sql` identical (SchemaInstaller uses the second one).

## 2. Project structure (`src/main/java/com/grandstay`)
- `App.java` entry (sets the hotel window icon `/icons/grandstay.png`) · `model/` Department, Role (permissions + stats, includes `Role.STAFF` = a record with no login), Employee, Stat
- `db/` Database, Dao, SchemaInstaller · `service/` AuthService (STAFF cannot sign in), StatService, Passwords (SHA-256), Session
- `ui/` SceneManager, I18n, Anim, Icons (SVG paths), DepartmentCard, Screens (department -> screen), **Ui** (stat cards, pills, tables, dialogs, toast, print, async, **`autoRefresh`** live-sync helper), NationalityField, EmailField, Nationalities
- `controller/` LoginController, DashboardController · `views/` ReservationsView, GuestsView, FrontDeskView, BillingView (custom screens)
- `crud/` EntityDef + FieldDef + Entities + **CrudView** = generic screen used by Rooms, Restaurant, Housekeeping, Maintenance, Tourism (+ Car/Marine/Safari), Inventory, Employees. `EntityDef` has `.sub()` (subtitle + icon), `.sum()`, `.lowStock()`, `.validate()` hooks.
- `reports/ReportsView` · resources: `fxml/`, `css/grandstay.css`, `i18n/messages*.properties`, `database/grandstay.sql`, `icons/grandstay.png` · `design/` HTML prototype · root: `grandstay.ico`, `paths.bat`, `run.bat`, `launch.bat`, `GrandStay.vbs`, `Create_Desktop_Icon.vbs`, `make_exe.bat`

## 3. What is implemented
1. Login (email + password, demo password = university ID), role-based dashboard, EN/AR toggle (RTL), DB status box with "Create the database now".
2. Reservations (live availability check, auto price), Guests (nationality typeahead, email domain field), Check-in/out (3-step flow), Billing (invoices, refunds, payment dialog, printable invoice with 14% VAT).
3. **Generic screens redesigned (new):** page header + subtitle, stat cards (total, top statuses, low stock, money sum), search + status/role filter, card-style table with coloured status pills and icon buttons, add/edit/delete dialogs, validation hook.
4. **Reports & Analytics rewritten (new):** KPI cards in EGP, 14-day revenue line chart, revenue by source (invoices / restaurant / tourism), room status pie, reservations / housekeeping / maintenance charts, brand-coloured charts in CSS.
5. **Employees (new):** two kinds of people in `employees`: system users (role with login, email + password required) and `STAFF` records such as cleaners (job title, phone, NO email/password, cannot sign in). Housekeeping "Assigned to" lists STAFF + HOUSEKEEPING_STAFF. Only a Super Admin can create/edit Super Admins (`Entities.validateEmployee`). Existing databases: run `database/upgrade_staff.sql` once.
6. **Live multi-device sync (new):** all devices point `db.properties` at one MySQL server. `Ui.autoRefresh` polls a cheap fingerprint every 5-8 s and reloads a screen only when data changed (CrudView, Guests, Reservations, Billing, Reports). Check-in/out screen is not auto-refreshed yet.
7. **Hotel icon (new):** window/taskbar icon, `grandstay.ico`, `Create_Desktop_Icon.vbs` (desktop shortcut that starts the app without a console), `make_exe.bat` (optional jpackage build, untested on Windows).

## 4. Honest status
- The project compiles cleanly with JDK 25 + JavaFX 25.0.1 and the redesigned screens were rendered and checked (EN and AR) against a MariaDB 11 test server loaded with `grandstay.sql`. It has NOT been run on the student's Windows machine or on real MySQL 8, and the add/edit dialogs, Windows launchers and `make_exe.bat` were not click-tested.
- Test accounts (password = ID): `ahmed.mostafa@grandstay.com / 2420228` (Super Admin), `ahmed.abdelmoneam@grandstay.com / 2420081` (Receptionist), `shahd.ahmed@grandstay.com / 2420594` (Accountant), see `README.md` for all.
- Setup: MySQL 8, copy `db.properties.example` to `db.properties`, then run `database/grandstay.sql` or press "Create the database now" (it drops and recreates the database).

## 5. Likely next tasks (ask the student which first)
- Full manual test on Windows in both languages and every role (especially add/edit dialogs in the redesigned screens, and the Employees form for STAFF vs system roles).
- Redesign and live-refresh the Check-in/Check-out screens; add notifications + profile dropdown in the header; real Settings page and password change.
- Dashboard charts for Super Admin (revenue line, reservations bar, occupancy donut).
- Replace SHA-256 with bcrypt/argon2 + salt; wrap check-in/out and payments in DB transactions; add DB indexes.
- Export invoice/arrivals to PDF/CSV; unit tests for `Dao`/services; `jpackage` installer; for use outside the local network, host MySQL online.

## 6. How to work with the student
- Small safe steps, simple Egyptian Arabic, say exactly which files changed and how to run.
- Never change colours or fonts, never remove bilingual support, ask before big redesigns.
- New screen checklist: (1) strings in EN+AR, (2) map it in `ui/Screens.java`, (3) add its table/columns to both `grandstay.sql` copies (+ an upgrade script for existing databases), (4) DB work inside `Ui.async`, (5) for live sync call `Ui.autoRefresh(...)`.

# Working on GrandStay as a team

1. **One owner per table/screen** (see `docs/PROJECT_GUIDE_AR.md`, section "تقسيم الفريق"). Edit only your own files; ask the owner before touching someone else's.
2. **Never work on `main` directly.** Create your branch: `git checkout -b feature/<your-name>-<screen>` (e.g. `feature/mona-rooms`).
3. Small commits with clear messages: `git add .` then `git commit -m "Rooms: add status filter"`.
4. Before you push: `git pull origin main` (get the latest), run `run.bat`, test your screen in **English and Arabic**.
5. `git push origin feature/<your-name>-<screen>` then open a **Pull Request** on GitHub. The team leader (Ahmed Mostafa) reviews and merges.
6. The **Build** check (GitHub Actions) must be green. If it is red, open the log, fix the compile error, push again.
7. Never commit `db.properties` (your MySQL password). Use `db.properties.example` as the template.
8. Changed a table? Update **both** `database/grandstay.sql` and `src/main/resources/database/grandstay.sql` (same content) and tell the other members.
9. Every visible text must exist in **English and Arabic** (`I18n.tr("English", "عربي")`).
10. Do not change the colours / fonts (see `grandstay.css`).

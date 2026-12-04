# رفع المشروع على GitHub والشغل الجماعي (خطوة بخطوة)

> الشخص اللي بيرفع أول مرة = قائد الفريق (أحمد مصطفى). الباقي بيعمل Clone.

## أ) تجهيز (مرة واحدة)
1. نزّل **Git** من https://git-scm.com واتأكد في الترمنال: `git --version`
2. اعمل حساب على https://github.com (لو مش عندك).
3. اضبط اسمك:
   ```
   git config --global user.name "Ahmed Mostafa"
   git config --global user.email "your-email@example.com"
   ```

## ب) قائد الفريق يرفع المشروع
1. على GitHub: **New repository** ← الاسم `GrandStay` ← **Private** ← **من غير** ما تضيف README ← Create.
2. انسخ رابط الريبو (شكله `https://github.com/USER/GrandStay.git`).
3. فك ضغط `GrandStay.zip` وافتح الفولدر (اللي فيه `pom.xml`) في الترمنال، ونفّذ **واحد من الاتنين**:
   - **الأسهل:** دوس مرتين على `push_to_github.bat` والصق الرابط.
   - **أو بإيدك:**
     ```
     git init
     git add .
     git commit -m "Initial commit: GrandStay"
     git branch -M main
     git remote add origin https://github.com/USER/GrandStay.git
     git push -u origin main
     ```
   لو طلب تسجيل دخول: هيفتح المتصفح، أو استخدم **Personal Access Token** (GitHub ← Settings ← Developer settings ← Tokens) بدل كلمة السر.
4. ادعُ الزملاء: الريبو ← **Settings ← Collaborators ← Add people** (حط حساباتهم).
5. (اختياري ومفيد) ادخل **Settings ← Branches ← Add rule** على `main` وفعّل *Require a pull request before merging*.

> ملف `db.properties` (باسورد MySQL) **متجاهَل** تلقائيًا ومش هيترفع. كل واحد بيعمل نسخته من `db.properties.example`.

## ج) الزميل يبدأ الشغل
```
git clone https://github.com/USER/GrandStay.git
cd GrandStay
copy db.properties.example db.properties      (واكتب باسورد MySQL بتاعك)
git checkout -b feature/اسمك-القسم            (مثال: feature/mona-rooms)
```
شغّل `run.bat`. لو ظهر كل شيء تمام، ابدأ في شاشتك.

## د) الشغل اليومي
```
git pull origin main                 (هات آخر تحديثات الفريق)
... عدّل ملفاتك وجرّب ...
git add .
git commit -m "Rooms: add status filter"
git push origin feature/اسمك-القسم
```
بعدها على GitHub هتلاقي زرار **Compare & pull request** ← اضغطه ← اكتب وصف ← Create.
قائد الفريق بيراجع ويدوس **Merge**. بعد الدمج الكل يعمل `git pull origin main`.

## هـ) الفحص التلقائي (GitHub Actions)
كل Push بيشغّل ملف `.github/workflows/build.yml` اللي بيترجم المشروع بـ Java 25. من تبويب **Actions**:
- ✅ أخضر = الكود بيترجم.
- ❌ أحمر = افتح اللوج، هتلاقي رسالة خطأ الترجمة، صلّحها وارفع تاني (أو ابعتها لأي ذكاء اصطناعي).

## و) مشاكل شائعة
- **تعارض (conflict)** في ملف: ده معناه اتنين عدّلوا نفس الأسطر. افتح الملف، هتلاقي `<<<<<<<` و`>>>>>>>`، اختار الصح، شيل العلامات، وبعدين `git add .` و`git commit`.
- **رفعت باسورد بالغلط:** غيّر الباسورد فورًا في MySQL، وشيل الملف من الـ git (`git rm --cached db.properties`).
- **مش عايز تضيّع شغلك قبل ما تسحب:** `git stash` ثم `git pull` ثم `git stash pop`.

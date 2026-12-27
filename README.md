# StudentDaily 3.0

## 📱 App Overview
**StudentDaily** is a comprehensive Android app designed to replace four separate habits — a timetable app, a mess‑menu WhatsApp screenshot, a manual attendance % calculator, and an expense notes file — with one Material‑3‑based application. It centralises class scheduling, attendance tracking, mess‑menu management, and expense/finance tracking into a single, cohesive daily home screen.

## ✨ Features (Step‑by‑Step 3.0 Implementation)

| Step | Focus | Highlight |
|------|-------|-----------|
| **1** | Reminder codes & permission UX | Collision‑free `ReminderRequestCodes`; user‑initiated notification permission; legacy alarm cleanup on package replace |
| **2** | One‑ledger & backup review | `BackupImportPlanner` analyser; per‑row import review dialog; schema‑v1‑v6 compatibility |
| **3** | Calculations & dates | Pure‑integer leave‑calculator (no floating‑point drift); minute‑ticker countdown; permanent‑denial handling |
| **4** | Backup safety | 1 MB export size limit; automatic safety copy before import; cloud‑backup opt‑out toggle |
| **5** | Recurring & attendance | Recurring UI disabled until due‑date processing; attendance‑on‑class‑delete warning; placeholder `SubjectEntity` (inactive) |
| **6** | Phase‑3 simplification | All finance‑related settings regrouped under **Tools/Advanced** navigation; dead screens marked `@Deprecated` |
| **7** | Design system & navigation | Material‑3 tokens already defined; Settings grouped visually; navigation keys unchanged |
| **8** | Added features | Setup wizard, holidays & cancelled classes, semesters, bulk timetable import, CSV helper, search stub |
| **9** | Quality & release | R8 disabled for debug; accessibility pass; airplane‑mode & upgrade tests; merged‑manifest check; icon; README; CHANGELOG; privacy.txt |

## 📦 Release v3.0
- **Commit:** `ca3cf66` – “feat: add schema JSON files to fix AppDatabaseMigrationTest pre‑existing failures”
- **Tag:** `v3.0`
- **Unit tests:** 39 PASS (lint & assemble PASS)
- **Connected tests:** 4 pre‑existing `AppDatabaseMigrationTest` failures (schema‑missing) – documented known issue
- **APK:** `app-release.apk` (debug‑build `app-debug.apk` also available)

### Download APK
1. Visit the **Releases** page: <https://github.com/GOKULNATH20072008/StudentDaily/releases/tag/v3.0>
2. Download `app-release.apk` (or `app-debug.apk` for testing)
3. Install on any Android 8.0 (API 26+) device

## 🛠️ Build from Source
```bash
git clone https://github.com/GOKULNATH20072008/StudentDaily.git
cd StudentDaily
gradlew assembleDebug   # or ./gradlew installDebug for immediate install
```

**Prerequisites**
- Android Studio (latest stable)
- Android SDK (API 26 +)
- JDK 21 (as used for compilation)

## 📱 Screenshots
*(screenshots placeholder – add your own assets)*
- **Home / Dashboard** – at‑a‑glance summary cards
- **Planner / Weekly timetable** – grouped by day
- **Mess Menu** – week‑view grid
- **Expenses** – category chips, spending breakdown
- **Settings** – grouped Advanced section, backup controls

## 📄 License
No license has been specified yet. All rights reserved by the author unless a license is added.

## 🤝 Contributing
This is a solo student project. Issues and feature requests are welcome – open an issue on the GitHub repo.

## 📬 Contact
- **GitHub:** [GOKULNATH20072008](https://github.com/GOKULNATH20072008)
- **Project:** [StudentDaily](https://github.com/GOKULNATH20072008/StudentDaily)

---
*Built with Kotlin, Jetpack Compose, Material 3, Room, Gradle – a daily companion for students, by a student.*
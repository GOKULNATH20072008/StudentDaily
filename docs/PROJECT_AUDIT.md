# StudentDaily Phase One Technical Audit

**Audit date:** 2026-12-26
**Scope:** Read-only implementation audit of the current StudentDaily worktree and a separate clone of XPENC.
**XPENC snapshot:** `C:/Users/gokul/AndroidStudioProjects/XPENC_reference`, XPENC v1.6.7+37, MIT licensed.

## Build Baseline

- Successful: `:app:testDebugUnitTest`
- Successful: `:app:assembleDebug`
- Successful: `:app:lintDebug`
- Unit tests: **20 passed, 0 failed**
- Instrumented tests exist but require a device/emulator and were not executed.
- Room schemas 11, 12, and 13 are exported under `app/schemas/com.example.studentdaily.data.AppDatabase/`.

The baseline required Android Studio JBR 25 from `C:\Program Files\Android\Android Studio1\jbr`; the shell did not have `JAVA_HOME` configured.

## Repository Summary

- Single-module native Android application using Kotlin, Jetpack Compose, Material 3, Room, Coroutines and Flow.
- MVVM with manual `ViewModelFactory`; ViewModels generally call DAOs directly and there is no repository/domain layer yet.
- Navigation is Compose `NavHost` with five tabs: Home, Planner, Mess, Expenses and Academic.
- Room database is at schema version 13 with migrations `1_2` through `12_13`.
- The current finance implementation uses paise (`Long`) in `Money` and transaction/account entities.
- The current student implementation includes timetable conflict detection, leave margin calculation, tasks, exams, mess modes and configurable academic grade scale.

## Verified Architecture

The application uses:

- `AppDatabase` with 12 entities and 12 DAOs.
- `StateFlow` / `Flow` for reactive UI state.
- `AppClock` for midnight-reactive date data.
- SharedPreferences for theme and dashboard preferences.
- AlarmManager plus private receivers for class, task, exam and meal reminders.
- JSON backup/restore with schema version 4.
- Shared design tokens and reusable Compose components.

## Critical Findings

### 1. PendingIntent request-code collision in reminder scheduling

`ClassReminderManager`, `PlannerReminderManager` and `MealReminderManager` assign alarm request codes in overlapping numeric ranges.

Current request-code families include:

- Class: `classId * 10 + 1/2/3`
- Task: `taskId * 10 + 1/2`
- Exam: `examId * 10 + 3/4`

Because `AlarmManager` identifies a broadcast by `PendingIntent` identity, overlapping request codes can replace or cancel another reminder even when the extras differ.

Affected files:

- `ClassReminderManager.kt`
- `PlannerReminderManager.kt`
- `MealReminderManager.kt`
- `AlarmReceiver.kt`

Acceptance criterion for a fix: every reminder has a stable namespace and request code that cannot collide across reminder types or entities.

### 2. Reset flow does not cancel all new reminder types

`SettingsViewModel.resetAllData()` cancels class alarms but does not cancel task/exam alarms or meal alarms.

Affected file: `ui/viewmodel/SettingsViewModel.kt`.

Acceptance criterion: reset cancels class, task, exam and meal reminders before clearing records and reconfigures only the reminders that remain enabled.

### 3. Notification permission flow is incomplete

`MainActivity` asks for POST_NOTIFICATIONS on first launch but does not implement rationale/permanent-denial handling or a settings deep link.

Affected file: `MainActivity.kt`.

Acceptance criterion: show rationale when appropriate, stop repeated prompts, and direct permanent denial to application details settings.

### 4. Migration coverage is insufficient

Room schema export exists and schema files 11–13 exist, but no `MigrationTestHelper` suite is present. The migration chain and legacy expense conversion need instrumented verification from every supported source version.

Affected file: `data/AppDatabase.kt`.

### 5. Finance operations need stronger integrity enforcement

`FinanceCalculator` handles paise, income, expense and transfer totals correctly in pure unit tests. Remaining gaps:

- No foreign keys for account references.
- Account deletion can leave dangling references.
- No atomic edit/delete transaction operation that recalculates a balance cache.
- No recurring transactions or budgets.
- Backup import does not fully validate transfer destinations and account IDs.
- Legacy expense data remains separate from the new ledger.

## Medium Findings

1. No repository layer. DAOs are called directly from ViewModels and backup/reset code.
2. MainActivity initializes all ViewModels eagerly and performs notification permission prompting during startup.
3. Exact-alarm permission changes may require explicit boot/time-change rescheduling on Android 16.
4. Android auto-backup remains enabled and custom backups are plaintext JSON unless a future encrypted format is implemented.
5. `Money.fromRupees(Double)` retains a Double input path for legacy imports even though persistent storage is paise/Long.
6. `AttendanceViewModel.markAttendance()` uses `LocalDate.now()` rather than `AppClock`; this should be unified for midnight and testability.
7. Academic grade values use Double for credits and grade points, which is not a financial integrity requirement but could use domain validation consistently.
8. Release optimization is disabled.

## Verified Resolved Findings

- Duplicate attendance rows: unique `(classId, date)` index exists.
- Duplicate mess menu entries: migration, save, replace-all and import paths deduplicate.
- Settings reset null NavHost teardown: reset clears tables and settings inside a Room transaction.
- Data clock: `AppClock` refreshes in `MainActivity.onResume()` and drives key date flows.
- Finance paise storage: new account/transaction ledger uses `Long` paise.
- Full backup entity coverage: ExportData currently includes classes, attendance, menu, expenses, settings, alert states, tasks, exams, grades, categories, accounts and transactions.

## Permission and Privacy Review

- No `INTERNET` permission.
- No SMS permission.
- Post-notification and exact-alarm permissions are the only sensitive runtime/API declarations.
- Receivers are private except `MainActivity`.
- Custom backup data is local but not encrypted.
- Android `allowBackup=true` and data extraction rules require explicit review before release.

## Recommended Remediation Sequence

1. Phase Two reminder namespaces and reset cancellation are implemented.
2. Phase Two backup import account/transaction validation is implemented.
3. Phase Two notification permission rationale/permanent-denial handling is implemented.
4. Instrumented migration test scaffolding is added; execution still requires a device/emulator.
5. Repositories and finance transaction atomicity remain for a later stability increment.

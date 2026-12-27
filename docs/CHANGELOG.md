# StudentDaily Changelog

## [Unreleased] — Modernization Program

### 2026-12-26 — Phase Six student modules upgrade

- Added `SNACKS` mess support with a 16:30 default reminder.
- Added attendance streak analytics: current present streak, longest present streak and longest absent streak.
- Added task priority filters and completed-task hiding in the Planner.
- Added academic internal, exam and total marks with Room v15 migration support.
- Unified attendance marking with the shared reactive AppClock date.
- Bumped backup export schema to v6.
- Added attendance streak and Room 14→15 migration test coverage.
- Verified 29 unit tests, debug assembly, lint and AndroidTest Kotlin compilation.

### 2026-12-26 — Phase Five finance overhaul

- Added Room v14 finance tables for category budgets, recurring transactions, persons, dues and savings goals.
- Added enum-safe Room converters and migration `13→14`.
- Added reactive Phase Five DAOs and complete backup/reset coverage.
- Expanded `FinanceViewModel` with category budgets, recurring rules, persons, dues and savings goals.
- Added FinanceScreen budget, dues, recurring and goal summaries plus add/edit dialogs.
- Added transaction editing support and person due-summary calculation.
- Added migration test coverage for 13→14 and person due integrity coverage.
- Verified 28 unit tests, debug assembly, lint and AndroidTest Kotlin compilation.

### 2026-12-26 — Phase Four navigation and dashboard

- Added an Academic tab start-destination option and route compatibility.
- Prevented already-selected bottom-navigation tabs from duplicating their destination.
- Made Home use the reactive AppClock date state.
- Added persisted dashboard switches for today's classes and quick actions.
- Expanded Home quick actions to Attendance, Tasks, Expenses and GPA.
- Added navigation and route-resolution unit coverage.
- Verified 27 unit tests, debug assembly and lint.

### 2026-12-26 — Phase Three design system

- Expanded semantic design tokens with academic, success, destructive, neutral and attendance meanings.
- Added sheet, icon-tile and reduced-motion token support.
- Added reusable loading, error and confirmation bottom-sheet components.
- Migrated the settings reset action to the shared confirmation sheet.
- Updated academic and attendance trend visuals to use semantic colors.
- Added design-token and reduced-motion unit coverage.
- Verified 25 unit tests, debug assembly, lint and AndroidTest Kotlin compilation.

### 2026-12-26 — Phase Two stability fixes

- Added separate reminder request-code namespaces for class, task, exam and meal alarms.
- Updated full-data reset to cancel task, exam and meal alarms.
- Added notification-permission rationale and permanent-denial settings handling.
- Added backup import validation for account IDs and transaction account references.
- Added Room MigrationTestHelper 11→12 and 12→13 instrumented test scaffolding.
- Added reminder request-code unit coverage.
- Verified 22 unit tests, debug assembly, lint and AndroidTest Kotlin compilation.

### 2026-12-26 — Phase One audit

- Audited the current StudentDaily source and build baseline.
- Cloned XPENC v1.6.7+37 into a separate read-only reference directory.
- Verified 20 unit tests, debug assembly and lint pass.
- Identified reminder PendingIntent request-code collisions and reset cancellation gaps.
- Confirmed Room schema exports 11–13 and migration code through 12→13.
- Updated Phase One audit, feature comparison, design, architecture, migration, roadmap and testing documentation.

Application source and database schemas were not modified as part of this Phase One audit. The existing worktree changes are implementation progress from prior phases and were preserved.

# StudentDaily Database Migration Plan

## Current State

- Room database version: **13**
- Export schemas: versions 11, 12 and 13
- Migrations: `1_2` through `12_13`
- No destructive fallback migration is used

## Verified Migration Chain

| Migration | Purpose |
|---|---|
| 1→2 | Base core tables |
| 2→3 | Notification settings and alert state |
| 3→4 | Notification sound/vibration |
| 4→5 | Menu index cleanup |
| 5→6 | Class color |
| 6→7 | Class codes |
| 7→8 | Category compatibility |
| 8→9 | Start destination |
| 9→10 | Attendance/menu dedupe |
| 10→11 | Tasks, exams, grades and expense categories |
| 11→12 | Finance accounts and transactions |
| 12→13 | Task/exam reminder switches |

## Required Migration Tests

Before the next schema bump, add instrumented `MigrationTestHelper` coverage for:

- 9→10 attendance/menu dedupe
- 10→11 Phase Two tables
- 11→12 account and expense conversion
- 12→13 reminder columns and defaults
- 13→14 category budgets, recurring transactions, persons, dues and savings goals
- 14→15 academic internal, exam and total mark columns
- Direct upgrade 1→13
- Upgrade to a live database with legacy duplicate records
- Upgrade with an existing account ID 1

An initial `AppDatabaseMigrationTest` instrumented suite now compiles for 11→12 and 12→13. Device execution is still required before the migration is considered runtime-verified.

Assertions must cover:

- No row loss
- Required default values
- Correct legacy expense conversion to paise
- Unique index presence
- No duplicate mess menu rows
- No duplicate attendance rows

## Future Finance Migration

The next finance schema should add only after tests and domain decisions:

- Budgets and budget alerts
- Recurring rules
- Person and person-entry tables
- Optional savings goals
- Atomic balance cache or recalculation invariant
- Account icons and currency metadata

## Migration Rules

- Never use `fallbackToDestructiveMigration()`.
- Never use Float/Double money as a Room persisted calculation value.
- Preserve legacy tables until rollback and validation criteria are complete.
- Export every schema version.
- Validate non-null defaults and indexes in migration SQL.
- Add tests before bumping the version.

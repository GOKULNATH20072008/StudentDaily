# StudentDaily Architecture

## Current Architecture

```text
Compose Screens
      |
      v
ViewModels / AndroidViewModels
      |
      v
Room DAOs + SharedPreferences
      |
      v
Room SQLite
```

The app is a single Android module. Manual `ViewModelFactory` supplies DAOs and application context to ViewModels.

## Strengths

- MVVM separation is recognizable.
- Compose state is collected lifecycle-aware.
- Room is the local source of truth.
- Pure financial, leave, conflict and GPA helpers are unit-testable.
- AppClock centralizes reactive date changes.
- Backup and migration logic are organized in dedicated ViewModels/database code.

## Risks

- ViewModels call DAOs directly, so database and presentation concerns remain coupled.
- No repository interfaces or use-case/domain boundary.
- Financial mutations are not yet centralized under atomic repository operations.
- Alarm scheduling is implemented in several classes with a shared PendingIntent namespace risk.
- SharedPreferences is used directly in multiple ViewModels instead of one preferences abstraction.

## Recommended Incremental Architecture

Introduce repositories only where they reduce risk:

1. `FinanceRepository`
2. `BackupRepository`
3. `ReminderScheduler`
4. `PreferencesRepository`
5. Optional student repositories for planner and attendance.

Do not split the app into modules unless build time or feature boundaries justify it.

## State Rules

- Room/DAO Flow is the source of truth for persisted records.
- ViewModels expose immutable `StateFlow<UiState>` or focused read-only StateFlows.
- UI events mutate state through named ViewModel functions.
- Coroutines must remain lifecycle-aware.
- Financial mutations must use `withTransaction`.

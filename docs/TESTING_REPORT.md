# StudentDaily Phase One and Phase Two Testing Report

## Executed in this audit

| Check | Result |
|---|---|
| `:app:testDebugUnitTest` | Passed: 29 tests, 0 failures |
| `:app:assembleDebug` | Passed |
| `:app:lintDebug` | Passed |
| `:app:compileDebugAndroidTestKotlin` | Passed |
| Room schema export 13 | Generated under `app/schemas/` |
| XPENC source clone | Completed into separate reference directory |

Build command used Android Studio JBR 25 from `C:\Program Files\Android\Android Studio1\jbr`.

## Unit Test Areas

- Money and finance invariants
- Attendance leave/target calculations
- Timetable conflict detection
- GPA calculations
- Attendance monthly aggregation
- Task/exam reminder schedules
- Meal reminder schedules
- Backup schema compatibility
- App type converters
- Reminder PendingIntent namespace separation
- Design token fallback, semantic meaning and reduced-motion behavior
- Navigation route resolution and academic start-tab compatibility
- Person dues, category finance tools and Room 13→14 migration source
- Attendance streaks, Snacks mess support and Room 14→15 migration source

## Not Executed

- Android instrumented tests require a connected emulator/device.
- Room migration tests require an emulator/device; migration test source is compiled but not runtime-executed.
- UI navigation and theme visual tests require device/test-runner validation.
- Reminder delivery requires permission-enabled device/emulator validation.
- Backup restore requires valid and corrupt file scenarios on-device.

## Known Verification Gap

The room schema exists, but migration behavior is not yet machine-tested. This must be resolved before adding schema version 14.

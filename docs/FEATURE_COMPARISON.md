# StudentDaily vs XPENC Feature Comparison

| Area | XPENC implementation | StudentDaily current status | Modernization target |
|---|---|---|---|
| Money | Integer paise, no persistent Double | Finance ledger uses `Long` paise; legacy expense limits remain Double | Centralize currency/domain primitives; remove legacy monetary Double paths |
| Accounts | Cash, bank, card, pay-later, prepaid, goal, loan | Cash, bank, wallet, credit card, opening balance | Add icons, archiving, linked instruments, atomic balances |
| Transactions | Income, expense, transfer, person, corrections, split/hybrid | Income, expense, transfer | Add edit, date/time, search/sort/filter, recurring, persons, corrections |
| Budgets | Category budgets, cycles, rollover, overflow | Expense daily/weekly/monthly limits | Category budgets, progress, rollover and threshold alerts |
| Persons | Individual/group dues, settlements, account-linked movements | Not implemented | Person ledger, dues, settlement and non-income reporting |
| Savings | Goals, transfers and progress | Not implemented | Account-linked goals and progress |
| Recurring | Rules, estimates and reconciliation | Not implemented | Safe recurring rule engine and WorkManager posting |
| Analytics | Pie/bar/trend, net worth, statements | Monthly summary/donut plus attendance and GPA charts | Daily/weekly/monthly/yearly trends and report export |
| Search | Global pages, records and exact amounts | Finance and lists have basic filters | Unified global search and advanced record filters |
| Navigation | Configurable bottom bar and More | Five fixed Compose tabs | Preserve fixed baseline, then add customization |
| Dashboard | Reorderable widgets and desktop layout | Customizable Upcoming/Mess/Expense cards | Student-oriented widget system and responsive layout |
| Planner | Not the primary product | Timetable, tasks, exams and calendar | Calendar, reminders, priority and conflict analytics |
| Attendance | N/A | Subject attendance, target, leave margin, monthly bars | Trend analytics and edge-case validation |
| Mess | N/A | Weekly/timetable/daily menu and meal reminders | Enhanced customization and widgets |
| Academic | N/A | SGPA/CGPA, target and configurable max grade point | Configurable grading scale and mark/semester analytics |
| Backup | JSON, encrypted, auto backup, retention | Plain JSON v4 export/import, full entity coverage | Validation, corruption checks, encrypted optional backup |
| Security | PIN, TOTP, biometric, screenshot protection | No app lock | Optional Android BiometricPrompt/PIN policy |
| Widgets | Balance, budget, quick add, monthly summary | No Glance widgets | Schedule, mess and finance widgets |
| Capture | SMS/share/screenshot/voice | No capture | Evaluate share-intent/Photo Picker and no broad permissions |

## Adoption Boundary

XPENC's visual and ledger ideas are primary references. Student-specific modules remain StudentDaily's differentiating identity.

Do not adopt:

- XPENC application name or branding
- XPENC assets or copied source
- Mandatory cloud sync
- Broad SMS/storage permissions
- Flutter architecture or dependencies
- XPENC-specific app mode complexity unless a measurable StudentDaily need appears

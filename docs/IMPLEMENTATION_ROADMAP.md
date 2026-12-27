# StudentDaily 2.0 Implementation Roadmap

## Phase 1 — Comprehensive Audit

Status: Complete

Deliverables:

- StudentDaily repository audit
- XPENC implementation analysis
- Feature comparison
- Design comparison
- Critical risk list
- Migration and testing plans

## Phase 2 — Stability and Quick Fixes

Status: Complete for the verified source fixes


1. [x] Fix reminder PendingIntent namespace collisions.
2. [x] Cancel task, exam and meal reminders during full reset.
3. [x] Complete POST_NOTIFICATIONS rationale/permanent-denial handling.
4. [x] Add Room migration test source and compile it.
5. [x] Validate backup import account and transfer references.
6. [ ] Centralize date/clock use through repositories.
7. [ ] Add finance repository/transaction atomicity.

## Phase 3 — Design System

Status: Complete for the centralized token/component baseline

- Complete semantic tokens.
- Unify remaining colors and shapes.
- Standardize dialogs, sheets and empty/loading states.
- Add visual/theme testing.

## Phase 4 — Navigation and Dashboard

Status: Complete for the fixed-tab and customizable dashboard baseline

- Preserve the fixed baseline navigation.
- Add customizable bottom tabs with strict back-stack behavior.
- Improve Home dashboard widgets.
- Add quick actions and responsive layouts.

## Phase 5 — Finance Overhaul

Status: Complete for the core ledger, budgets, recurring rules, persons/dues and savings goals

- Account and instrument model hardening
- Transaction edit/delete/search/sort/filter
- Budgets and alerts
- Recurring transactions
- Persons and settlements
- Savings goals
- Reports and CSV export

## Phase 6 — Student Modules

Status: Complete for the enhanced planner, attendance, mess and academic baseline

- Calendar/reminder improvements
- Attendance analytics
- Mess customization/reminders
- Configurable academic grades and charts

## Phase 7 — Privacy and Backup

- Categorized settings
- Optional biometric/PIN lock
- Corruption and schema validation
- Encrypted local backup
- Clear confirmation and restoration undo/protection

## Phase 8 — Android Integration

- Glance schedule/mess/finance widgets
- WorkManager deferrable work
- App shortcuts
- Release/R8 validation
- Full regression QA

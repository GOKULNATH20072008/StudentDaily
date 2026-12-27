# XPENC Source Analysis

**Reference:** https://github.com/PATILYASHH/XPENC
**Local read-only clone:** `C:/Users/gokul/AndroidStudioProjects/XPENC_reference`
**Analyzed version:** 1.6.7+37
**License:** MIT — Copyright 2026 Yash Patil

## Technology

XPENC is a Flutter/Dart application using:

- Drift/SQLite for persistence
- Riverpod for state
- GoRouter for navigation
- fl_chart for charts
- AES-256-GCM and PBKDF2-backed encrypted JSON backups
- local_auth for biometric/PIN protection
- Home widgets and platform channels
- flutter_local_notifications and timezone scheduling

StudentDaily should adapt the concepts, not copy implementation or branding.

## Confirmed Implemented Finance Model

XPENC uses integer paise throughout, including account balances and transactions.

Account types include:

- Cash
- Bank
- Credit card
- Pay Later
- Prepaid balance
- Savings goal
- Loan

A debit card or UPI instrument is linked to a bank account and does not hold an independent balance. Credit cards and loans are liability accounts. Savings goals and prepaid balances hold real balances.

The ledger distinguishes:

- Income
- Expense
- Transfer
- Person in/out
- Correction in/out

Person movements and corrections are outside income and expense reporting. Transfers leave net worth unchanged.

## Database Highlights

XPENC's Drift tables include accounts, categories, transactions, budgets, allocations, persons, person entries, group expenses, recurring rules, tags, shopping lists, reminders, backup records and settings.

Important implementation patterns:

- Current account balances are cache fields updated atomically with ledger writes.
- `recalculateBalances()` repairs drift.
- Transactions are positive amounts; type determines direction.
- Transaction IDs provide running balances.
- Categories support two-level nesting.
- Budgets support cycles, rollover, overflow and multiple alert levels.
- Recurring rules support estimate/real-amount review.
- Foreign-currency and transfer snapshots preserve historical values.

## Budgeting

XPENC implements category budgets, cycle windows, rollover, overflow, Ready to Assign and budget alerts. It separates:

- Budgeted amount
- Effective amount
- Actual spend
- Remaining amount

Transfer and person movements are excluded from budget spend.

## Accounts and Transactions

Implemented capabilities include:

- Opening balances
- Archiving
- Account sorting
- Currency and balance flooring
- Account statement/running balance
- Hybrid payment groups
- Transaction splitting
- Recurring templates/rules
- Search and filters
- Tags and payees
- Receipt images
- Balance corrections

## Reports and Analytics

XPENC includes:

- Dashboard net-worth and monthly summaries
- Spending pie/list and trend charts
- Account reports and bank-style statements
- PDF reports and statements
- CSV import/export
- Upcoming payment views

## Backup and Security

XPENC provides:

- Public, durable local backup storage
- Automatic backup scheduling and retention
- JSON import/export
- AES-256-GCM encrypted backups
- Recovery-phrase and password protection
- Passcode, TOTP and biometric unlock
- Screenshot protection
- Clear backup schema validation and corruption handling

These features demonstrate engineering depth but should not be ported unchanged into StudentDaily because XPENC has a larger feature surface and different database technology.

## Navigation and Dashboard

XPENC's shell uses:

- Dashboard
- Transactions
- Add action
- Accounts/other configurable slot
- More

The dashboard and bottom bar are customizable, and wide layouts switch to desktop/tablet arrangements. XPENC does not use a bottom bar for every feature; less-used modules move into More or configurable slots.

## Design System

XPENC separates palette, shape, surface style and motion. It has:

- Classic
- Noir
- Glass
- True-black options
- Light/dark/system brightness choices
- Bundled Sora, Manrope and Inter fonts
- Semantic money colors
- Brisk, smooth and fluid motion modes
- In-place dashboard editing and floating controls

Applicable StudentDaily translations are centralized Compose `ColorScheme`, `Typography`, shape tokens, semantic colors and reusable components.

## Permissions and Privacy

XPENC explicitly minimizes permissions:

- No SMS permission in normal builds
- Optional bank-SMS build flavor
- System share intent for SMS/screenshot capture
- Camera and contact access only after user action
- Optional voice microphone access
- Notification permission for reminders
- No network permission in the normal Android manifest

StudentDaily already avoids SMS and Internet permissions. Future finance capture features should use Android Photo Picker/share intents and explicit runtime permissions rather than broad storage or SMS access.

## License

MIT is permissive, but attribution is still required. StudentDaily may use conceptual patterns and non-copied native translations only. No XPENC source, branding or assets should be copied without preserving the copyright and license notice.

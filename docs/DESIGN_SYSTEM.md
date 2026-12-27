# StudentDaily Design System

## Design Direction

StudentDaily should use XPENC's quality principles—clarity, contrast, consistent spacing and meaningful motion—without becoming a clone.

The current implementation already has a centralized Compose design layer:

- `ui/theme/Theme.kt`
- `ui/theme/Color.kt`
- `ui/theme/Type.kt`
- `ui/theme/DesignTokens.kt`
- `ui/components/DesignSystemComponents.kt`

## Current Themes

- Classic
- Noir
- Dynamic/Material You
- Light, dark and system modes
- Optional AMOLED dark surfaces

Theme style and mode are live StateFlows in SettingsViewModel and applied by `StudentdailyTheme`.

## Existing Tokens

- Semantic finance colors: income, expense, transfer
- Semantic spacing: xs, sm, md, lg, xl, xxl
- Shape and border tokens
- Push/pop motion durations
- Reusable `StudentCard`, `SectionHeader`, `EmptyStateView` and `StudentMoneyText`

## Remaining Design Work

1. Complete semantic attendance, warning and academic tokens.
2. Replace remaining ad-hoc colors and radii.
3. Standardize modal bottom sheets and destructive confirmations.
4. Add loading/skeleton patterns only where data genuinely loads asynchronously.
5. Add an explicit system-reduced-motion path.
6. Verify 48dp touch targets and accessible contrast.
7. Add Compose visual testing for key screens and theme combinations.
8. Complete consistent migration of remaining ad-hoc icon/card/donut colors.

## Phase Three Implementation Status

- Added semantic `success`, `destructive`, `academic`, `neutral`, attendance and finance meanings.
- Added sheet and icon-tile shape tokens.
- Added reduced-motion duration helpers.
- Added shared `StudentLoadingState`, `StudentErrorState` and `ConfirmActionSheet` components.
- Applied semantic colors to academic and attendance trend visuals.

## XPENC Concepts Worth Translating

- Separate palette and shape/style concerns.
- Decouple light/dark/system mode from visual preset.
- Use tabular numerals for money.
- Keep money colors consistent across screens.
- Keep cards large enough to scan but avoid oversized template cards.
- Use fast, directional motion without bounce.
- Use floating navigation only where it does not obscure content.

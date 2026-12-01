# Design Identity — MeterLens

- **Archetype**: **Swiss Precision Gauge & Architectural Utility Ledger** (Swiss Utility 4dp/8dp drafting grid + Tactile Instrument precision rolling-counter drums and hairline gauge bezels).
- **Brand Mood**: Calm, exact German/Swiss industrial metering hardware paired with crisp engineering specification paper by day and control-room substation graphite by night. Every surface uses `1dp` technical hairlines, tabular numerals (`tnum`), and zero soft generic template fluff.

## 1. Color System & Utility-Coded Semantic Palette

Material You dynamic color is supported as an **optional toggle in Settings** (`dynamicColor = false` by default) so MeterLens always opens with its signature drafting-paper & substation-graphite visual identity.

### Light Mode — "Drafting Paper"
- **Background**: `#F7F8FA` (Architectural Drafting Paper)
- **Surface / Card**: `#FFFFFF` (Crisp Ledger Sheet)
- **Surface Containers**: `#F2F4F8` (Low), `#EDF0F5` (Default), `#E4E8F0` (High)
- **Outline / Hairlines**: `#CBD5E1` (1dp gauge border), `#E2E8F0` (drafting grid hairline)
- **On Surface / Ink**: `#0F172A` (Primary Technical Ink), `#475569` (Graphite Note)
- **Primary (Cobalt Electric)**: `#1D4ED8` / `onPrimary`: `#FFFFFF` / `primaryContainer`: `#DBEAFE`
- **Secondary (Aqua Water)**: `#0891B2` / `onSecondary`: `#FFFFFF` / `secondaryContainer`: `#CFFAFE`
- **Tertiary (Copper Gas)**: `#D97706` / `onTertiary`: `#FFFFFF` / `tertiaryContainer`: `#FEF3C7`
- **Error / Anomaly Alert**: `#DC2626` / `errorContainer`: `#FEE2E2`

### Dark Mode — "Substation Graphite"
- **Background**: `#10141A` (Substation Graphite)
- **Surface / Card**: `#161B23` (Control Console Panel)
- **Surface Containers**: `#141921` (Low), `#1C232E` (Default), `#242D3B` (High)
- **Outline / Hairlines**: `#334155` (Instrument Bezel), `#232C3A` (Subtle Grid Hairline)
- **On Surface / Phosphor Chalk**: `#F1F5F9` (Primary Chalk), `#94A3B8` (Slate Telemetry)
- **Primary (Cobalt Electric)**: `#60A5FA` / `onPrimary`: `#0B1D3D` / `primaryContainer`: `#1E3A8A`
- **Secondary (Aqua Water)**: `#22D3EE` / `onSecondary`: `#042F3C` / `secondaryContainer`: `#155E75`
- **Tertiary (Copper Gas)**: `#FBBF24` / `onTertiary`: `#381E00` / `tertiaryContainer`: `#78350F`
- **Error / Anomaly Alert**: `#F87171` / `errorContainer`: `#7F1D1D`

### Utility-Coded Category Accents
- **Electricity (`ELECTRICITY`)**: Cobalt Electric `#1D4ED8` (Light) / `#60A5FA` (Dark)
- **Gas (`GAS`)**: Copper Gas `#D97706` (Light) / `#FBBF24` (Dark)
- **Water (`WATER`)**: Aqua Water `#0891B2` (Light) / `#22D3EE` (Dark)
- **Heating (`HEAT`)**: Copper Oxide `#C2410C` (Light) / `#FB923C` (Dark)
- **Solar Net-Metering (`SOLAR`)**: Solar Emerald `#059669` (Light) / `#34D399` (Dark)

## 2. Typography Pairing (100% Locally Bundled)

All font files reside locally in `app/src/main/res/font/` with zero runtime network font downloads:
- **Display & UI Sans**: **Plus Jakarta Sans** (`Regular`, `Medium`, `SemiBold`, `Bold`) — crisp geometric legibility for meter headers, navigation labels, and tariff formulas.
- **Tabular Readouts & Counter Drums**: **JetBrains Mono** (`Regular`, `Medium`) with `fontFeatureSettings = "tnum"` applied across all counter drums, daily burn rates, currency forecasts, timestamps, and photo-proof SHA-256 checksums.

## 3. Shape Language & Layout Grammar
- Crisp architectural corners: `extraSmall = 4.dp`, `small = 8.dp`, `medium = 10.dp`, `large = 14.dp`, `extraLarge = 18.dp`.
- `1.dp` hairline borders (`BorderStroke`) replace heavy elevation shadows across ledger cards and drum frames.
- Adaptive navigation: Compact bottom bar (`Meters`, `Analytics`, `Settings`) on phones (`<600.dp`) paired with a primary Scan/Log FAB; `NavigationRail` on medium/expanded screens (`>=600.dp`).
- Full edge-to-edge `enableEdgeToEdge()` with proper `WindowInsets` (`safeDrawing` / `navigationBarsPadding()` / `imePadding()`).

## 4. Signature Micro-Interactions & Haptics
1. **Rolling Counter Drum (`RollingCounterDrum`)**: Each digit of a meter register sits inside an individual chamfered odometer bezel (decimal drums framed in utility accent/crimson like mechanical dial wheels). Value updates animate vertically with spring physics (`AnimatedContent`) and trigger `HapticFeedbackType.TextHandleMove` when stepping digits during manual entry or OCR correction.
2. **Drafting-Grid Consumption Canvas (`UtilityConsumptionChartCanvas`)**: Custom Compose `Canvas` charting normalized `unit/day` burn rates and calendar-month totals over faint drafting gridlines, overlaying the rolling median baseline dashed rule, anomaly spike beacons, and tap-to-inspect vertical cursor.
3. **Interactive OCR Confidence Strip (`OcrDigitCorrectionStrip`)**: Post-scan digit cells glow Solar Emerald (`>= 0.85`), Copper Amber (`0.60..0.84`), or Alert Crimson (`< 0.60`), allowing 1-tap alternative digit cycling or rotary step adjustment with `LongPress` / `TextHandleMove` haptics.

## 5. Native Android Superpowers
1. **Jetpack Glance Home Screen Widget (`MeterLensGlanceWidget`)**: Displays **Monthly Est. Bill** and **Daily Burn Rate** across pinned utility meters with direct 1-tap **`Scan OCR`** and **`+ Log`** deep links.
2. **WorkManager Scheduled Notification Actions (`MonthlyReminderWorker`)**: Recurring **1st-of-Month Meter Reading** reminder (customizable day/hour) featuring inline **`Scan OCR`** and **`Quick Log`** action buttons.
3. **Static App Shortcuts (`shortcuts.xml`)**: Direct launcher shortcuts for **Scan Meter OCR**, **Log Reading**, and **Bill Forecast**.

# MeterLens — Complete Button, Control & Feature Audit Matrix

- **App**: MeterLens (`foss`: `io.appfactory.meterlens` / `play`: `com.meterlens`)
- **Stack**: Native Kotlin + Jetpack Compose + Material 3 (`compileSdk = 35`, `minSdk = 26`)
- **Audit Scope**: Every navigation route, screen, top-bar action, FAB, button, toggle, filter chip, dialog, bottom-nav item, and native Android superpower.

---

## 1. Global Navigation & App Shell (`AppRoot.kt`, `AppNavigation.kt`)

| Screen / Component | Control / Button | Expected Real Function | Source Location | Status |
| :--- | :--- | :--- | :--- | :--- |
| Top Navigation / Bottom Bar | `Meters` tab | Switch active route to `METERS` ledger | `AppRoot.kt#L366-L393` | Verified |
| Top Navigation / Bottom Bar | `Analytics` tab | Switch active route to `ANALYTICS` (Leak Radar & Tariff Studio) | `AppRoot.kt#L366-L393` | Verified |
| Top Navigation / Bottom Bar | `Settings` tab | Switch active route to `SETTINGS` | `AppRoot.kt#L366-L393` | Verified |
| Home FAB | `HomeFab` (`+` in Free / Camera in Pro) | In `FREE`: opens `LOG_READING` for first meter; in `PRO`: opens `OCR_SCAN` for first meter | `AppRoot.kt#L314-L325` | Verified |
| System Back (`BackHandler`) | Hardware / Gesture Back | Returns to `METER_DETAIL` when returning from Log/OCR opened from Detail; else returns to `METERS` | `AppRoot.kt#L167-L169`, `#L254-L262` | Verified |
| Top-Bar Back Consistency | `onBack` in `RenderLogReading` & `RenderOcrScan` | Should match `resolveBackTarget` instead of bypassing `METER_DETAIL` | `AppRoot.kt#L526-L575` | **Fixed** (now calls `callbacks.onNavigateBack`) |

---

## 2. Meters Ledger Screen (`MetersScreen.kt`)

| Screen / Component | Control / Button | Expected Real Function | Source Location | Status |
| :--- | :--- | :--- | :--- | :--- |
| Hero Header Card | `+ Meter` (`OutlinedButton`) | Opens `MeterEditorDialog` in create mode | `MetersScreen.kt#L182-L186` | Verified |
| Hero Header Card | Alert Badge (`N Alert(s)`, visible in Pro when `alertCount > 0`) | Navigates directly to `ANALYTICS` Anomaly Radar | `MetersScreen.kt#L205-L237` | Verified |
| Utility Filter Bar | `All` `FilterChip` | Clears utility filter and shows all active meters | `MetersScreen.kt#L250-L254` | Verified |
| Utility Filter Bar | `Electric` / `Water` / `Gas` / `Heating` / `Solar Net` `FilterChip`s | Filters meter cards by `UtilityType`; tapping selected chip toggles back to `All` | `MetersScreen.kt#L255-L267` | Verified |
| Empty Filter Card | `Show All Meters` (`OutlinedButton`) | Clears active utility filter (`onSelectFilter(null)`) | `MetersScreen.kt#L120-L122` | Verified |
| Empty State Card | `Add Meter` (`Button`) | Opens `MeterEditorDialog` in create mode | `MetersScreen.kt#L298-L305` | Verified (+ compact `contentPadding` for long locales) |
| Empty State Card | `Sample Home` (`OutlinedButton`) | Loads 4 sample utility meters, 4 tariffs, and 21 readings into Room DB | `MetersScreen.kt#L306-L313` | Verified (+ compact `contentPadding` for long locales) |
| Meter Ledger Card | Card surface (`clickable`) | Navigates to `METER_DETAIL` for that meter | `MetersScreen.kt#L340-L343` | Verified |
| Meter Ledger Card | `Log Reading` (`OutlinedButton`) | Navigates to `LOG_READING` pre-selected to that meter | `MetersScreen.kt#L368-L375` | Verified (+ compact `contentPadding`) |
| Meter Ledger Card | `OCR (Pro)` / `Scan OCR` (`Button`) | In `FREE`: opens `ProFeatureGateDialog`; in `PRO`: opens `OCR_SCAN` pre-selected to that meter | `MetersScreen.kt#L376-L387` | Verified (+ compact `contentPadding`) |

---

## 3. Meter Detail Screen (`MeterDetailScreen.kt`)

| Screen / Component | Control / Button | Expected Real Function | Source Location | Status |
| :--- | :--- | :--- | :--- | :--- |
| Not-Found Fallback | `Back to Ledger` (`TextButton`) | Navigates back to `METERS` | `MeterDetailScreen.kt#L97` | Verified |
| Top Bar | `Back` (`IconButton`) | Navigates back to `METERS` | `MeterDetailScreen.kt#L244-L246` | Verified |
| Top Bar | `Edit Meter` (`IconButton`) | Opens `MeterEditorDialog` populated with current meter | `MeterDetailScreen.kt#L251-L253` | Verified |
| Top Bar | `Delete Meter` (`IconButton`) | Opens delete confirmation `AlertDialog` | `MeterDetailScreen.kt#L254-L256` | Verified |
| Delete Meter Dialog | `Delete` (`Button`) | Cascade-deletes meter + readings + local photo proofs and returns to `METERS` | `MeterDetailScreen.kt#L134-L140` | Verified |
| Delete Meter Dialog | `Cancel` (`TextButton`) | Dismisses confirmation dialog without deleting | `MeterDetailScreen.kt#L143` | Verified |
| Hero Drum Card | `Log Reading` (`OutlinedButton`) | Opens `LOG_READING` for this meter | `MeterDetailScreen.kt#L309-L313` | Verified (+ compact `contentPadding`) |
| Hero Drum Card | `Scan OCR` (`Button`) | Opens `OCR_SCAN` (or Pro Gate in Free) for this meter | `MeterDetailScreen.kt#L314-L318` | Verified (+ compact `contentPadding`) |
| Consumption Chart Card | `Daily` `FilterChip` | Plots recent interval daily burn rates (`UtilityConsumptionChartCanvas`) | `MeterDetailScreen.kt#L351-L355` | Verified |
| Consumption Chart Card | `Monthly` `FilterChip` | Plots monthly proration consumption buckets | `MeterDetailScreen.kt#L356-L360` | Verified |
| Consumption Chart Card | Chart Canvas (`detectTapGestures`) | Selects tapped bar & updates header readout (localized secondary labels) | `UtilityChartsCanvas.kt#L156-L162` | **Fixed** (now uses localized `detail_chart_secondary_*_format` resources) |
| Forecast & Dispute Card | `PDF (Pro)` / `PDF Report` (`OutlinedButton`) | In `FREE`: opens `ProFeatureGateDialog`; in `PRO`: generates multi-page PDF via `DisputePdfExporter` and launches share chooser | `MeterDetailScreen.kt#L440-L448`, `AppRoot.kt#L498-L507` | Verified (+ localized Standing Charge line) |
| Reading Ledger Row | `Proof` chip (`ProofEvidenceChip`) | Opens `PhotoProofViewerDialog` showing timestamped photo & SHA-256 hash | `MeterDetailScreen.kt#L553-L556`, `#L600-L632` | Verified |
| Photo Proof Viewer Dialog | `Close` (`IconButton`) | Dismisses photo proof modal | `SwissUiComponents.kt#L319-L321` | Verified |
| Reading Ledger Row | `Delete reading` (`IconButton`) | Deletes reading from Room DB + deletes local photo proof if present | `MeterDetailScreen.kt#L557-L562` | Verified |

---

## 4. Log Reading Screen (`LogReadingScreen.kt`)

| Screen / Component | Control / Button | Expected Real Function | Source Location | Status |
| :--- | :--- | :--- | :--- | :--- |
| No-Meters Fallback | `Add Utility Meter` (`Button`) | Navigates to `METERS` and opens `MeterEditorDialog` | `LogReadingScreen.kt#L327` | Verified |
| No-Meters Fallback | `Back to Ledger` (`OutlinedButton`) | Navigates back | `LogReadingScreen.kt#L329` | Verified |
| Header Bar | `Back` (`IconButton`) | Returns via `resolveBackTarget` | `LogReadingScreen.kt#L336-L338` | **Fixed** |
| Header Bar | `OCR` (`OutlinedButton`) | Switches to `OCR_SCAN` (or Pro Gate in Free) | `LogReadingScreen.kt#L344-L348` | Verified |
| Meter Selector Strip | Per-meter `FilterChip`s | Switches target meter & updates register preview + previous value | `LogReadingScreen.kt#L303-L316` | Verified |
| Reading Inputs | Primary & optional Secondary `OutlinedTextField`s | Parses decimal input (`,` or `.`), highlights invalid/negative numbers on submit | `LogReadingScreen.kt#L394-L433` | Verified |
| Rollover Switch | `Meter Replaced / Rollover Reset` (`toggleable` + `Switch`) | Flags reading as meter reset rollover for consumption delta calculation | `LogReadingScreen.kt#L456-L481` | Verified |
| Photo Proof | `Attach Timestamped Photo Proof` / `Replace` (`OutlinedButton`) | Launches Android `PickVisualMedia` picker to attach local photo proof | `LogReadingScreen.kt#L435-L439` | Verified |
| Notes Input | `Notes (optional)` `OutlinedTextField` | Captures up to 500 chars of notes | `LogReadingScreen.kt#L440-L446` | Verified |
| Submit | `Save Reading` (`Button`) | Validates reading, persists to Room DB (+ SHA-256 photo proof), navigates to `METER_DETAIL` | `LogReadingScreen.kt#L447-L451` | Verified |

---

## 5. On-Device OCR Scan Screen (`OcrScanScreen.kt`, `OcrScannerViewModel.kt`)

| Screen / Component | Control / Button | Expected Real Function | Source Location | Status |
| :--- | :--- | :--- | :--- | :--- |
| Pro Gate View | `Back` (`IconButton`) | Returns via `resolveBackTarget` | `OcrScanScreen.kt#L596-L598` | **Fixed** |
| Pro Gate View | `Enable Pro Preview Now` (`Button`, debug) | Unlocks `AppTier.PRO` preview immediately and reveals scanner | `OcrScanScreen.kt#L626-L630` | Verified |
| Pro Gate View | `Log Reading Manually (Free)` (`OutlinedButton`) | Routes to `LOG_READING` for selected meter | `OcrScanScreen.kt#L631-L633` | Verified |
| Header Bar | `Back` (`IconButton`) | Returns via `resolveBackTarget` | `OcrScanScreen.kt#L280-L282` | **Fixed** |
| Meter Selector Strip | Per-meter `FilterChip`s | Selects target meter and initializes `displayStyle` chip | `OcrScanScreen.kt#L305-L311` | Verified |
| Display Style Strip | `7-Segment LCD` / `Rolling Drum` `FilterChip`s | Switches active OCR classifier mode (`displayStyle`) | `OcrScanScreen.kt#L319-L325` | **Fixed** (`analyzeImageUri` & `runSampleDialDemo` no longer overwrite user chip choice) |
| Camera Prompt | `Grant Camera` (`Button`) | Requests `Manifest.permission.CAMERA` runtime permission | `OcrScanScreen.kt#L507-L509` | Verified |
| Viewport Controls | `Torch` (`OutlinedButton`) | Toggles camera flash torch state | `OcrScanScreen.kt#L538-L553` | Verified (+ compact `contentPadding`) |
| Viewport Controls | `Freeze` / `Live` (`OutlinedButton`) | Freezes / resumes live frame analysis | `OcrScanScreen.kt#L554-L573` | Verified (+ compact `contentPadding`) |
| Viewport Controls | `Photo` (`OutlinedButton`) | Launches `PickVisualMedia` and runs OCR on chosen meter photo | `OcrScanScreen.kt#L574-L583` | Verified (+ compact `contentPadding`) |
| Sample Dial Tests | `Test 7-Seg LCD` (`OutlinedButton`) | Renders synthetic 7-segment LCD (`016514`) & runs real OCR classifier | `OcrScanScreen.kt#L589-L595` | **Fixed** (explicitly forces `SEVEN_SEGMENT_LCD`) |
| Sample Dial Tests | `Test Drum + Glare` (`OutlinedButton`) | Renders synthetic rolling-drum dial (`004648`) with glare band & runs glare-compensated OCR | `OcrScanScreen.kt#L596-L602` | **Fixed** (was silently running LCD on LCD meters; now forces `MECHANICAL_DRUM`) |
| No-Meter Warning | `Add Meter` (`OutlinedButton`) | Navigates to `METERS` and opens `MeterEditorDialog` | `OcrScanScreen.kt#L442` | Verified |
| Digit Correction Strip | `ConfidenceDigitCell` (`clickable`) | First tap selects digit slot; second tap cycles candidate alternatives / 0–9 | `RollingCounterDrum.kt#L199-L206` | Verified |
| Digit Correction Strip | `-` (`KeyboardArrowDown`) / `+` (`KeyboardArrowUp`) `IconButton`s | Decrements / increments selected digit and recalculates reading | `RollingCounterDrum.kt#L297-L324` | Verified |
| Verification Card | `Rescan` (`OutlinedButton`) | Clears `ocrResult` and unfreezes scanner | `OcrScanScreen.kt#L375-L377` | Verified |
| Verification Card | `Save + Proof` (`Button`) | Saves OCR reading + bitmap proof (SHA-256) to Room DB, resets scanner, navigates to `METER_DETAIL` | `OcrScanScreen.kt#L378-L391` | Verified |

---

## 6. Analytics & Tariff Studio Screen (`AnalyticsScreen.kt`)

| Screen / Component | Control / Button | Expected Real Function | Source Location | Status |
| :--- | :--- | :--- | :--- | :--- |
| Anomaly Radar (Free) | `Enable Pro Preview to Scan` (`Button`, debug) | Unlocks `AppTier.PRO` preview & computes anomaly diagnostics | `AnalyticsScreen.kt#L172-L178` | Verified |
| Anomaly Radar (Pro) | Meter anomaly row (`clickable` `Surface`) | Navigates to `METER_DETAIL` for that meter | `AnalyticsScreen.kt#L194-L199`, `#L210-L214` | Verified |
| Cost Distribution Card | `UtilityConsumptionChartCanvas` (`detectTapGestures`) | Tapping bar selects meter cost breakdown in chart header | `AnalyticsScreen.kt#L120-L132` | Verified |
| Tariff Studio Header | `New Tariff` (`OutlinedButton`) | Opens `TariffEditorDialog` in create mode | `AnalyticsScreen.kt#L146-L150` | Verified |
| Empty Tariffs Card | `Create Tariff` (`OutlinedButton`) | Opens `TariffEditorDialog` in create mode | `AnalyticsScreen.kt#L98-L102` | Verified |
| Tariff Plan Card | `Edit tariff` (`IconButton`) | Opens `TariffEditorDialog` populated with tariff | `AnalyticsScreen.kt#L278-L280` | Verified |
| Tariff Plan Card | `Delete tariff` (`IconButton`) | Deletes tariff from Room DB and shows snackbar | `AnalyticsScreen.kt#L281-L283` | Verified |

---

## 7. Settings Screen (`SettingsScreen.kt`)

| Screen / Component | Control / Button | Expected Real Function | Source Location | Status |
| :--- | :--- | :--- | :--- | :--- |
| Tier Switcher (debug) | `Free Core` / `Pro Preview` `FilterChip`s | Switches `EntitlementRepository` preview tier between `FREE` and `PRO` | `SettingsScreen.kt#L345-L355` | Verified |
| Distribution & Tenant (`play`) | `Sign in with Google (Optional)` (`OutlinedButton`) | Signs in via Credential Manager or Local Preview fallback | `SettingsScreen.kt#L419-L421` | Verified |
| Distribution & Tenant (`play`) | `Sync Tenant Data` (`Button`) | Syncs meters/readings/tariffs to tenant Firestore path | `SettingsScreen.kt#L432-L440` | Verified |
| Distribution & Tenant (`play`) | `Sign Out` (`TextButton`) | Signs out account | `SettingsScreen.kt#L441-L443` | Verified |
| Distribution & Tenant (`play`) | `Delete Account` (`TextButton`) | Opens `DeleteAccountConfirmationDialog` (`Delete Account`, `Delete Account Portal`, `Cancel`) | `SettingsScreen.kt#L444-L450`, `#L825-L858` | Verified |
| Reading Reminder | `1st-of-Month Reading Reminder` `Switch` row | Persists reminder toggle & schedules/cancels WorkManager job | `SettingsScreen.kt#L475-L497` | Verified |
| Reading Reminder | Cycle Day `-` / `+` (`TextButton`s) | Adjusts `reminderDayOfMonth` (`1..28`) and persists | `SettingsScreen.kt#L529-L547` | Verified |
| Reading Reminder | `Test Alert` (`OutlinedButton`) | Requests `POST_NOTIFICATIONS` (API 33+) if needed, then triggers immediate reminder notification | `SettingsScreen.kt#L548-L552` | Verified |
| Data Portability | `Import ECAS CSV` (`OutlinedButton`) | Opens SAF `OpenDocument`, parses ECAS CSV into Room DB | `SettingsScreen.kt#L574-L580` | Verified (+ compact `contentPadding`) |
| Data Portability | `Export CSV` (`OutlinedButton`) | Opens SAF `CreateDocument`, writes ECAS CSV | `SettingsScreen.kt#L581-L587` | Verified (+ compact `contentPadding`) |
| Data Portability | `Backup JSON` (`OutlinedButton`) | Opens SAF `CreateDocument`, writes JSON snapshot | `SettingsScreen.kt#L592-L598` | Verified (+ compact `contentPadding`) |
| Data Portability | `Restore JSON` (`OutlinedButton`) | Opens SAF `OpenDocument`, validates & restores JSON snapshot | `SettingsScreen.kt#L599-L605` | Verified (+ compact `contentPadding`) |
| Data Portability | `Load / Refresh 4 Sample Home Meters` (`TextButton`) | Loads/refreshes Sample Home dataset without wiping existing readings | `SettingsScreen.kt#L607-L609` | Verified |
| Language | `Change` (`OutlinedButton`) | Opens `LanguagePickerDialog` with `System Default` + all 13 locales + `Cancel` | `SettingsScreen.kt#L643-L695` | Verified |
| Appearance & Currency | `System` / `Light` / `Dark` `FilterChip`s | Updates `ThemeMode` in DataStore & applies theme immediately | `SettingsScreen.kt#L715-L722` | Verified |
| Appearance & Currency | `Material You Dynamic Color` `Switch` row | Toggles dynamic color in DataStore | `SettingsScreen.kt#L723-L738` | Verified |
| Appearance & Currency | Currency chips (`USD`, `EUR`, `GBP`, `CAD`, `AUD`, `CHF`, `INR`) | Updates currency code in DataStore & formats all monetary readouts | `SettingsScreen.kt#L743-L750` | Verified |
| Privacy & Account Data | `Privacy Policy` (`OutlinedButton`) | Opens `PrivacyPolicyDialog` (`Open Full Privacy Policy`, optional `Delete Account Portal`, `Close`) | `SettingsScreen.kt#L785-L833` | Verified |
| Privacy & Account Data (`play`) | `Delete Account Portal` (`TextButton`) | Opens external account deletion portal URL | `SettingsScreen.kt#L788-L792` | Verified |

---

## 8. Editor & Gate Dialogs (`MeterAndTariffDialogs.kt`, `SwissUiComponents.kt`)

| Dialog | Control / Button | Expected Real Function | Source Location | Status |
| :--- | :--- | :--- | :--- | :--- |
| `MeterEditorDialog` | Label, Notes fields; Utility Type, Unit, Display Style, Register Mode, Tariff chips; Digits `-`/`+`; Decimals `-`/`+`; Pin Widget `Switch`; `Cancel` / `Save Meter` | Validates non-empty meter label, saves/updates meter in Room DB | `MeterAndTariffDialogs.kt#L108-L381` | Verified |
| `TariffEditorDialog` | Name, Rate fields; Utility Type, Tariff Model (`Multi-Tier & TOU (Pro)` gated in Free) chips; Cycle Day `-`/`+`; `Cancel` / `Save Tariff` | Saves/updates tariff in Room DB; uses localized fallback name if blank | `MeterAndTariffDialogs.kt#L444-L683` | **Fixed** (localized fallback tariff name) |
| `ProFeatureGateDialog` | `Enable Pro Preview` (`Button`, debug) / `Stay on Free` (`TextButton`) | Enables Pro Preview tier or dismisses dialog | `SwissUiComponents.kt#L187-L229` | Verified |

---

## 9. Native Android Superpowers

| Feature | Entry Point | Expected Real Function | Source Location | Status |
| :--- | :--- | :--- | :--- | :--- |
| Glance Home Screen Widget | `MeterLensWidgetReceiver` / `MeterLensGlanceWidget` | Renders pinned meters' daily burn & monthly bill + `Scan OCR` & `+ Log Reading` deep links | `MeterLensGlanceWidget.kt` | Verified |
| App Shortcuts | `shortcuts.xml` + `MainActivity` | `Scan Meter` (`ACTION_SCAN_OCR`), `Log Reading` (`ACTION_LOG_READING`), `Bill Forecast` (`ACTION_BILL_FORECAST`) | `MainActivity.kt#L67-L83`, `shortcuts.xml` | Verified |
| Share Target | `ACTION_SEND` (`image/*`) | Routes shared meter photo to `OCR_SCAN` (Pro) or `LOG_READING` (Free) | `MainActivity.kt#L73-L79`, `AppRoot.kt#L148-L157` | Verified |
| Monthly Reminder Notification | `MonthlyReminderWorker` | Posts notification with `Scan OCR` and `Quick Log` action intents | `MonthlyReminderWorker.kt` | Verified |

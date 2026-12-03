# MeterLens

![MeterLens Feature Graphic](fastlane/metadata/android/en-US/images/featureGraphic.png)

<!-- SCREENSHOTS:START -->
## Screenshots

| Screen 1 | Screen 2 | Screen 3 | Screen 4 |
| :---: | :---: | :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="210" alt="meter-lens screenshot 1" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="210" alt="meter-lens screenshot 2" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="210" alt="meter-lens screenshot 3" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="210" alt="meter-lens screenshot 4" /> |
<!-- SCREENSHOTS:END -->

**Offline-first electricity, gas, water, heating & solar utility meter tracker with camera OCR, SHA-256 photo proofs, leak anomaly detection, and bill forecasting — zero ads, zero accounts, and zero internet permission in FOSS builds.**

> **Languages:** English | [Español](docs/i18n/README.es.md) | [Português (Brasil)](docs/i18n/README.pt-BR.md) | [Français](docs/i18n/README.fr.md) | [Deutsch](docs/i18n/README.de.md) | [Italiano](docs/i18n/README.it.md) | [日本語](docs/i18n/README.ja.md) | [한국어](docs/i18n/README.ko.md) | [简体中文](docs/i18n/README.zh-CN.md) | [हिन्दी](docs/i18n/README.hi.md) | [Bahasa Indonesia](docs/i18n/README.id.md) | [Türkçe](docs/i18n/README.tr.md) | [العربية](docs/i18n/README.ar.md)

[![Website](https://img.shields.io/badge/Website-MeterLens-0F172A?logo=googlechrome&logoColor=white)](https://maansinghsidhu.github.io/northfield-software-ltd/apps/meter-lens.html)
[![Google Play](https://img.shields.io/badge/Google%20Play-MeterLens-1D4ED8?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.meterlens)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS%20Build-0891B2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.meterlens/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS%20APK-D97706?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.meterlens)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-Signed%20FOSS%20APK-181715?logo=github&logoColor=white)](https://github.com/maansinghsidhu/meter-lens/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-059669.svg)](LICENSE)

**Product Page:** [maansinghsidhu.github.io/northfield-software-ltd/apps/meter-lens.html](https://maansinghsidhu.github.io/northfield-software-ltd/apps/meter-lens.html) · **Signed FOSS APKs:** [GitHub Releases](https://github.com/maansinghsidhu/meter-lens/releases)

Package ID: `io.appfactory.meterlens` · Version: `1.0.0` (`10000`) · Min SDK: `26` (Android 8.0) · Target SDK: `35` (Android 15) · Stack: Kotlin, Jetpack Compose, Material 3, Room, DataStore, Glance, WorkManager, CameraX

---

## Swiss Precision Gauge Design & Native Android Superpowers

MeterLens is designed as a **Swiss Precision Gauge & Architectural Utility Ledger** ([`docs/DESIGN_IDENTITY.md`](docs/DESIGN_IDENTITY.md))—crisp drafting-paper light mode (`#F7F8FA`) and substation-graphite dark mode (`#10141A`) framed by `1dp` technical hairlines, tabular counter drums (`tnum`), and utility-coded accents (**Cobalt Electric** `#1D4ED8`, **Copper Gas** `#D97706`, **Aqua Water** `#0891B2`, **Copper Oxide Heat** `#C2410C`, and **Solar Emerald** `#059669`).

| Capability | MeterLens Implementation |
| :--- | :--- |
| **Glance Home Screen Widget** | `MeterLensGlanceWidget` / `MeterLensWidgetReceiver` surfaces live **Monthly Est. Bill** and **Daily Burn Rate** across pinned utility meters with 1-tap **Scan OCR** and **+ Log** deep links |
| **1st-of-Month WorkManager Reminders** | `MonthlyReminderWorker` schedules recurring monthly reading reminders (customizable day & hour) with inline **Scan OCR** and **Quick Log** notification action buttons |
| **Static App Shortcuts** | `shortcuts.xml` provides launcher shortcuts for **Scan Meter OCR**, **Log Reading**, and **Bill Forecast** |
| **Direct Photo Share Target** | `MainActivity` handles `ACTION_SEND` (`image/*`) so you can forward a meter photo straight from Camera or Gallery into reading capture & OCR |
| **Tactile Instrument Canvas** | `RollingCounterDrum` animates chamfered register wheels with tick haptics; `UtilityConsumptionChartCanvas` plots normalized `unit/day` burn rates over a rolling baseline; `OcrDigitCorrectionStrip` highlights per-digit confidence for 1-tap correction |
| **Instant Sample Home Lab** | `SampleHomeGenerator` seeds realistic multi-meter history (Electric, Gas, Water, Solar) so you can inspect charts, bill forecasts, and OCR workflows offline in seconds |

---

## Free Offline Core vs. Pro Studio Tools

MeterLens uses a zero-billing two-tier architecture (`AppTier.FREE` / `AppTier.PRO` via `EntitlementRepository` and `LocalPreviewEntitlementRepository`, with `BuildConfig.BILLING_ENABLED = false`). Both tiers run 100% offline and can be toggled anytime in **Settings** via the runtime **Free ↔ Pro Preview** switcher.

| Feature | Free Offline Core | Pro Studio Tools |
| :--- | :---: | :---: |
| Unlimited utility meters (**Electricity**, **Gas**, **Water**, **Heating**, **Solar Net-Metering**) with zero ads or accounts | Yes | Yes |
| Timestamped local **Photo-Proof** attachment per reading with **SHA-256** integrity checksum (`PhotoProofStore`) | Yes | Yes |
| Normalized daily/monthly Canvas consumption charts (`ConsumptionAnalyticsEngine`), **Flat & Dual-Tariff (Day/Night)** bill forecaster (`TariffCalculator`) | Yes | Yes |
| **ECAS CSV** import and full **JSON / CSV** local backup & restore (`EcasCsvCodec`, `JsonBackupCodec`) | Yes | Yes |
| **On-Device Camera Meter OCR** for 7-segment LCDs & mechanical rolling-drum registers with torch control, glare compensation, and per-digit confidence highlight (`SevenSegmentAndDrumClassifier`) | — | Yes |
| **Hidden Water Leak & Standby Power Anomaly Detector** using local rolling-baseline & seasonal spike analysis (`AnomalyDetectorEngine`) | — | Yes |
| **Multi-Tier Time-of-Use (TOU)** & tiered block tariff engine | — | Yes |
| **Timestamped Photo-Proof PDF Dispute Report** exporter (`DisputePdfExporter`) | — | Yes |

---

## Dual-Flavor Isolation & Privacy Guarantee (`foss` vs `play`)

MeterLens enforces strict separation along the `distribution` product flavor dimension in [`app/build.gradle.kts`](app/build.gradle.kts):

| Guarantee | `foss` Flavor (`app/src/foss/`) | `play` Flavor (`app/src/play/`) |
| :--- | :--- | :--- |
| **Network Permissions** | **Zero `INTERNET` or `ACCESS_NETWORK_STATE` permissions** — explicitly stripped in `app/src/foss/AndroidManifest.xml` via `tools:node="remove"` | Internet access used only for optional user-initiated Google sign-in and tenant-isolated cloud sync |
| **On-Device OCR Stack** | **100% Open Source**: pure-Kotlin glare-compensated 7-segment & rolling-drum classifier (`SevenSegmentAndDrumClassifier`) | Pure-Kotlin 7-segment & drum classifier augmented with optional on-device **ML Kit** Text Recognition (`PlatformMeterOcrEngine`) |
| **Proprietary SDKs & Ads** | **Zero GMS, zero Firebase, zero ads, zero trackers** | **Zero ads**; Credential Manager Google OAuth + Firebase Auth & Firestore isolated strictly under `app/src/play/` |
| **Account & Cloud Sync** | No sign-up wall; local Room + DataStore + JSON/CSV backup only | Optional sign-in only; tenant-isolated Firestore path `/tenants/meter-lens/users/{uid}/...` syncing meters, readings, tariffs, and summary counts only (never raw photo proofs, PII, or entitlement fields), with automatic **Local Preview** fallback when unprovisioned |
| **Reproducible F-Droid Hygiene** | `dependenciesInfo { includeInApk = false; includeInBundle = false }`; `com.google.gms.google-services` plugin skipped on FOSS tasks | Google Services plugin applied only when `app/src/play/google-services.json` exists and Play/check tasks run |

---

## Build & Verification

Requires **JDK 17** and **Android SDK Platform 35** (`compileSdk = 35`, `minSdk = 26`).

From `apps/meter-lens/`:

```bash
# Build the 100% open-source FOSS debug APK (zero GMS/Firebase/INTERNET)
./gradlew assembleFossDebug

# Run JVM unit & Robolectric Compose UI tests for the FOSS flavor
./gradlew testFossDebugUnitTest

# Run full formatting, static analysis, lint, tests, and FOSS debug build
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug

# Build the reproducible FOSS release APK
./gradlew assembleFossRelease
```

From the App Factory repository root:

```powershell
.\scripts\verify-app.ps1 -AppSlug meter-lens
```

---

## License & Credits

- **License**: Apache License, Version 2.0 — see [`LICENSE`](LICENSE).
- **Bundled Typography (SIL OFL 1.1)**: Stored locally in `app/src/main/res/font/` with zero runtime network font downloads:
  - **Plus Jakarta Sans** (`Regular`, `Medium`, `SemiBold`, `Bold`) — meter headers, navigation labels, and tariff formulas
  - **JetBrains Mono** (`Regular`, `Medium`) — tabular (`tnum`) rolling-drum readouts, daily burn rates, currency forecasts, and photo-proof SHA-256 checksums

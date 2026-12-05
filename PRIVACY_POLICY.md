# MeterLens — Privacy Policy

**Last Updated:** 2026-12-03 · **Package IDs:** `com.meterlens` (Google Play) · `io.appfactory.meterlens` (FOSS)

> **Languages:** English | [Español](docs/i18n/PRIVACY_POLICY.es.md) | [Português (Brasil)](docs/i18n/PRIVACY_POLICY.pt-BR.md) | [Français](docs/i18n/PRIVACY_POLICY.fr.md) | [Deutsch](docs/i18n/PRIVACY_POLICY.de.md) | [Italiano](docs/i18n/PRIVACY_POLICY.it.md) | [日本語](docs/i18n/PRIVACY_POLICY.ja.md) | [한국어](docs/i18n/PRIVACY_POLICY.ko.md) | [简体中文](docs/i18n/PRIVACY_POLICY.zh-CN.md) | [हिन्दी](docs/i18n/PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](docs/i18n/PRIVACY_POLICY.id.md) | [Türkçe](docs/i18n/PRIVACY_POLICY.tr.md) | [العربية](docs/i18n/PRIVACY_POLICY.ar.md)

## 1. On-Device Meter OCR & Analytics First
Camera meter OCR (7-segment LCD & rolling-drum classification), consumption normalization, tariff forecasting, leak anomaly detection, SHA-256 photo-proof hashing, and PDF dispute packet generation run **100% on your device**. Meter photos and camera frames never leave your phone.

## 2. Zero Ads & Zero Trackers
MeterLens contains **no advertising SDKs**, **no behavioral analytics**, and **no third-party tracking libraries**.

## 3. Open-Source Offline Mode (`foss` Flavor)
The open-source `foss` build (distributed on F-Droid, IzzyOnDroid, and GitHub Releases) removes **`INTERNET` and `ACCESS_NETWORK_STATE` permissions completely**. All utility meters, readings, tariffs, photo proofs, and CSV/JSON exports stay exclusively in local device storage.

## 4. Optional Cloud Sync (`play` Flavor)
Account sign-in is strictly optional. If you choose to sign in with Google in the Google Play build, only your meters, readings, tariffs, and summary telemetry counts are synced to your isolated MeterLens cloud workspace (`/tenants/meter-lens/users/{uid}/...`). Raw photo proofs, personal contact details, and billing entitlement fields are never uploaded. You can sign out with one tap anytime from **Settings**.

## 5. Local Storage Control & Data Portability
You have full control over your data at all times:
- Import and export utility readings via **ECAS CSV** or full **JSON backup** snapshots directly from **Settings**.
- Export timestamped **Photo-Proof PDF Dispute Reports** locally for your own records.
- Delete individual readings, meters, or tariffs anytime directly inside the app.

## 6. Informational Utility Aid Disclaimer
MeterLens provides consumption analytics, bill estimates, and leak/standby anomaly alerts for informational and personal record-keeping purposes only — **not** certified utility revenue metering or professional plumbing/electrical inspection. Always verify physical meter dials and official utility provider invoices.

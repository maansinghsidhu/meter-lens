# ZählerLens

**100 % Offline-Tracker für Strom-, Gas-, Wasser-, Wärme- und Solarzähler mit Kamera-OCR, SHA-256-Fotobelegen, Leckage-Erkennung und Kostenprognose — ohne Werbung, ohne Konto und ohne Internetberechtigung in FOSS-Builds.**

> **Sprachen:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | **Deutsch** | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-MeterLens-1D4ED8?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.meterlens)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS%20Build-0891B2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.meterlens/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS%20APK-D97706?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.meterlens)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-Signed%20FOSS%20APK-181715?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-059669.svg)](../../LICENSE)

Paket-ID: `io.appfactory.meterlens` · Version: `1.0.0` (`10000`) · Min SDK: `26` · Target SDK: `35` · Stack: Kotlin, Jetpack Compose, Material 3, Room, DataStore, Glance, WorkManager, CameraX

---

## Schweizer Präzisionsdesign & Native Android-Funktionen

ZählerLens folgt dem Konzept **Swiss Precision Gauge & Architectural Utility Ledger** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) mit technischem Zeichenpapier-Hellmodus (`#F7F8FA`), Graphit-Dunkelmodus (`#10141A`), `1dp`-Haarlinien, tabellarischen Zählwerken (`tnum`) und klaren Sparten-Akzentfarben.

| Funktion | Umsetzung in ZählerLens |
| :--- | :--- |
| **Glance-Startbildschirm-Widget** | `MeterLensGlanceWidget` zeigt geschätzte **Monatskosten** und **Tagesverbrauch** mit 1-Tap **OCR scannen** & **+ Ablesen** |
| **Monatserinnerung am 1.** | `MonthlyReminderWorker` plant anpassbare Benachrichtigungen mit Schnellaktionen |
| **Statische App-Verknüpfungen** | `shortcuts.xml` bietet Direktzugriffe für **OCR scannen**, **Ablesen** und **Prognose** |
| **Foto-Teilen-Ziel** | `MainActivity` verarbeitet `ACTION_SEND` (`image/*`), um Zählerfotos direkt aus der Galerie zu scannen |
| **Taktile Instrumenten-Canvas** | `RollingCounterDrum` animiert Zählrollen mit Haptik; `UtilityConsumptionChartCanvas` normiert Tagesraten; `OcrDigitCorrectionStrip` korrigiert Ziffern per Tipp |
| **Sofort-Beispielhaus** | `SampleHomeGenerator` erzeugt 4 realistische Zähler zum Offline-Testen von Diagrammen, Prognosen und OCR |

---

## Kostenloser Offline-Kern vs. Pro Studio

| Funktion | Kostenloser Kern | Pro Studio |
| :--- | :---: | :---: |
| Unbegrenzte Zähler (Strom, Gas, Wasser, Wärme, Solar) ohne Werbung & Konto | Ja | Ja |
| Fotobeleg mit Zeitstempel & **SHA-256**-Prüfsumme (`PhotoProofStore`) | Ja | Ja |
| Normierte Verbrauchsdiagramme & **Einheits- / Tag-Nacht-Prognose** | Ja | Ja |
| **ECAS-CSV**-Import & vollständiges **JSON / CSV**-Backup | Ja | Ja |
| **Lokale Kamera-OCR** für 7-Segment-LCDs & Rollenzählwerke mit Licht & Blendschutz | — | Ja |
| **Leckage- & Standby-Anomalieradar** (`AnomalyDetectorEngine`) | — | Ja |
| **Staffel- & TOU-Tarifmodellierung** | — | Ja |
| **PDF-Streitbericht mit Fotobelegen** (`DisputePdfExporter`) | — | Ja |

---

## Dual-Flavor-Isolation & Datenschutz (`foss` vs `play`)

- **`foss` (`app/src/foss/`)**: **Keine `INTERNET`- oder `ACCESS_NETWORK_STATE`-Berechtigung**, kein GMS, kein Firebase, keine Tracker. 100 % Open-Source-OCR in reinem Kotlin.
- **`play` (`app/src/play/`)**: Keine Werbung; optionale Google-Anmeldung und mandantengetrennte Synchronisation unter `/tenants/meter-lens/users/{uid}/...` ohne Hochladen von Rohfotos oder personenbezogenen Daten.

---

## Build & Lizenz

Erfordert **JDK 17** und **Android SDK Platform 35**. In `apps/meter-lens/`:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

Lizenz: **Apache License, Version 2.0** ([`LICENSE`](../../LICENSE)). Lokal gebündelte Schriften (SIL OFL 1.1): **Plus Jakarta Sans** und **JetBrains Mono**.

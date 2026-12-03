# ContatoreLens

**Tracker offline per contatori di elettricità, gas, acqua, riscaldamento e solare con OCR fotocamera, prove fotografiche SHA-256, rilevamento perdite e stima bollette — zero pubblicità, zero account e nessun permesso internet nelle build FOSS.**

> **Lingue:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | **Italiano** | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-MeterLens-1D4ED8?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.meterlens)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS%20Build-0891B2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.meterlens/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS%20APK-D97706?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.meterlens)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-Signed%20FOSS%20APK-181715?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-059669.svg)](../../LICENSE)

ID pacchetto: `io.appfactory.meterlens` · Versione: `1.0.0` (`10000`) · SDK min: `26` · Target SDK: `35` · Stack: Kotlin, Jetpack Compose, Material 3, Room, DataStore, Glance, WorkManager, CameraX

---

## Design di Precisione Svizzera e Funzionalità Native Android

ContatoreLens segue lo stile **Swiss Precision Gauge & Architectural Utility Ledger** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) con modalità chiara carta tecnica (`#F7F8FA`), modalità scura grafite (`#10141A`), linee sottili `1dp`, tamburi numerici tabellari (`tnum`) e accenti dedicati per ogni utenza.

| Funzionalità | Implementazione in ContatoreLens |
| :--- | :--- |
| **Widget Glance nella Home** | `MeterLensGlanceWidget` mostra **Stima Bolletta Mensile** e **Consumo Giornaliero** con accessi rapidi **Scansiona OCR** e **+ Registra** |
| **Promemoria il 1º del mese** | `MonthlyReminderWorker` pianifica promemoria mensili personalizzabili con azioni rapide nella notifica |
| **Scorciatoie App statiche** | `shortcuts.xml` fornisce accesso diretto a **Scansiona OCR**, **Registra lettura** e **Previsione bolletta** |
| **Destinazione condivisione foto** | `MainActivity` gestisce `ACTION_SEND` (`image/*`) per inviare foto dei contatori dalla Galleria all’OCR |
| **Canvas strumenti tattili** | `RollingCounterDrum` anima i rulli con feedback tattile; `UtilityConsumptionChartCanvas` normalizza i consumi; `OcrDigitCorrectionStrip` corregge le cifre con un tocco |
| **Casa esempio istantanea** | `SampleHomeGenerator` carica 4 contatori realistici per testare grafici, stime e OCR offline |

---

## Nucleo Gratuito Offline vs Strumenti Pro

| Funzionalità | Nucleo Gratuito | Pro Studio |
| :--- | :---: | :---: |
| Contatori illimitati (Luce, Gas, Acqua, Riscaldamento, Solare) senza pubblicità né account | Sì | Sì |
| Prove fotografiche con timestamp e checksum **SHA-256** (`PhotoProofStore`) | Sì | Sì |
| Grafici normalizzati e previsione bolletta **Fissa & Bioraria** | Sì | Sì |
| Importazione **CSV ECAS** e backup completo **JSON / CSV** | Sì | Sì |
| **OCR fotocamera sul dispositivo** per LCD 7 segmenti e rulli con torcia e antiriflesso | — | Sì |
| **Radar perdite d’acqua occulte & consumi standby** (`AnomalyDetectorEngine`) | — | Sì |
| Motore tariffario **a scaglioni e fasce TOU** | — | Sì |
| Esportazione **Report PDF di contestazione con foto** (`DisputePdfExporter`) | — | Sì |

---

## Isolamento Dual-Flavor e Privacy (`foss` vs `play`)

- **`foss` (`app/src/foss/`)**: **Zero permessi `INTERNET` o `ACCESS_NETWORK_STATE`**, zero GMS, zero Firebase, zero tracker. OCR 100% open source in Kotlin puro.
- **`play` (`app/src/play/`)**: Zero pubblicità; accesso Google facoltativo e sincronizzazione isolata su `/tenants/meter-lens/users/{uid}/...` senza caricare foto originali o dati personali.

---

## Compilazione e Licenza

Richiede **JDK 17** e **Android SDK Platform 35**. Da `apps/meter-lens/`:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

Licenza **Apache License, Version 2.0** ([`LICENSE`](../../LICENSE)). Font inclusi localmente sotto SIL OFL 1.1: **Plus Jakarta Sans** e **JetBrains Mono**.

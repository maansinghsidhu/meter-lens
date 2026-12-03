# MeterLens

**Pelacak meteran listrik, gas, air, pemanas & surya luring-pertama dengan OCR kamera, bukti foto SHA-256, deteksi anomali kebocoran, dan peramal tagihan — nol iklan, nol akun, dan tanpa izin internet pada build FOSS.**

> **Bahasa:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | **Bahasa Indonesia** | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-MeterLens-1D4ED8?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.meterlens)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS%20Build-0891B2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.meterlens/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS%20APK-D97706?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.meterlens)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-Signed%20FOSS%20APK-181715?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-059669.svg)](../../LICENSE)

ID Paket: `io.appfactory.meterlens` · Versi: `1.0.0` (`10000`) · Min SDK: `26` · Target SDK: `35` · Stack: Kotlin, Jetpack Compose, Material 3, Room, DataStore, Glance, WorkManager, CameraX

---

## Desain Pengukur Presisi Swiss & Fitur Asli Android

MeterLens dirancang dengan gaya **Swiss Precision Gauge & Architectural Utility Ledger** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) — mode terang kertas gambar (`#F7F8FA`), mode gelap grafit gardu (`#10141A`), garis tipis `1dp`, dan drum angka tabular (`tnum`).

| Kemampuan | Implementasi MeterLens |
| :--- | :--- |
| **Widget Layar Utama Glance** | `MeterLensGlanceWidget` menampilkan **Est. Tagihan Bulanan** dan **Laju Harian** dengan tautan cepat **Pindai OCR** dan **+ Catat** |
| **Pengingat Tanggal 1 WorkManager** | `MonthlyReminderWorker` menjadwalkan notifikasi bulanan yang dapat disesuaikan dengan tombol aksi cepat |
| **Pintasan Aplikasi Statis** | `shortcuts.xml` menyediakan pintasan langsung ke **Pindai OCR**, **Catat Angka**, dan **Prediksi Tagihan** |
| **Target Berbagi Foto Langsung** | `MainActivity` menangani `ACTION_SEND` (`image/*`) untuk meneruskan foto dari Galeri langsung ke OCR |
| **Kanvas Instrumen Taktil** | `RollingCounterDrum` menganimasikan drum angka dengan haptik; `UtilityConsumptionChartCanvas` memplot konsumsi ternormalisasi; `OcrDigitCorrectionStrip` mengoreksi digit 1-ketuk |
| **Lab Contoh Rumah Instan** | `SampleHomeGenerator` membuat 4 riwayat meteran realistis secara luring dalam hitungan detik |

---

## Inti Gratis Luring vs Alat Pro Studio

| Fitur | Inti Gratis Luring | Alat Pro Studio |
| :--- | :---: | :---: |
| Meteran tak terbatas (Listrik, Gas, Air, Pemanas, Surya) tanpa iklan atau akun | Ya | Ya |
| Lampiran **Bukti Foto** berstempel waktu dengan checksum **SHA-256** (`PhotoProofStore`) | Ya | Ya |
| Grafik konsumsi harian/bulanan ternormalisasi & peramal **Tarif Tetap & Ganda** | Ya | Ya |
| Impor **CSV ECAS** dan cadangan penuh **JSON / CSV** | Ya | Ya |
| **Kamera Meteran OCR di Perangkat** untuk LCD 7-segmen & drum dengan senter & anti-silau | — | Ya |
| **Detektor Kebocoran Air Tersembunyi & Anomali Siaga** (`AnomalyDetectorEngine`) | — | Ya |
| Mesin tarif **Multi-Tier TOU** & blok bertingkat | — | Ya |
| Ekspor **Laporan Sengketa PDF Bukti Foto** (`DisputePdfExporter`) | — | Ya |

---

## Isolasi Dual-Flavor & Jaminan Privasi (`foss` vs `play`)

- **`foss` (`app/src/foss/`)**: **Nol izin `INTERNET` atau `ACCESS_NETWORK_STATE`**, nol GMS, nol Firebase, nol pelacak. OCR 100% sumber terbuka dalam Kotlin murni.
- **`play` (`app/src/play/`)**: Nol iklan; sinkronisasi opsional dengan Google hanya ke `/tenants/meter-lens/users/{uid}/...` tanpa pernah mengunggah foto bukti mentah atau PII.

---

## Build & Lisensi

Membutuhkan **JDK 17** dan **Android SDK Platform 35**. Dari `apps/meter-lens/`:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

Lisensi: **Apache License, Version 2.0** ([`LICENSE`](../../LICENSE)). Font lokal bawaan (SIL OFL 1.1): **Plus Jakarta Sans** dan **JetBrains Mono**.

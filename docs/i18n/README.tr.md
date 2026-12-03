# SayaçLens

**Kamera OCR, SHA-256 fotoğraf kanıtları, kaçak anormallik tespiti ve fatura tahmini özellikli, çevrimdışı öncelikli elektrik, doğalgaz, su, ısıtma ve güneş enerjisi sayaç takipçisi — sıfır reklam, sıfır hesap zorunluluğu ve FOSS derlemelerinde sıfır internet izni.**

> **Diller:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | **Türkçe** | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-MeterLens-1D4ED8?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.meterlens)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS%20Build-0891B2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.meterlens/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS%20APK-D97706?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.meterlens)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-Signed%20FOSS%20APK-181715?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-059669.svg)](../../LICENSE)

Paket Kimliği: `io.appfactory.meterlens` · Sürüm: `1.0.0` (`10000`) · Min SDK: `26` · Hedef SDK: `35` · Yığın: Kotlin, Jetpack Compose, Material 3, Room, DataStore, Glance, WorkManager, CameraX

---

## İsviçre Hassasiyetinde Tasarım ve Yerel Android Yetenekleri

SayaçLens, **Swiss Precision Gauge & Architectural Utility Ledger** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) estetiğini izler: teknik çizim kâğıdı açık modu (`#F7F8FA`), trafo merkezi grafiti koyu modu (`#10141A`), `1dp` ince çizgiler ve tablosal sayaç tamburları (`tnum`).

| Yetenek | SayaçLens Uygulaması |
| :--- | :--- |
| **Glance Ana Ekran Widget\'ı** | `MeterLensGlanceWidget` sabitlenen sayaçlarda **Aylık Tahmini Fatura** ve **Günlük Tüketim** ile tek dokunuşla **OCR Tara** ve **+ Okuma** sunar |
| **Ayın 1\'i WorkManager Hatırlatıcıları** | `MonthlyReminderWorker` satır içi hızlı aksiyonlarla özelleştirilebilir aylık bildirimler planlar |
| **Statik Uygulama Kısayolları** | `shortcuts.xml` doğrudan **OCR Tara**, **Okuma Kaydet** ve **Fatura Tahmini** kısayollarını sağlar |
| **Doğrudan Fotoğraf Paylaşım Hedefi** | `MainActivity`, Galeriden doğrudan OCR\'a sayaç fotoğrafı göndermek için `ACTION_SEND` (`image/*`) destekler |
| **Dokunsal Enstrüman Kanvası** | `RollingCounterDrum` haptik geri bildirimli tamburlar, `UtilityConsumptionChartCanvas` normalize grafikler ve `OcrDigitCorrectionStrip` tek dokunuşla düzeltme sunar |
| **Anında Örnek Ev Laboratuvarı** | `SampleHomeGenerator` saniyeler içinde çevrimdışı test için 4 gerçekçi sayaç geçmişi oluşturur |

---

## Ücretsiz Çevrimdışı Çekirdek vs Pro Stüdyo Araçları

| Özellik | Ücretsiz Çekirdek | Pro Stüdyo |
| :--- | :---: | :---: |
| Reklamsız ve hesapsız sınırsız sayaç (Elektrik, Doğalgaz, Su, Isıtma, Güneş) | Evet | Evet |
| **SHA-256** özetli zaman damgalı **Fotoğraf Kanıtı** (`PhotoProofStore`) | Evet | Evet |
| Normalize günlük/aylık grafikler & **Sabit / Çift Tarife** fatura tahmini | Evet | Evet |
| **ECAS CSV** içe aktarma ve tam **JSON / CSV** yerel yedekleme | Evet | Evet |
| Flaş ve parlama gidermeli **Cihaz İçi Kamera OCR** (7-segment LCD & tambur) | — | Evet |
| **Gizli Su Kaçağı & Bekleme Gücü Anormallik Algılayıcı** (`AnomalyDetectorEngine`) | — | Evet |
| **Çok Kademeli Zamanlı (TOU)** ve blok tarife motoru | — | Evet |
| **Fotoğraf Kanıtlı PDF İtiraz Raporu** dışa aktarımı (`DisputePdfExporter`) | — | Evet |

---

## Dual-Flavor İzolasyonu ve Gizlilik (`foss` vs `play`)

- **`foss` (`app/src/foss/`)**: **Sıfır `INTERNET` veya `ACCESS_NETWORK_STATE` izni**, sıfır GMS, sıfır Firebase, sıfır izleyici. Saf Kotlin ile %100 açık kaynak OCR.
- **`play` (`app/src/play/`)**: Sıfır reklam; yalnızca isteğe bağlı Google oturumunda ham fotoğraflar veya kişisel veriler olmadan `/tenants/meter-lens/users/{uid}/...` altına eşitleme.

---

## Derleme ve Lisans

**JDK 17** ve **Android SDK Platform 35** gerektirir. `apps/meter-lens/` içinde:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

Lisans: **Apache License, Version 2.0** ([`LICENSE`](../../LICENSE)). Yerel yazı tipleri (SIL OFL 1.1): **Plus Jakarta Sans** ve **JetBrains Mono**.

# MedidorLens

**Rastreador de contadores de electricidad, gas, agua, calefacción y energía solar 100 % sin conexión con cámara OCR, pruebas fotográficas SHA-256, detección de fugas y previsión de facturas — cero anuncios, cero cuentas y sin permiso de internet en compilaciones FOSS.**

> **Idiomas:** [English](../../README.md) | **Español** | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-MeterLens-1D4ED8?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.meterlens)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS%20Build-0891B2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.meterlens/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS%20APK-D97706?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.meterlens)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-Signed%20FOSS%20APK-181715?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-059669.svg)](../../LICENSE)

ID de paquete: `io.appfactory.meterlens` · Versión: `1.0.0` (`10000`) · SDK mín.: `26` · SDK obj.: `35` · Stack: Kotlin, Jetpack Compose, Material 3, Room, DataStore, Glance, WorkManager, CameraX

---

## Diseño de Precisión Suiza y Capacidades Nativas de Android

MedidorLens está diseñado como un **Medidor de Precisión Suiza y Libro Técnico de Suministros** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) con modo claro papel técnico (`#F7F8FA`) y modo oscuro grafito de subestación (`#10141A`), líneas finas de `1dp`, tambores numéricos tabulares (`tnum`) y acentos por tipo de suministro (**Cobalto Eléctrico**, **Cobre Gas**, **Agua Turquesa**, **Óxido Calor** y **Esmeralda Solar**).

| Capacidad | Implementación en MedidorLens |
| :--- | :--- |
| **Widget Glance de inicio** | `MeterLensGlanceWidget` muestra la **Factura Mensual Est.** y el **Consumo Diario** con accesos directos a **Escanear OCR** y **+ Registrar** |
| **Recordatorios día 1 del mes** | `MonthlyReminderWorker` programa avisos mensuales configurables con acciones rápidas en la notificación |
| **Accesos directos estáticos** | `shortcuts.xml` ofrece atajos directos para **Escanear**, **Registrar lectura** y **Previsión de factura** |
| **Destino de foto compartida** | `MainActivity` gestiona `ACTION_SEND` (`image/*`) para enviar fotos de contadores directo desde la Galería al OCR |
| **Lienzo táctil de instrumentos** | `RollingCounterDrum` anima ruedas numéricas con háptica; `UtilityConsumptionChartCanvas` grafica tasas diarias normalizadas; `OcrDigitCorrectionStrip` permite corregir dígitos en 1 toque |
| **Casa de ejemplo al instante** | `SampleHomeGenerator` carga 4 contadores realistas para probar gráficos, previsiones y OCR sin conexión en segundos |

---

## Núcleo Gratis Sin Conexión vs. Herramientas Pro

| Función | Núcleo Gratis | Pro Studio |
| :--- | :---: | :---: |
| Contadores ilimitados (Electricidad, Gas, Agua, Calefacción, Solar) sin anuncios ni cuentas | Sí | Sí |
| Pruebas fotográficas con sello temporal y checksum **SHA-256** (`PhotoProofStore`) | Sí | Sí |
| Gráficos diarios/mensuales normalizados y previsión de factura **Fija y Doble Tarifa** | Sí | Sí |
| Importación **CSV ECAS** y copia de seguridad completa **JSON / CSV** | Sí | Sí |
| **OCR de cámara en el dispositivo** para LCD de 7 segmentos y tambores giratorios con control de linterna y antireflejo | — | Sí |
| **Detector de fugas ocultas de agua y anomalías en espera** (`AnomalyDetectorEngine`) | — | Sí |
| Motor tarifario **multitramo y horario TOU** | — | Sí |
| Exportación de **Informe PDF de disputa con fotos** (`DisputePdfExporter`) | — | Sí |

---

## Aislamiento Dual-Flavor y Privacidad (`foss` vs `play`)

- **`foss` (`app/src/foss/`)**: **Cero permisos `INTERNET` o `ACCESS_NETWORK_STATE`**, cero GMS, cero Firebase, cero rastreadores. OCR 100 % código abierto en Kotlin puro.
- **`play` (`app/src/play/`)**: Cero anuncios; inicio de sesión opcional con Google y sincronización aislada en `/tenants/meter-lens/users/{uid}/...` sin subir fotos de prueba ni datos personales.

---

## Compilación y Licencia

Requiere **JDK 17** y **Android SDK Platform 35**. Desde `apps/meter-lens/`:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

Licencia **Apache License, Version 2.0** ([`LICENSE`](../../LICENSE)). Fuentes incluidas localmente bajo SIL OFL 1.1: **Plus Jakarta Sans** y **JetBrains Mono**.

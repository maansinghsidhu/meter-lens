# ميتر لنس

**متتبع عدادات الكهرباء والغاز والمياه والتدفئة والطاقة الشمسية دون اتصال بالإنترنت، مزود بقارئ OCR بالكاميرا، وإثباتات صور SHA-256، وكشف تسربات المياه، وتوقع الفواتير — بدون إعلانات، وبدون حسابات، وبدون إذن إنترنت في نسخ FOSS.**

> **اللغات:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | **العربية**

[![Google Play](https://img.shields.io/badge/Google%20Play-MeterLens-1D4ED8?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.meterlens)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS%20Build-0891B2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.meterlens/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS%20APK-D97706?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.meterlens)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-Signed%20FOSS%20APK-181715?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-059669.svg)](../../LICENSE)

معرّف الحزمة: `io.appfactory.meterlens` · الإصدار: `1.0.0` (`10000`) · Min SDK: `26` · Target SDK: `35` · التقنيات: Kotlin, Jetpack Compose, Material 3, Room, DataStore, Glance, WorkManager, CameraX

---

## تصميم القياس السويسري الدقيق وميزات أندرويد الأصلية

صُمم ميتر لنس بأسلوب **Swiss Precision Gauge & Architectural Utility Ledger** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) مع الوضع الفاتح (`#F7F8FA`) والوضع الداكن الجرافيتي (`#10141A`) وخطوط تقنية بسماكة `1dp` وعجلات أرقام جدولية (`tnum`).

| الميزة | التنفيذ في ميتر لنس |
| :--- | :--- |
| **أداة الشاشة الرئيسية Glance** | تعرض `MeterLensGlanceWidget` **الفاتورة الشهرية التقديرية** و**معدل الاستهلاك اليومي** مع أزرار سريعة لـ **مسح OCR** و**+ تسجيل قراءة** |
| **تذكيرات يوم 1 عبر WorkManager** | يجدول `MonthlyReminderWorker` إشعارات شهرية قابلة للتخصيص مع إجراءات سريعة مباشرة |
| **اختصارات التطبيق الثابتة** | يوفر `shortcuts.xml` وصولاً مباشراً إلى **مسح OCR** و**تسجيل قراءة** و**توقع الفاتورة** |
| **هدف مشاركة الصور المباشر** | يدعم `MainActivity` إجراء `ACTION_SEND` (`image/*`) لإرسال صور العداد من المعرض مباشرة إلى OCR |
| **لوحة أجهزة تفاعلية** | تحرك `RollingCounterDrum` عجلات الأرقام باهتزاز لمسي، وترسم `UtilityConsumptionChartCanvas` معدلات الاستهلاك، وتتيح `OcrDigitCorrectionStrip` تصحيح الأرقام بنقرة |
| **مختبر المنزل التجريبي الفوري** | ينشئ `SampleHomeGenerator` سجل 4 عدادات واقعية لاختبار الرسوم والتوقعات وOCR دون إنترنت |

---

## النواة المجانية دون اتصال مقابل أدوات Pro

| الميزة | النواة المجانية | أدوات Pro |
| :--- | :---: | :---: |
| عدادات غير محدودة (كهرباء، غاز، مياه، تدفئة، طاقة شمسية) بدون إعلانات أو حسابات | نعم | نعم |
| إرفاق **إثبات صورة** مختوم بالوقت مع بصمة **SHA-256** (`PhotoProofStore`) | نعم | نعم |
| رسوم استهلاك يومية/شهرية معايرة وتوقع فاتورة **ثابتة ومزدوجة** | نعم | نعم |
| استيراد **ECAS CSV** ونسخ احتياطي محلي كامل **JSON / CSV** | نعم | نعم |
| **OCR الكاميرا على الجهاز** لشاشات LCD بـ 7 مقاطع والأسطوانات مع الكشاف ومعالجة الوهج | — | نعم |
| **كاشف تسربات المياه الخفية وشذوذ الاستعداد** (`AnomalyDetectorEngine`) | — | نعم |
| محرك تعرفات **الشرائح وأوقات الاستخدام TOU** | — | نعم |
| تصدير **تقرير اعتراض PDF بالصور الموثقة** (`DisputePdfExporter`) | — | نعم |

---

## العزل بين النسختين وضمان الخصوصية (`foss` مقابل `play`)

- **`foss` (`app/src/foss/`)**: **بدون أي إذن `INTERNET` أو `ACCESS_NETWORK_STATE`**، بدون GMS أو Firebase أو متتبعات. محرك OCR مفتوح المصدر 100% بلغة Kotlin.
- **`play` (`app/src/play/`)**: بدون إعلانات؛ مزامنة اختيارية بحساب Google فقط تحت `/tenants/meter-lens/users/{uid}/...` دون رفع الصور الخام أو البيانات الشخصية.

---

## البناء والترخيص

يتطلب **JDK 17** و**Android SDK Platform 35**. من داخل `apps/meter-lens/`:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

الترخيص: **Apache License, Version 2.0** ([`LICENSE`](../../LICENSE)). الخطوط المضمنة محلياً (SIL OFL 1.1): **Plus Jakarta Sans** و**JetBrains Mono**.

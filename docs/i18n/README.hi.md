# मीटरलेंस

**कैमरा OCR, SHA-256 फ़ोटो प्रमाण, रिसाव विसंगति पहचान और बिल पूर्वानुमान के साथ ऑफ़लाइन-प्रथम बिजली, गैस, पानी, हीटिंग और सोलर मीटर ट्रैकर — शून्य विज्ञापन, शून्य खाते और FOSS बिल्ड में शून्य इंटरनेट अनुमति।**

> **भाषाएँ:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | **हिन्दी** | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-MeterLens-1D4ED8?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.meterlens)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS%20Build-0891B2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.meterlens/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS%20APK-D97706?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.meterlens)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-Signed%20FOSS%20APK-181715?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-059669.svg)](../../LICENSE)

पैकेज ID: `io.appfactory.meterlens` · संस्करण: `1.0.0` (`10000`) · Min SDK: `26` · Target SDK: `35` · स्टैक: Kotlin, Jetpack Compose, Material 3, Room, DataStore, Glance, WorkManager, CameraX

---

## स्विस सटीक गेज डिज़ाइन और नेटिव Android क्षमताएँ

मीटरलेंस को **Swiss Precision Gauge & Architectural Utility Ledger** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) के रूप में डिज़ाइन किया गया है — ड्राफ़्टिंग-पेपर लाइट मोड (`#F7F8FA`), सबस्टेशन-ग्रेफ़ाइट डार्क मोड (`#10141A`), `1dp` तकनीकी हेयरलाइन और टैबुलर काउंटर ड्रम (`tnum`)।

| क्षमता | मीटरलेंस कार्यान्वयन |
| :--- | :--- |
| **Glance होम स्क्रीन विजेट** | `MeterLensGlanceWidget` पिन किए गए मीटरों का **मासिक अनुमानित बिल** व **दैनिक दर** दिखाता है और 1-टैप **OCR स्कैन** व **+ रीडिंग** खोलता है |
| **माह की 1 तारीख़ के WorkManager रिमाइंडर** | `MonthlyReminderWorker` इनलाइन त्वरित एक्शन के साथ अनुकूलन योग्य मासिक सूचनाएँ भेजता है |
| **स्टैटिक ऐप शॉर्टकट** | `shortcuts.xml` सीधे **स्कैन OCR**, **रीडिंग दर्ज करें** और **बिल अनुमान** खोलता है |
| **सीधा फ़ोटो शेयर लक्ष्य** | `MainActivity` सीधे गैलरी से OCR में मीटर फ़ोटो भेजने के लिए `ACTION_SEND` (`image/*`) संभालता है |
| **स्पर्शनीय इंस्ट्रूमेंट कैनवास** | `RollingCounterDrum` हैप्टिक ड्रम एनीमेशन, `UtilityConsumptionChartCanvas` सामान्यीकृत ग्राफ़ और `OcrDigitCorrectionStrip` 1-टैप सुधार देता है |
| **त्वरित नमूना घर लैब** | `SampleHomeGenerator` कुछ सेकंड में चार्ट, पूर्वानुमान और OCR जांचने के लिए 4 यथार्थवादी मीटर बनाता है |

---

## मुफ़्त ऑफ़लाइन कोर बनाम Pro स्टूडियो टूल्स

| सुविधा | मुफ़्त कोर | Pro स्टूडियो |
| :--- | :---: | :---: |
| असीमित मीटर (बिजली, गैस, पानी, हीटिंग, सोलर), बिना विज्ञापन या खाते के | हाँ | हाँ |
| **SHA-256** चेकसम के साथ टाइमस्टैम्प **फ़ोटो-प्रूफ़** (`PhotoProofStore`) | हाँ | हाँ |
| सामान्यीकृत दैनिक/मासिक चार्ट और **फ़्लैट व दोहरा-टैरिफ़** बिल पूर्वानुमान | हाँ | हाँ |
| **ECAS CSV** आयात और पूर्ण **JSON / CSV** स्थानीय बैकअप | हाँ | हाँ |
| टॉर्च व चमक सुधार सहित **ऑन-डिवाइस कैमरा मीटर OCR** | — | हाँ |
| **छिपा पानी रिसाव और स्टैंडबाय पावर विसंगति डिटेक्टर** (`AnomalyDetectorEngine`) | — | हाँ |
| **मल्टी-टियर TOU** और स्लैब ब्लॉक टैरिफ़ इंजन | — | हाँ |
| **फ़ोटो-प्रूफ़ PDF विवाद रिपोर्ट** निर्यात (`DisputePdfExporter`) | — | हाँ |

---

## डुअल-फ़्लेवर अलगाव और गोपनीयता (`foss` बनाम `play`)

- **`foss` (`app/src/foss/`)**: **शून्य `INTERNET` या `ACCESS_NETWORK_STATE` अनुमति**, शून्य GMS, शून्य Firebase, शून्य ट्रैकर। शुद्ध Kotlin में 100% ओपन-सोर्स OCR।
- **`play` (`app/src/play/`)**: शून्य विज्ञापन; केवल वैकल्पिक Google साइन-इन पर `/tenants/meter-lens/users/{uid}/...` में सिंक (कभी भी फ़ोटो प्रमाण या PII अपलोड नहीं होता)।

---

## बिल्ड और लाइसेंस

**JDK 17** और **Android SDK Platform 35** आवश्यक है। `apps/meter-lens/` में चलाएँ:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

लाइसेंस: **Apache License, Version 2.0** ([`LICENSE`](../../LICENSE))। स्थानीय बंडल फ़ॉन्ट (SIL OFL 1.1): **Plus Jakarta Sans** और **JetBrains Mono**।

# 表计镜头

**完全离线的电表、燃气表、水表、供暖与光伏表计追踪器，支持相机 OCR 识数、SHA-256 照片存证、暗漏异常检测与账单预测——零广告、零账号，FOSS 版本零网络权限。**

> **语言：** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | **简体中文** | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-MeterLens-1D4ED8?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.meterlens)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS%20Build-0891B2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.meterlens/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS%20APK-D97706?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.meterlens)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-Signed%20FOSS%20APK-181715?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-059669.svg)](../../LICENSE)

包名: `io.appfactory.meterlens` · 版本: `1.0.0` (`10000`) · Min SDK: `26` · Target SDK: `35` · 技术栈: Kotlin, Jetpack Compose, Material 3, Room, DataStore, Glance, WorkManager, CameraX

---

## 瑞士精密仪表设计与 Android 原生特性

表计镜头采用 **瑞士精密仪表与建筑工程账本** 设计语言（[`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)），提供绘图纸浅色模式（`#F7F8FA`）和变电站石墨深色模式（`#10141A`）、`1dp` 技术细线与等宽数字滚轮（`tnum`）。

| 能力 | 表计镜头实现 |
| :--- | :--- |
| **Glance 桌面微件** | `MeterLensGlanceWidget` 实时展示**每月预估账单**与**日均消耗速率**，支持一键直达 **OCR 扫描**与 **+ 抄表** |
| **每月 1 日 WorkManager 提醒** | `MonthlyReminderWorker` 支持自定义提醒日期并在通知栏提供快捷操作按钮 |
| **静态应用快捷方式** | `shortcuts.xml` 提供**相机 OCR 扫描**、**记录读数**和**账单预测**直达入口 |
| **照片直接分享目标** | `MainActivity` 接收 `ACTION_SEND`（`image/*`），可直接从相册将表计照片分享至 OCR |
| **触感仪表盘画布** | `RollingCounterDrum` 滚轮动效、`UtilityConsumptionChartCanvas` 归一化曲线与 `OcrDigitCorrectionStrip` 单击纠错 |
| **一键示例家庭实验室** | `SampleHomeGenerator` 秒级生成 4 个真实表计与历史数据，离线体验图表与漏水预警 |

---

## 免费离线核心 vs Pro 专业工具

| 功能 | 免费离线核心 | Pro 专业工具 |
| :--- | :---: | :---: |
| 无限表计（电力、燃气、水表、供暖、光伏净计量），零广告免登录 | 支持 | 支持 |
| 带时间戳与 **SHA-256** 校验和的本地**照片存证**（`PhotoProofStore`） | 支持 | 支持 |
| 归一化日均/月度图表及**单一 / 峰谷双费率**账单预测 | 支持 | 支持 |
| **ECAS CSV** 导入及完整的 **JSON / CSV** 本地备份还原 | 支持 | 支持 |
| **本地相机 OCR**（7 段数码管 LCD 与滚轮表盘、补光灯与防反光补偿） | — | 支持 |
| **隐藏漏水与待机功耗异常检测雷达**（`AnomalyDetectorEngine`） | — | 支持 |
| **多阶梯与分时（TOU）**费率引擎 | — | 支持 |
| **带时间戳照片存证的 PDF 争议报告**导出（`DisputePdfExporter`） | — | 支持 |

---

## 双构建变体隔离与隐私保证（`foss` vs `play`）

- **`foss` (`app/src/foss/`)**：**完全移除 `INTERNET` 与 `ACCESS_NETWORK_STATE` 权限**，零 GMS、零 Firebase、零追踪器，纯 Kotlin 开源 OCR。
- **`play` (`app/src/play/`)**：零广告；仅在用户主动使用 Google 登录时将表计与读数同步至 `/tenants/meter-lens/users/{uid}/...`（绝不上传照片原图或个人隐私）。

---

## 构建与开源协议

需要 **JDK 17** 和 **Android SDK Platform 35**。在 `apps/meter-lens/` 目录下运行：

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

开源协议：**Apache License, Version 2.0**（[`LICENSE`](../../LICENSE)）。本地打包字体（SIL OFL 1.1）：**Plus Jakarta Sans** 与 **JetBrains Mono**。

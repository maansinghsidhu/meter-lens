# 表计镜头 — 隐私政策

**最后更新：** 2026-12-03 · **应用包名：** `io.appfactory.meterlens`

> **语言：** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | **简体中文** | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 本地端 OCR 与分析优先
相机表计 OCR（7 段数码管 LCD 与滚轮识别）、用量归一化、账单预测、暗漏异常检测、SHA-256 照片存证校验以及 PDF 争议报告生成均 **100% 在您的本地设备上运行**。表计照片与相机画面绝不会离开您的手机。

## 2. 零广告与零追踪器
表计镜头不包含**任何广告 SDK**、**任何行为分析工具**或**任何第三方追踪库**。

## 3. 开源离线模式（`foss` 构建版）
开源 `foss` 构建版本（通过 F-Droid、IzzyOnDroid 和 GitHub Releases 分发）**完全移除了 `INTERNET` 与 `ACCESS_NETWORK_STATE` 权限**。所有表计、读数、费率、照片存证以及 CSV/JSON 导出文件均仅保存在本地设备存储中。

## 4. 可选云同步（`play` 构建版）
登录账号完全可选。如果您在 Google Play 版本中选择使用 Google 登录，系统仅将您的表计、读数、费率与汇总计数同步至隔离的云端工作区（`/tenants/meter-lens/users/{uid}/...`）。原始照片存证、个人联系信息与计费权限字段绝不会上传。您可随时在**设置**中一键退出登录。

## 5. 本地存储控制与数据可迁移性
您始终对个人数据拥有完全控制权：
- 直接在**设置**中通过 **ECAS CSV** 导入/导出读数，或生成完整的 **JSON 备份**快照。
- 在本地导出带时间戳的**照片存证 PDF 争议报告**供个人留存。
- 随时在应用内删除单条读数、表计或费率方案。

## 6. 信息辅助工具免责声明
表计镜头提供的用量分析、账单估算及暗漏/待机预警仅用于个人记录与信息参考——**并非**法定计量检定装置或专业水电检修服务。请务必以实体表盘读数和公用事业机构官方账单为准。

# MeterLens — Kebijakan Privasi

**Terakhir Diperbarui:** 2026-12-03 · **ID Paket:** `io.appfactory.meterlens`

> **Bahasa:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | **Bahasa Indonesia** | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. OCR Meteran & Analitik di Perangkat Utama
OCR kamera meteran (klasifikasi LCD 7-segmen & drum putar), normalisasi konsumsi, perkiraan tagihan, deteksi anomali kebocoran, hashing bukti foto SHA-256, dan pembuatan paket PDF sengketa berjalan **100% di perangkat Anda**. Foto meteran dan bingkai kamera tidak pernah meninggalkan ponsel Anda.

## 2. Nol Iklan & Nol Pelacak
MeterLens tidak mengandung **SDK periklanan**, **analitik perilaku**, maupun **pustaka pelacakan pihak ketiga**.

## 3. Mode Luring Sumber Terbuka (Varian `foss`)
Build sumber terbuka `foss` (didistribusikan di F-Droid, IzzyOnDroid, dan GitHub Releases) menghapus **izin `INTERNET` dan `ACCESS_NETWORK_STATE` sepenuhnya**. Semua meteran utilitas, catatan angka, tarif, bukti foto, dan ekspor CSV/JSON tersimpan secara eksklusif di penyimpanan lokal perangkat.

## 4. Sinkronisasi Cloud Opsional (Varian `play`)
Masuk ke akun bersifat opsional sepenuhnya. Jika Anda memilih masuk dengan Google di build Google Play, hanya meteran, angka catatan, tarif, dan ringkasan hitungan yang disinkronkan ke ruang cloud MeterLens terisolasi milik Anda (`/tenants/meter-lens/users/{uid}/...`). Bukti foto mentah, detail kontak pribadi, dan data hak tagihan tidak pernah diunggah. Anda dapat keluar dengan satu ketukan kapan saja dari **Setelan**.

## 5. Kontrol Penyimpanan Lokal & Portabilitas Data
Anda memiliki kendali penuh atas data Anda setiap saat:
- Impor dan ekspor catatan melalui **CSV ECAS** atau salinan **JSON backup** lengkap langsung dari **Setelan**.
- Ekspor **Laporan Sengketa PDF Bukti Foto** berstempel waktu secara lokal untuk arsip Anda sendiri.
- Hapus catatan tunggal, meteran, atau tarif kapan saja langsung di dalam aplikasi.

## 6. Sangkalan Alat Bantu Informasi
MeterLens menyediakan analitik konsumsi, estimasi tagihan, dan peringatan kebocoran/beban siaga semata-mata untuk pencatatan pribadi dan informasi — **bukan** alat ukur resmi utilitas maupun inspeksi teknis listrik/pipa profesional. Selalu periksa angka fisik meteran dan tagihan resmi penyedia layanan.

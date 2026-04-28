<h1 align="center">FitMedia</h1>

<p align="center">
  <strong>On-Device Media Shrinker — Paskan Ukurannya, Langsung Kirim! 🚀</strong>
</p>

<p align="center">
  <img alt="Android" src="https://img.shields.io/badge/Platform-Android%208.0+-3DDC84?logo=android&logoColor=white">
  <img alt="Kotlin" src="https://img.shields.io/badge/Language-Kotlin%202.0-7F52FF?logo=kotlin&logoColor=white">
  <img alt="Compose" src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=android&logoColor=white">
  <img alt="Size" src="https://img.shields.io/badge/APK_Size-11MB-blue">
  <img alt="Privacy" src="https://img.shields.io/badge/Privacy-100%25%20Offline-success">
</p>

---

## 😫 The Pain: "File Terlalu Besar"

Pernah merekam *voice note* penting atau mendownload klip audio, lalu gagal dikirim via Telegram atau WhatsApp karena batasan ukuran file? 

Bingung harus mengatur *bitrate*, format, atau resolusi? Tidak punya PC untuk kompresi manual? 

Anda hanya ingin file tersebut **PAS** dan bisa terkirim.

## ✨ The Solution: Target-Size First!

**FitMedia** hadir sebagai jembatan cerdas antara file media Anda dan aplikasi chat. 

Tidak perlu pusing soal teknis. Cukup *Share* file Anda ke FitMedia, tentukan ukuran target (contoh: 20MB), dan biarkan mesin kompresi pintar kami yang bekerja. FitMedia secara otomatis menghitung *bitrate* yang tepat, melakukan *downmixing*, bahkan memisahkan audio dari video jika diperlukan — agar file Anda selalu pas dengan batasan aplikasi tujuan.

---

## 🎯 Fitur Unggulan

- 📏 **Target-Size First:** Masukkan target dalam MB, kami yang hitung sisanya.
- 🔗 **Share Intent Integration:** Tidak perlu buka aplikasi manual. Cukup pilih "Share" dari galeri atau file manager, lalu pilih FitMedia. Mendukung pengiriman banyak file sekaligus!
- 🎬 **Video to Audio Auto-Extract:** Mengirim video panjang tapi hanya butuh suaranya? FitMedia otomatis mengekstrak trek audio agar muat dalam ukuran sekecil apa pun.
- 🧠 **Auto Step-Down Engine:** Jika hasil kompresi masih terlalu besar, mesin akan otomatis mengulang proses dengan pengaturan yang lebih ketat (turunkan bitrate, paksa Mono, hingga kompresi Opus) hingga target tercapai.
- ⚡ **Sequential Batch Queue:** Proses antrean file secara cerdas tanpa membuat HP panas atau *nge-lag*.
- 🔒 **100% Offline & Private:** FitMedia bekerja secara lokal di HP Anda. **Tidak ada akses internet.** File Anda aman.

---

## 🛠 Tech Stack

FitMedia dibangun dengan teknologi modern dan standar terbaik Android:

- **100% Kotlin**
- **UI:** Jetpack Compose (Material 3 Dynamic Color)
- **Architecture:** MVVM + Clean Architecture
- **Dependency Injection:** Hilt (Dagger)
- **Asynchronous:** Kotlin Coroutines & Flow
- **Local Storage:** DataStore Preferences
- **Media Engine:** FFmpegKit (Audio-only variant)

---

## 📱 Cara Kerja (User Flow)

1. Pilih satu atau beberapa file audio/video dari File Manager atau Gallery.
2. Klik **Share** dan pilih **FitMedia**.
3. File akan masuk ke Antrean (*Queue*).
4. Atur target ukuran file (Default: 20MB untuk Telegram/WhatsApp).
5. Klik **Start**.
6. Setelah selesai, dengarkan *preview* singkat, lalu langsung **Share** kembali ke aplikasi chat!

---

> *"Bukan sekadar kompresor, FitMedia adalah mesin kepatuhan ukuran file Anda."*

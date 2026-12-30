# Lego Indiana Jones (Android Port: ARM64 + ARMv7)

Port khusus **LEGO Indiana Jones: The Original Adventures** & **LEGO Indiana Jones 2: The Adventure Continues (PSP)** berbasis **Jetpack Compose + Material 3 + Libretro (`PPSSPP`)** dengan antarmuka **Petualangan Kuil Emas** (*Golden Temple Expedition*) yang otomatis menyesuaikan performa untuk **semua kelas perangkat**:
- **Di bawah Advan X1 (LOW — Entry-level / 32-bit / RAM ≤ 4 GB):** 1x PSP, Auto Frameskip, Skip Effects, Lazy Textures, Software Skinning, dan fallback OpenGL ES 2.0.
- **Setara Advan X1 (MID — Helio G100 / Mali-G57):** 1x PSP Buffered lancar (opsi 2x HD tersedia), Lazy Textures, Matikan Efek Berat, dan pembacaan ISO cepat bebas FUSE.
- **Di atas Advan X1 (HIGH — Flagship Snapdragon / Dimensity):** 2x–3x HD, Cache ISO di RAM, tekstur halus, dan dukungan 16 KB page-size (Android 15/16).

## Fitur Utama
- **Kunci Khusus LEGO Indiana Jones 1 & 2** — Memvalidasi header asli `UMD_DATA.BIN` / `PARAM.SFO` di file `.iso`, `.cso`, `.pbp`, maupun `.chd` (**`ULUS-10365` / `ULES-01086`** untuk IJ1 dan **`ULUS-10487` / `ULES-01370`** untuk IJ2) serta otomatis memblokir game lain.
- **FPS Sistem 30 FPS Asli (Lock 1.00×)** — Framerate asli **LEGO Indiana Jones 1 & 2 PSP (29.970 FPS)** terkunci berbasis sampel audio PCM agar pergerakan selalu normal (tidak terasa 2×) dengan toleransi vsync yang rapi di layar 60 Hz.
- **Audio Nol Delay & Anti-Gremesek** — Pipeline AAudio `LOW_LATENCY` dengan mode `EXCLUSIVE` (fallback `SHARED`), buffer awal ketat **`2 × framesPerBurst`**, resampler **4-point Hermite DRC** tanpa drop sampel maupun lompatan fase, **soft-limiter** anti-clipping, **Error Callback** pemulihan otomatis headset/Bluetooth, **self-healing XRun tuner** dua arah, serta kontrol live **Nol Delay / Seimbang / Anti-Gremesek**, **Volume Master**, dan **Mute** di tab Grafik maupun menu jeda in-game.
- **Kontrol Sentuh Kuil Emas & Gamepad Lengkap** — Overlay *frosted-glass* emas-perunggu transparan, D-Pad 8 arah, trigger `L`/`R`, deteksi Bluetooth/USB Gamepad real-time, Live Gamepad Tester (termasuk bar L2/R2 & radar analog), slider transparansi/ukuran, dan fitur reset.
- **Custom Driver & Save Data Manager** — Info kompatibilitas GPU, pengelolaan save data `ULUS-10365` / `ULES-01086` / `ULUS-10487` / `ULES-01370`, 5 slot Save State + Auto-Save/Auto-Load, dan profil otomatis per perangkat.

## Hasil Build GitHub Actions (Pilih Sesuai HP)
Workflow **Build Lego Indiana Jones APK** berjalan otomatis saat push ke `main`/`master` dan menghasilkan 3 artifact:
1. **`Lego Indiana Jones (arm64-v8a)`** — Paling ringan untuk Advan X1 dan HP modern 64-bit.
2. **`Lego Indiana Jones (armeabi-v7a)`** — Paling ringan untuk HP lama / 32-bit.
3. **`Lego Indiana Jones (Universal)`** — Fallback untuk semua perangkat jika ragu memilih ABI.

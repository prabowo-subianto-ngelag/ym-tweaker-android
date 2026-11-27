# YM Tweaker Retro

Aplikasi Android (Kotlin + Jetpack Compose) bertema retro Yahoo! Messenger untuk menyimpan dan mengelola *tweak preset*. Akun pengguna dan data preset disimpan lewat Supabase.

> Catatan: aplikasi ini hanya mengelola preset konfigurasi. Belum ada koneksi ke protokol Yahoo! Messenger yang asli.

## Fitur

- **Autentikasi** — daftar, masuk, dan keluar dengan email + password lewat Supabase Auth.
- **Kelola preset** — daftar preset milik sendiri, tambah baru, dan hapus.
- **Isi preset** — nama, deskripsi, sakelar konfigurasi, dan flag publik.
- **Sakelar konfigurasi**
  - Hapus Iklan (`removeAds`)
  - Multi Akun (`multiAccount`)
  - Tab Chat (`tabChat`)
  - Nonaktif Animasi Login (`disableAnimation`)
- Tampilan Compose dengan tema ungu retro dan layar splash.

## Tech stack

- Android `minSdk 24`, `targetSdk`/`compileSdk 34`
- Kotlin 1.9.24, Jetpack Compose BOM 2024.06.00
- Supabase `auth-kt` & `postgrest-kt` 2.6.0
- Ktor client OkHttp, kotlinx.serialization, coroutines Android

## Struktur proyek

```
app/src/main/java/com/ymtweaker/retro/
├── MainActivity.kt    # UI: splash, login, dashboard, form preset
├── SupabaseClient.kt  # Inisialisasi klien Supabase (URL & key)
├── SupabaseRepo.kt    # Auth + operasi preset
└── Models.kt          # TweakConfig, TweakPreset, NewTweakPreset

supabase/
├── README.md
└── migrations/        # Skema tabel + RLS
```

## Setup Supabase

1. Buat proyek di [Supabase](https://supabase.com/dashboard).
2. Buka **SQL Editor**, jalankan isi file
   `supabase/migrations/20261128000000_init_tweak_presets.sql`.
3. Di **Settings → API Keys**, salin **Project URL** dan **Publishable key**
   (anon/public), lalu isi di `app/src/main/java/com/ymtweaker/retro/SupabaseClient.kt`:

```kotlin
const val SUPABASE_URL = "https://xxxxxxxx.supabase.co"
const val SUPABASE_ANON_KEY = "eyJ..."
```

4. Pastikan **Row Level Security (RLS)** tetap aktif — policy di migrasi membatasi
   tiap user hanya pada preset miliknya sendiri.

## Build

- **GitHub Actions** — workflow `Build APK` berjalan otomatis setiap push ke `main`;
  artefak APK bernama `YMTweaker-apk`.
- **Lokal** — `gradle :app:assembleRelease` (wrapper Gradle belum disertakan).

## Keamanan

- Kunci yang dipakai di aplikasi adalah **publishable/anon key**. Jangan pernah
  memasukkan **secret key** / `service_role` ke dalam aplikasi.
- Publishable key memang ikut ter-compile ke APK; perlindungan data bergantung pada RLS.

## Status

- URL dan anon key masih berupa placeholder dan harus diganti sebelum aplikasi dipakai.

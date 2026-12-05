# mobile-mechanic-utilization

Aplikasi Android pendamping dashboard utilisasi mekanik bengkel Volvo (PT Indo Truck Utama). Aplikasi ini **hanya menampilkan** data: KPI utilisasi, hasil analisis K-Means, profil cluster, rekomendasi kapasitas, dan anomali data. Semua aksi tulis (impor Excel, menjalankan K-Means, edit VST, ubah asumsi kontrak) tetap dilakukan di panel web.

## Status

Tahap rancangan. Proyek masih berisi template Android Studio; pengerjaan mengikuti tahapan M1–M5 di PRD.

## Dokumen acuan

| Dokumen | Isi |
|---|---|
| [docs/PRD-mobile.md](docs/PRD-mobile.md) | PRD lengkap: struktur package, alur layar, wireframe, kontrak data, tahapan, acceptance criteria |

Sisi server: repo `mechanic-utilization` (Laravel 13 + Filament 5), API read-only `/api/v1` dengan token Sanctum. Kontrak endpoint ada di `docs/features/FEAT-11-mobile-api.md` pada repo tersebut.

## Stack

Java 17, AGP 8.1.4, minSdk 24, compileSdk 34. AppCompat + Material + ConstraintLayout, ViewModel + LiveData, Retrofit 2.9 + Gson 2.10.1 (Java Record). Pengujian: JUnit 4 dan Espresso.

## Menjalankan

1. Jalankan server Laravel dari repo web:
   ```
   php artisan serve --host=0.0.0.0 --port=8000
   ```
2. Atur `BASE_URL` di `app/build.gradle.kts`:
   - Emulator: `http://10.0.2.2:8000/`
   - HP fisik pada Wi-Fi yang sama: `http://<IP-laptop>:8000/`
3. Jalankan aplikasi, lalu masuk dengan akun panel web.

Selama pengembangan aplikasi memakai HTTP biasa (`usesCleartextTraffic`), karena `php artisan serve` tidak melayani HTTPS.

## Struktur

```
app/src/main/java/com/adrnhvis/mechanicutilization/
├── model/      request + response (Java Record)
├── network/    ApiClient, ApiService, AuthInterceptor
├── repository/ Auth, Dashboard, Run, Anomaly
├── util/       TokenManager, Formatter, Result
└── ui/         login, dashboard, runs, anomaly (Activity + ViewModel + Adapter)
```

Rinciannya di PRD §2.

# mobile-mechanic-utilization

Aplikasi Android pendamping dashboard utilisasi mekanik bengkel Volvo (PT Indo Truck Utama). Aplikasi ini **hanya menampilkan** data: KPI utilisasi, hasil analisis K-Means, profil cluster, rekomendasi kapasitas, dan anomali data. Semua aksi tulis (impor Excel, menjalankan K-Means, edit VST, ubah asumsi kontrak) tetap dilakukan di panel web.

## Status

M1–M5 selesai dan sudah di-merge ke `main`:

| Tahap | Isi |
|---|---|
| M1 | Fondasi: struktur paket, Retrofit + Gson, `TokenManager`, `Formatter`, state layar |
| M2 | Login, sesi `/me`, logout, penanganan 401/422/429 |
| M3 | Dashboard: KPI, status MO, per shift, per mekanik, pilih periode, tarik untuk segarkan |
| M4 | Riwayat run dan Detail Run: skor per k, profil cluster, rekomendasi kapasitas, disclaimer |
| M5 | Anomali: filter severity/kode, paginasi; state loading/kosong/error di semua layar; rotasi aman |

Sisa pekerjaan dan hasil audit ada di [docs/PRD-mobile.md](docs/PRD-mobile.md) §7 dan [docs/catatan-data-run.md](docs/catatan-data-run.md).

## Dokumen acuan

| Dokumen | Isi |
|---|---|
| [docs/PRD-mobile.md](docs/PRD-mobile.md) | PRD lengkap: struktur package, alur layar, wireframe, kontrak data, tahapan, acceptance criteria |
| [docs/catatan-data-run.md](docs/catatan-data-run.md) | Catatan investigasi riwayat run pada basis data server |

Sisi server: repo `mechanic-utilization` (Laravel 13 + Filament 5), API read-only `/api/v1` dengan token Sanctum. Kontrak endpoint ada di `docs/features/FEAT-11-mobile-api.md` pada repo tersebut.

## Stack

Java 17, AGP 8.7.3, Gradle 8.9, minSdk 24, compileSdk 35 (targetSdk 34). AppCompat + Material + ConstraintLayout, ViewModel + LiveData, Retrofit 2.9 + Gson 2.10.1 (Java Record). Pengujian: JUnit 4 dan Espresso.

## Menjalankan

1. Jalankan server Laravel dari repo web:
   ```
   php artisan serve --host=0.0.0.0 --port=8000
   ```
2. `BASE_URL` di `app/build.gradle.kts` sudah menunjuk emulator:
   - Emulator: `http://10.0.2.2:8000/`
   - HP fisik pada Wi-Fi yang sama: ubah ke `http://<IP-laptop>:8000/`
3. Jalankan aplikasi, lalu masuk dengan akun panel web.

Selama pengembangan aplikasi memakai HTTP biasa (`usesCleartextTraffic`), karena `php artisan serve` tidak melayani HTTPS.

## Pengujian

```
# Unit test (JVM)
gradlew.bat testDebugUnitTest

# Lint
gradlew.bat lintDebug
```

Unit test mencakup deserialisasi JSON, repository terhadap `MockWebServer`, ViewModel (termasuk rotasi dan paginasi), `Formatter`, `TokenManager`, dan `AuthInterceptor`.

Instrumentation test (`LoginFlowTest`) butuh server Laravel yang menyala dan kredensial uji:

```
gradlew.bat connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.soh_email=<email> -Pandroid.testInstrumentationRunnerArguments.soh_password=<password>
```

### Uji di emulator

1. Nyalakan AVD, lalu pasang APK debug:
   ```
   gradlew.bat installDebug
   ```
2. Periksa Manual:
   - state loading, kosong, dan error + tombol **Coba lagi** di setiap layar;
   - tarik untuk segarkan di Dashboard, Riwayat Run, dan Anomali;
   - rotasi layar tidak memanggil server ulang dan filter Anomali tetap sinkron;
   - angka Dashboard dan Detail Run sama dengan panel web.

Catatan: dengan AGP 8.7.3, `connectedDebugAndroidTest` dapat berjalan langsung pada emulator API 36.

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

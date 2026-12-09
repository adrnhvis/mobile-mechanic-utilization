# PRD Aplikasi Mobile — Mechanic Utilization (Android)

| Item | Isi |
|---|---|
| Produk | Aplikasi Android pendamping dashboard utilisasi mekanik bengkel Volvo (PT Indo Truck Utama) |
| Repo | `https://github.com/adrnhvis/mobile-mechanic-utilization` |
| Package | `com.adrnhvis.mechanicutilization` |
| Sisi server | Laravel 13, API `/api/v1` (FEAT-11, repo `mechanic-utilization`, `docs/features/FEAT-11-mobile-api.md`) |
| Lokasi proyek | `C:\Users\User\AndroidStudioProjects\MechanicUtilization` |
| Status | Rancangan, acuan pengerjaan. Proyek masih berisi template Android Studio (lihat §0). |
| Tanggal | 2026-12-05 |

---

## 0. Kondisi proyek saat ini (2026-12-05)

Proyek dibuat dari template **Empty Views Activity** Android Studio, bahasa Java, build script **Gradle Kotlin DSL** (`build.gradle.kts`).

| Item | Nilai sekarang | Target PRD | Tindakan |
|---|---|---|---|
| AGP | 8.1.4 | >= 8.x | Cukup untuk Java Record. |
| Gradle wrapper | 8.0 | — | Tetap. |
| `compileSdk` / `targetSdk` | 34 / 34 | 34 | Tetap. |
| `minSdk` | 24 | 24 | Sesuai; Record aman tanpa desugaring tambahan. |
| `compileOptions` | **Java 1.8** | **Java 17** | **Harus diubah ke `VERSION_17`.** Java Record tidak bisa dikompilasi di 1.8. |
| material | **1.14.0** | 1.13.0 | Turunkan ke 1.13.0 sesuai daftar dependensi. material 1.14 umumnya menuntut `compileSdk` di atas 34; bila sync Gradle gagal, ini penyebabnya. |
| appcompat, constraintlayout, junit, espresso | sudah sesuai | — | Tetap. |
| lifecycle, retrofit, converter-gson, gson | belum ada | §6.1 | Tambahkan di M1. |
| Manifest | belum ada `INTERNET` dan `usesCleartextTraffic` | §6.2 | Tambahkan di M1. |
| Activity | `MainActivity` (template) | `ui/login/LoginActivity` sebagai launcher | Di M1: `MainActivity` dihapus, digantikan struktur §2.2. |
| Package | `com.adrnhvis.mechanicutilization` | sama | Sesuai. |
| Git | branch `main`, remote `origin` ke `adrnhvis/mobile-mechanic-utilization` | — | Sudah diinisialisasi. |

Karena memakai Kotlin DSL, sintaks dependensi memakai tanda kurung: `implementation("...")`, bukan `implementation '...'`.

---

## 1. Tujuan dan batasan

### 1.1 Masalah
Pimpinan bengkel (SOH) ingin melihat utilisasi mekanik, status MO, anomali data, dan rekomendasi kapasitas hasil K-Means **dari ponsel**, tanpa membuka panel web di laptop.

### 1.2 Yang dikerjakan
Aplikasi **hanya baca** dengan 5 layar: Login, Dashboard, Riwayat Run, Detail Run, Anomali.

### 1.3 Yang tidak dikerjakan
| Tidak ada di mobile | Alasan |
|---|---|
| Impor Excel | Berkas besar, diproses antrean worker; tetap di web. |
| Menjalankan / jalankan ulang K-Means | Butuh antrean + Python di server; tetap di web. |
| Edit VST manual, ubah asumsi kontrak | Harus tercatat di audit (activitylog) lewat panel web. |
| Registrasi, multi-role | Satu pengguna (SOH), akun dibuat lewat `php artisan soh:create-user`. |
| Notifikasi push, mode offline, grafik | Di luar cakupan tahap ini (lihat §10). |

### 1.4 Pembagian peran AI (wajib dipahami, sama dengan PRD web §1.2)
K-Means **hanya mengelompokkan hari** berdasarkan beban kerja. Jumlah mekanik yang dibutuhkan dihitung oleh **rumus kapasitas** dari rata-rata cluster, bukan oleh AI, dan bukan prediksi. Karena itu field `disclaimer` dari `GET /clustering-runs/{id}` **wajib ditampilkan** di layar Detail Run.

---

## 2. Struktur proyek

### 2.1 Penilaian struktur yang diusulkan

Usulan awal sudah memakai pola yang benar (model → network → repository → viewModel → activity). Beberapa bagian disesuaikan supaya mudah dibaca dan file yang saling berhubungan letaknya berdekatan.

| Usulan | Disesuaikan menjadi | Alasan |
|---|---|---|
| `/model` berisi model, list respon, respon, loginrequest, loginrespon | `model/request/` dan `model/response/` | API punya 3 bentuk balasan: `{data: ...}`, `{data, links, meta}` (berhalaman), dan objek langsung (login). Dipisah supaya jelas mana "pembungkus" dan mana isi. |
| `/network` api client, api service | **Tetap**: `ApiClient`, `ApiService` | Sudah tepat. Ditambah `AuthInterceptor` di sini karena bagian dari jaringan. |
| `/repository` satu file | Satu repository per domain: `AuthRepository`, `DashboardRepository`, `RunRepository`, `AnomalyRepository` | Satu kelas berisi semua endpoint cepat membengkak. |
| `/utils` token manager | `util/` berisi `TokenManager`, `Formatter`, `Result` | API mengirim angka mentah (menit, basis point, rupiah), jadi perlu satu tempat pemformatan. `Result` untuk status loading/sukses/error. |
| `/viewModel` semua ViewModel | Dipindah ke folder per layar di `ui/` | Activity, ViewModel, dan Adapter satu layar dibuka bersamaan; lebih mudah kalau satu folder. |
| `adabter` di root | `ui/<layar>/...Adapter` | Ejaan `adapter`; adapter adalah bagian tampilan. |
| `login activity`, `main activity` di root | `ui/login/LoginActivity`, `ui/dashboard/DashboardActivity` | `MainActivity` diganti nama yang menjelaskan isinya: Dashboard. |
| `create-namafile-activity` | Konvensi nama di §2.3 | — |

### 2.2 Struktur final

```
app/src/main/java/com/adrnhvis/mechanicutilization/
├── App.java                          ← Application: inisialisasi TokenManager & ApiClient
│
├── model/
│   ├── request/
│   │   └── LoginRequest.java         ← email, password, device_name
│   └── response/
│       ├── EnumValue.java            ← {value, label} untuk semua enum
│       ├── Wrapped.java              ← pembungkus {data: T}
│       ├── Paged.java                ← pembungkus {data: List<T>, links, meta}
│       ├── LoginResponse.java        ← token, token_type, expires_at, user
│       ├── UserInfo.java
│       ├── DashboardMetrics.java     ← + record dalam: Period, ShiftStat, MechanicStat, Breakdown
│       ├── RunSummary.java
│       ├── RunDetail.java            ← + record dalam: KScore, ClusterProfile, Recommendation
│       └── AnomalyItem.java
│
├── network/
│   ├── ApiClient.java                ← Retrofit singleton, OkHttp, base URL
│   ├── ApiService.java               ← interface 9 endpoint
│   └── AuthInterceptor.java          ← sisipkan "Authorization: Bearer", tangkap 401
│
├── repository/
│   ├── AuthRepository.java
│   ├── DashboardRepository.java
│   ├── RunRepository.java
│   └── AnomalyRepository.java
│
├── util/
│   ├── TokenManager.java             ← simpan / baca / hapus token + expires_at
│   ├── Formatter.java                ← menit→jam, bp→persen, rupiah, null→"-"
│   └── Result.java                   ← Loading / Success<T> / Error
│
└── ui/
    ├── login/
    │   ├── LoginActivity.java
    │   └── LoginViewModel.java
    ├── dashboard/
    │   ├── DashboardActivity.java    ← layar utama setelah login
    │   ├── DashboardViewModel.java
    │   └── MechanicAdapter.java
    ├── runs/
    │   ├── RunListActivity.java
    │   ├── RunListViewModel.java
    │   ├── RunAdapter.java
    │   ├── RunDetailActivity.java
    │   ├── RunDetailViewModel.java
    │   ├── ProfileAdapter.java
    │   └── RecommendationAdapter.java
    └── anomaly/
        ├── AnomalyActivity.java
        ├── AnomalyViewModel.java
        └── AnomalyAdapter.java

app/src/main/res/
├── layout/
│   ├── activity_login.xml
│   ├── activity_dashboard.xml
│   ├── activity_run_list.xml
│   ├── activity_run_detail.xml
│   ├── activity_anomaly.xml
│   ├── item_mechanic.xml
│   ├── item_run.xml
│   ├── item_cluster_profile.xml
│   ├── item_recommendation.xml
│   ├── item_anomaly.xml
│   └── view_state.xml                ← include: loading / kosong / error + tombol Coba lagi
├── menu/menu_dashboard.xml           ← Riwayat Run, Anomali, Logout
├── values/strings.xml, colors.xml, themes.xml
└── xml/network_security_config.xml   ← opsional, lihat §6.3
```

### 2.3 Konvensi nama
| Jenis | Pola | Contoh |
|---|---|---|
| Activity | `<Layar>Activity` | `RunDetailActivity` |
| ViewModel | `<Layar>ViewModel` | `RunDetailViewModel` |
| Adapter | `<Item>Adapter` | `AnomalyAdapter` |
| Layout layar | `activity_<layar>.xml` | `activity_run_detail.xml` |
| Layout baris | `item_<item>.xml` | `item_anomaly.xml` |
| Id view | `<jenis>_<arti>` camelCase-free | `tv_utilization`, `rv_runs`, `btn_login` |
| Record respons | nama benda tunggal | `RunSummary`, bukan `RunSummaryResponse` |

### 2.4 Aliran data satu layar

```
Activity ──observe──> ViewModel ──panggil──> Repository ──> ApiService (Retrofit)
   ^                     │                                       │
   └── LiveData<Result<T>> ◄────────── Callback onResponse/onFailure
```
- Activity **tidak** memanggil Retrofit langsung.
- ViewModel menyimpan hasil terakhir, sehingga rotasi layar tidak memanggil API lagi.
- Repository mengubah `Response<T>` menjadi `Result.Success` / `Result.Error(pesan)`.

---

## 3. Alur tampilan

### 3.1 Peta navigasi

```
                ┌──────────────────┐
  buka app ───> │  LoginActivity   │
                └────────┬─────────┘
       token tersimpan & │ belum kedaluwarsa → GET /me OK
       atau login sukses │
                         v
                ┌──────────────────┐   menu ⋮
                │ DashboardActivity│────────────┬─────────────────┐
                │   (layar utama)  │            │                 │
                └──────────────────┘            v                 v
                         ^             ┌────────────────┐ ┌────────────────┐
                         │  back       │ RunListActivity│ │ AnomalyActivity│
                         └─────────────┤                │ │                │
                                       └───────┬────────┘ └────────────────┘
                                         klik  │ baris
                                               v
                                       ┌─────────────────┐
                                       │RunDetailActivity│
                                       └─────────────────┘

   Dari layar mana pun: balasan 401  ──> hapus token ──> LoginActivity (back stack dibersihkan)
   Menu Logout di Dashboard        ──> POST /auth/logout ──> hapus token ──> LoginActivity
```

### 3.2 Aturan navigasi
1. Tidak ada splash screen. `LoginActivity` adalah launcher; di `onCreate` ia memeriksa `TokenManager`.
   - Token ada dan `expires_at` belum lewat → panggil `GET /me`. Sukses → buka Dashboard dan `finish()`. 401 → hapus token, tampilkan form.
   - Token tidak ada → tampilkan form.
2. Ke Login selalu dengan `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK`, supaya tombol back tidak kembali ke layar berisi data.
3. 401 ditangani **sekali** di `AuthInterceptor` (hapus token + kirim sinyal ke `App`), bukan di setiap Activity.
4. `RunDetailActivity` menerima `run_id` lewat `Intent` extra.
5. Dashboard adalah akar; back di Dashboard menutup aplikasi.

---

## 4. Rincian layar

Setiap layar yang memuat data memakai `view_state.xml` dengan empat keadaan:

| Keadaan | Tampilan |
|---|---|
| Loading | `CircularProgressIndicator` di tengah |
| Sukses | isi layar |
| Kosong | ikon + teks, mis. "Belum ada run K-Means" |
| Error | pesan + tombol **Coba lagi** |

### 4.1 Login — `activity_login.xml`
**Endpoint:** `POST /api/v1/auth/token`

```
┌──────────────────────────────┐
│                              │
│      Mechanic Utilization    │
│      PT Indo Truck Utama     │
│                              │
│  ┌────────────────────────┐  │
│  │ Email                  │  │
│  └────────────────────────┘  │
│  ┌────────────────────────┐  │
│  │ Kata sandi         👁  │  │
│  └────────────────────────┘  │
│  Email atau kata sandi salah.│ ← error 422 (merah)
│                              │
│  [        MASUK         ]    │
│                              │
└──────────────────────────────┘
```
- Komponen: `TextInputLayout` + `TextInputEditText` (password memakai `endIconMode="password_toggle"`), `MaterialButton`.
- `device_name` diisi otomatis dengan `Build.MODEL`.
- Tombol nonaktif dan menampilkan progress selama request berjalan.
- 422 → pesan dari `errors.email[0]` di bawah field.
- 429 → "Terlalu banyak percobaan. Coba lagi dalam 1 menit."
- Gagal jaringan → "Tidak dapat terhubung ke server."

### 4.2 Dashboard — `activity_dashboard.xml`
**Endpoint:** `GET /api/v1/dashboard?year={y}&month={m}` (`month` kosong = satu tahun penuh)

```
┌──────────────────────────────┐
│ Dashboard                  ⋮ │ ← menu: Riwayat Run, Anomali, Logout
├──────────────────────────────┤
│ [2026 ▾]  [November ▾]       │ ← Tahun + Bulan ("Semua" = setahun)
│ November 2026 · 30 hari      │ ← period.label, days
├──────────────────────────────┤
│ ┌──────────┐ ┌──────────┐    │
│ │Utilisasi │ │Efisiensi │    │
│ │  70,0%   │ │  87,5%   │    │
│ └──────────┘ └──────────┘    │
│ ┌──────────┐ ┌──────────┐    │
│ │Jam Idle  │ │Nilai     │    │
│ │ 604,8 jam│ │Rp 198 jt │    │
│ └──────────┘ └──────────┘    │
├──────────────────────────────┤
│ Status MO                    │
│ Selesai 42 · Pending 7       │
│ Tunggu part 3 · Pindah 2 ... │ ← mo_pending_breakdown
├──────────────────────────────┤
│ Per Shift                    │
│ Shift   Billed  Rekam  Util  │
│ Pagi    672 j   504 j  75%   │
│ Sore    ...                  │
│ Malam   ...                  │
├──────────────────────────────┤
│ Per Mekanik                  │
│ MP  Mekanik P   72,0%  86,0% │ ← RecyclerView item_mechanic
│ AR  ...                      │
├──────────────────────────────┤
│ ⚠ 3 anomali pada periode ini │ ← dari anomaly_counts, klik → Anomali
└──────────────────────────────┘
```
- Akar layout: `SwipeRefreshLayout` → `NestedScrollView` → `LinearLayout` vertikal.
- Kartu KPI: `MaterialCardView` dalam `GridLayout` 2 kolom.
- Pilih tahun/bulan: `MaterialAutoCompleteTextView` (exposed dropdown). Mengubah salah satunya langsung memuat ulang.
- Bawaan saat dibuka: tahun dan bulan berjalan.
- Tarik ke bawah = muat ulang periode yang sama.
- Daftar mekanik memakai `RecyclerView` dengan `nestedScrollingEnabled="false"`.

**Field yang ditampilkan:**

| Kartu / baris | Field API | Format |
|---|---|---|
| Utilisasi | `utilization_bp` | persen |
| Efisiensi | `efficiency_bp` | persen |
| Jam idle | `idle_minutes` | jam |
| Nilai tercatat | `value_recorded_rupiah` | rupiah |
| Billed / Recorded | `billed_minutes`, `recorded_minutes` | jam |
| Status MO | `mo_done`, `mo_pending`, `mo_pending_breakdown.{waiting_part, move_job, hand_over, no_keyword}` | angka |
| Per shift | `per_shift.{morning, evening, overnight}.{billed, recorded, utilization_bp}` | jam, persen |
| Per mekanik | `per_mechanic[].{code, name, utilization_bp, efficiency_bp, recorded_minutes}` | persen, jam |
| Banner anomali | jumlah nilai `anomaly_counts` | angka |

Label shift: `morning` → Pagi (S1), `evening` → Sore (S2), `overnight` → Malam (S3). Ini satu-satunya terjemahan yang dibuat di Android, karena kunci `per_shift` berupa string polos, bukan `EnumValue`.

### 4.3 Riwayat Run — `activity_run_list.xml`
**Endpoint:** `GET /api/v1/clustering-runs?page={n}` (20 per halaman)

```
┌──────────────────────────────┐
│ ← Riwayat Analisis K-Means   │
├──────────────────────────────┤
│ Run #7            [Selesai]  │ ← chip hijau
│ 1 Sep – 30 Nov 2026          │
│ 85 hari · k=2 · sil 0,383    │
├──────────────────────────────┤
│ Run #5            [Selesai]  │
│ ⚠ Struktur lemah             │ ← quality_flag = "weak"
├──────────────────────────────┤
│ Run #4            [Gagal]    │ ← chip merah, error.message
├──────────────────────────────┤
│        memuat ...            │ ← halaman berikutnya
└──────────────────────────────┘
```
- `RecyclerView` + `item_run.xml` (`MaterialCardView`, `Chip`).
- Warna chip dari `status.value`: completed hijau, failed merah, queued/running abu-abu.
- Paginasi: saat baris terakhir terlihat dan `meta.current_page < meta.last_page`, muat halaman berikutnya.
- Kosong → "Belum ada run K-Means. Jalankan dari panel web."

### 4.4 Detail Run — `activity_run_detail.xml`
**Endpoint:** `GET /api/v1/clustering-runs/{id}`

```
┌──────────────────────────────┐
│ ← Run #6                     │
├──────────────────────────────┤
│ ℹ Estimasi deskriptif dari   │ ← disclaimer (WAJIB, selalu di atas)
│   pola historis. K-Means ... │
├──────────────────────────────┤
│ ⚠ Struktur cluster lemah     │ ← hanya jika quality_flag = "weak"
├──────────────────────────────┤
│ Ringkasan                    │
│ Rentang  1 Sep – 30 Nov 2026 │
│ Unit     Harian  · n 85      │
│ k=2 · silhouette 0,383       │
├──────────────────────────────┤
│ Skor per k                   │
│ k   Silhouette   Inertia     │
│ 2   0,383 ✓      221,4       │
│ 3   0,301        180,2       │
├──────────────────────────────┤
│ Profil Cluster               │
│ ┌ Normal ── 51 hari (60%) ─┐ │ ← item_cluster_profile
│ │ vst_demand_minutes: 1820 │ │
│ │ Tersensor 12,5%          │ │
│ └──────────────────────────┘ │
├──────────────────────────────┤
│ Rekomendasi Kapasitas        │
│ ┌ Puncak ──────────────────┐ │ ← item_recommendation
│ │ Kebutuhan 60,0 jam/hari  │ │
│ │ Kapasitas 19,2 jam/mek   │ │
│ │ Mekanik/hari 4 · /shift 2│ │
│ │ Kontrak 2                │ │
│ │ Sesuai kontrak           │ │ ← gap_text, warna dari gap_color
│ └──────────────────────────┘ │
└──────────────────────────────┘
```
- Run `failed`: hanya ringkasan + kartu merah berisi `run.error.message`; section lain disembunyikan (API mengirim `profiles` dan `recommendations` kosong).
- Run `queued` / `running`: pesan "Run masih diproses" + tombol muat ulang.
- `gap_color` → warna: `danger` merah, `success` hijau, `gray` abu-abu.
- `vst_default_warning = true` → baris peringatan "VST dari default di atas 30%".
- Data per hari (`/clustering-runs/{id}/results`) **tidak** ditampilkan di tahap ini; endpoint disiapkan untuk grafik scatter nanti (§10).

### 4.5 Anomali — `activity_anomaly.xml`
**Endpoint:** `GET /api/v1/anomalies?severity=&code=&page=` (50 per halaman)

```
┌──────────────────────────────┐
│ ← Anomali Data               │
├──────────────────────────────┤
│ (Semua)(Error)(Peringatan)   │ ← ChipGroup severity, singleSelection
│ [Semua kode ▾]               │ ← dropdown kode
├──────────────────────────────┤
│ ● Shift Tidak Dikenal  Error │ ← code.label, severity.label
│   Sheet 07 · baris 170       │
│   7 Nov 2026                 │
│   Nilai shift "S4" tidak ... │ ← message
├──────────────────────────────┤
│ ● Jam Tanpa MO   Peringatan  │
│   ...                        │
└──────────────────────────────┘
```
- Mengganti filter mengosongkan daftar dan memuat ulang dari halaman 1.
- Pilihan dropdown kode ditulis tetap di `strings.xml` (7 kode: `HEADER_NOT_FOUND`, `UNKNOWN_SHIFT`, `UNKNOWN_MECHANIC`, `MISSING_START_OR_FINISH`, `NEGATIVE_DURATION`, `HOURS_WITHOUT_MO`, `EXCEEDS_MAX_SHIFT_HOURS`), tetapi **label baris** selalu dari `code.label` API.
- Kosong → "Tidak ada anomali. Data bersih." (hijau).

---

## 5. Kontrak data

### 5.1 Endpoint yang dipakai

| Endpoint | Layar | Method `ApiService` |
|---|---|---|
| `POST /api/v1/auth/token` | Login | `login(LoginRequest)` |
| `POST /api/v1/auth/logout` | Dashboard (menu) | `logout()` |
| `GET /api/v1/me` | Login (cek token saat buka) | `me()` |
| `GET /api/v1/dashboard` | Dashboard | `dashboard(int year, Integer month)` |
| `GET /api/v1/clustering-runs` | Riwayat Run | `runs(int page)` |
| `GET /api/v1/clustering-runs/{id}` | Detail Run | `run(int id)` |
| `GET /api/v1/clustering-runs/{id}/results` | — (cadangan grafik) | `runResults(int id, int page)` |
| `GET /api/v1/anomalies` | Anomali | `anomalies(String severity, String code, int page)` |
| `GET /api/v1/settings` | Dashboard (opsional: tampilkan target utilisasi) | `settings()` |

### 5.2 Record utama

```java
public record EnumValue(String value, String label) {}

public record Wrapped<T>(T data) {}

public record Paged<T>(List<T> data, Meta meta) {
    public record Meta(
        @SerializedName("current_page") int currentPage,
        @SerializedName("last_page") int lastPage,
        int total) {}
}

public record LoginRequest(
    String email, String password,
    @SerializedName("device_name") String deviceName) {}

public record LoginResponse(
    String token,
    @SerializedName("token_type") String tokenType,
    @SerializedName("expires_at") String expiresAt,
    UserInfo user) {}

public record UserInfo(int id, String name, String email) {}

public record RunSummary(
    int id, EnumValue status, EnumValue unit,
    @SerializedName("date_from") String dateFrom,
    @SerializedName("date_to") String dateTo,
    @SerializedName("n_points") Integer nPoints,
    @SerializedName("selected_k") Integer selectedK,
    Double silhouette,
    @SerializedName("quality_flag") String qualityFlag,
    RunError error) {
    public record RunError(String code, String message) {}
}

public record AnomalyItem(
    int id, EnumValue code, EnumValue severity,
    @SerializedName("sheet_name") String sheetName,
    @SerializedName("excel_row") Integer excelRow,
    @SerializedName("work_date") String workDate,
    String message) {}
```

`DashboardMetrics` dan `RunDetail` ditulis dengan pola yang sama dan **hanya memuat field yang ditampilkan** (§4.2, §4.4). Gson mengabaikan field JSON yang tidak dideklarasikan, sehingga record tidak perlu memuat ke-34 kunci dashboard.

### 5.3 Aturan tipe
- Angka yang bisa `null` (`n_points`, `silhouette`, `selected_k`, `efficiency_bp`, dsb.) dideklarasikan **`Integer` / `Double`**, bukan `int` / `double`, agar Gson tidak gagal pada `null`.
- Tanggal diterima sebagai `String` (`yyyy-MM-dd` / ISO-8601) dan diubah di `Formatter`.
- `per_shift` dideklarasikan sebagai `Map<String, ShiftStat>`.
- Enum **tidak** dibuat ulang sebagai `enum` Java; cukup `EnumValue`. Logika memakai `.value()`, tampilan memakai `.label()`.

### 5.4 `Formatter`
| Masukan | Aturan | Contoh |
|---|---|---|
| menit | `menit / 60`, 1 desimal, koma, + " jam" | `36288` → `604,8 jam` |
| basis point | `bp / 100`, 1 desimal, + "%" | `7000` → `70,0%` |
| rupiah | `Rp` + pemisah titik | `198000000` → `Rp 198.000.000` |
| rupiah ringkas (kartu) | juta → "jt" | `Rp 198 jt` |
| silhouette | 3 desimal, koma | `0.3833` → `0,383` |
| tanggal | `d MMM yyyy`, locale `id-ID` | `2026-11-07` → `7 Nov 2026` |
| `null` | `-` | sama dengan `Format::DASH` di web |

Semua memakai `Locale("id", "ID")`.

---

## 6. Dependensi dan konfigurasi

### 6.1 Dependensi
Daftar yang sudah ditetapkan dipakai apa adanya:

```kotlin
// app/build.gradle.kts
android {
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { buildConfig = true }
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.8.0")
    implementation("com.google.android.material:material:1.14.0")
    implementation("androidx.constraintlayout:constraintlayout:2.2.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.11.1")
    implementation("androidx.lifecycle:lifecycle-livedata:2.11.1")
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.google.code.gson:gson:2.10.1")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
}
```

**Tambahan yang disarankan:**

```kotlin
implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
implementation("androidx.recyclerview:recyclerview:1.4.0")
implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.2.0")
testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
```

| Tambahan | Alasan |
|---|---|
| `logging-interceptor` | Melihat request/response di Logcat saat debug. OkHttp sudah ikut Retrofit, tetapi interceptor log tidak. |
| `security-crypto` | **Tidak lagi dipakai sejak M5.7.** `TokenManager` mengenkripsi token dengan AES-GCM dan kunci di Android Keystore (`auth_secure_v2`), menggantikan `EncryptedSharedPreferences` yang deprecated di security-crypto 1.1.0. Berkas lama `auth_secure` dihapus; pengguna masuk ulang satu kali setelah pembaruan. |
| `recyclerview` | Dipakai di 4 daftar. Sudah ikut lewat `material`, ditulis eksplisit agar versinya terkunci. |
| `swiperefreshlayout` | Tarik untuk muat ulang di Dashboard. |
| `mockwebserver` | Menguji `ApiService` + Gson + 401 tanpa server Laravel menyala. |
| MPAndroidChart (opsional, tidak dipasang dulu) | Hanya jika grafik ditambah (§10). |

> **Catatan upgrade M5.6:** AGP dinaikkan 8.1.4 → 8.7.3 dan Gradle wrapper 8.0 → 8.9; `compileSdk` 34 → 35. Versi di atas sudah disinkronkan dengan `app/build.gradle.kts`. Dengan AGP 8.7.3, `connectedDebugAndroidTest` dapat berjalan pada emulator API 36 (sebelumnya gagal di UTP).
>
> **Catatan M5.8:** `targetSdk` dinaikkan 34 → 35. Edge-to-edge Android 15 ditangani `InsetsHelper` (padding system bar pada root tiap Activity + ikon bar sesuai mode terang/malam). Diperiksa visual di emulator API 36 untuk Login, Dashboard, Riwayat Run, dan Detail Run.

### 6.2 `AndroidManifest.xml`
```xml
<uses-permission android:name="android.permission.INTERNET"/>

<application
    android:name=".App"
    android:usesCleartextTraffic="true"
    ...>
    <activity android:name=".ui.login.LoginActivity" android:exported="true">
        <intent-filter>
            <action android:name="android.intent.action.MAIN"/>
            <category android:name="android.intent.category.LAUNCHER"/>
        </intent-filter>
    </activity>
    <activity android:name=".ui.dashboard.DashboardActivity"/>
    <activity android:name=".ui.runs.RunListActivity" android:parentActivityName=".ui.dashboard.DashboardActivity"/>
    <activity android:name=".ui.runs.RunDetailActivity" android:parentActivityName=".ui.runs.RunListActivity"/>
    <activity android:name=".ui.anomaly.AnomalyActivity" android:parentActivityName=".ui.dashboard.DashboardActivity"/>
</application>
```

### 6.3 Catatan cleartext
`usesCleartextTraffic="true"` diperlukan karena `php artisan serve` melayani HTTP biasa. Ini **hanya untuk pengembangan dan demo**. Pilihan yang lebih sempit adalah `network_security_config.xml` yang mengizinkan HTTP hanya ke `10.0.2.2` dan IP laptop di jaringan lokal; dipakai bila ingin aplikasi tetap menolak HTTP ke host lain.

### 6.4 Base URL dan menjalankan server
| Perangkat | Base URL | Server |
|---|---|---|
| Emulator Android | `http://10.0.2.2:8000/` | `php artisan serve --host=0.0.0.0 --port=8000` |
| HP fisik (satu Wi-Fi) | `http://<IP-laptop>:8000/` | sama, firewall Windows mengizinkan port 8000 |

Base URL disimpan di `BuildConfig` (`buildConfigField("String", "BASE_URL", "\"http://10.0.2.2:8000/\"")` di `defaultConfig`, dengan `buildFeatures { buildConfig = true }` karena AGP 8 mematikannya secara bawaan), bukan ditulis langsung di `ApiClient`, agar mudah diganti per perangkat.

### 6.5 Lain-lain
- `minSdk` 24 atau lebih. Java Record membutuhkan AGP 8.x; di bawah API 24 perlu desugaring.
- `ApiClient`: timeout baca 30 detik, karena `/dashboard` setahun bisa lambat saat cache server masih kosong.

---

## 7. Tahapan pengerjaan

| Tahap | Isi | Selesai bila |
|---|---|---|
| M1 Fondasi | Proyek, dependensi, manifest, `ApiClient`, `ApiService`, `AuthInterceptor`, `TokenManager`, `Result`, semua record | Unit test record ter-deserialisasi lulus dengan MockWebServer |
| M2 Login | `LoginActivity` + ViewModel + `AuthRepository`, cek token saat buka | Login ke server lokal berhasil; buka ulang aplikasi langsung ke Dashboard |
| M3 Dashboard | Layout, pilih tahun/bulan, kartu KPI, per shift, per mekanik, swipe refresh, logout | Angka November 2026 sama dengan panel web |
| M4 Hasil Analisis | Riwayat Run berhalaman + Detail Run (disclaimer, skor k, profil, rekomendasi) | Run #6 tampil k=2, silhouette 0,383, rekomendasi sama dengan web |
| M5 Anomali + rapikan | Layar anomali + filter, state kosong/error di semua layar, uji Espresso | Semua AC §8 terpenuhi |

---

## 8. Acceptance criteria

| ID | Kriteria |
|---|---|
| AC-M-01 | Login benar menyimpan token terenkripsi dan membuka Dashboard. |
| AC-M-02 | Login salah menampilkan pesan di bawah field email; 429 menampilkan pesan tunggu. |
| AC-M-03 | Membuka aplikasi dengan token yang masih berlaku langsung ke Dashboard tanpa form login. |
| AC-M-04 | Balasan 401 dari endpoint mana pun menghapus token dan kembali ke Login; tombol back tidak kembali ke layar data. |
| AC-M-05 | Logout memanggil `/auth/logout`, menghapus token, dan kembali ke Login. |
| AC-M-06 | Angka utilisasi, efisiensi, idle, dan nilai tercatat di Dashboard sama dengan panel web untuk periode yang sama. |
| AC-M-07 | Mengganti tahun/bulan memuat ulang data; memilih "Semua" bulan menampilkan satu tahun. |
| AC-M-08 | Riwayat Run memuat halaman berikutnya saat digulir ke bawah. |
| AC-M-09 | Detail Run selalu menampilkan disclaimer; run `weak` menampilkan banner; run gagal hanya menampilkan pesan error. |
| AC-M-10 | Filter anomali per severity dan per kode mengubah isi daftar. |
| AC-M-11 | Setiap layar menampilkan state loading, kosong, dan error dengan tombol Coba lagi. |
| AC-M-12 | Memutar layar tidak memanggil API ulang (data dipegang ViewModel). |

---

## 9. Pengujian

| Jenis | Yang diuji | Alat |
|---|---|---|
| Unit | `Formatter` (semua baris §5.4), `TokenManager` (simpan, kedaluwarsa, hapus) | JUnit 4 |
| Jaringan | JSON contoh dari FEAT-11 ter-deserialisasi ke record; field `null` aman; 401 memicu hapus token | JUnit 4 + MockWebServer |
| UI | Alur login → Dashboard tampil | Espresso |
| Manual | AC-M-06 dan AC-M-09: bandingkan dengan panel web pada data demo Sep–Nov 2026 | Emulator + browser |

---

## 10. Risiko dan batasan

1. **HTTP tanpa TLS.** Token dikirim tanpa enkripsi di jaringan lokal. Cukup untuk demo; produksi wajib HTTPS.
2. **Token tidak bisa dicabut dari web.** Belum ada layar daftar perangkat di panel. Pencabutan hanya lewat logout di aplikasi.
3. **Respons dashboard setahun cukup besar** (34 kunci termasuk per mekanik). Jika lambat di HP, perlu endpoint ringkas di sisi server.
4. **Grafik utilisasi per periode belum ada** di aplikasi (tidak ada endpoint seri waktu di server). Grafik silhouette per k (Detail Run) dan scatter cluster (`ScatterView` canvas custom, M5.9–M5.10) sudah tersedia di aplikasi; MPAndroidChart tidak dipakai.
5. **Tidak ada mode offline.** Tanpa jaringan, layar menampilkan error.
6. **Data awal sintetis.** Angka (misalnya efisiensi di atas 100%) mengikuti keterbatasan data demo yang sama dengan web.

---

## 11. Lampiran

### 11.1 Repo dan cara kerja
Repo diinisialisasi di `C:\Users\User\AndroidStudioProjects\MechanicUtilization`, branch `main`, remote `origin` → `https://github.com/adrnhvis/mobile-mechanic-utilization.git`. Dokumen ini berada di `docs/PRD-mobile.md` dan dirujuk dari `README.md`.

`.gitignore` bawaan template sudah mengabaikan `local.properties`, `/build`, `.gradle`, dan sebagian `.idea`. Ditambahkan: `*.jks`, `*.keystore`.

Tiap tahap M1–M5 (§7) dikerjakan di branch terpisah dari `main`, misalnya `feat/m1-fondasi`, lalu PR ke `main`.

### 11.2 Rujukan
| Dokumen | Isi |
|---|---|
| `mechanic-utilization/docs/features/FEAT-11-mobile-api.md` | Kontrak endpoint, contoh JSON, AC server |
| `mechanic-utilization/PRD.md` §1.2, §2.3 | Pembagian peran AI, revisi cakupan mobile |
| `mechanic-utilization/routes/api.php` | Daftar route |
| `mechanic-utilization/app/Http/Resources/V1/` | Bentuk JSON per entitas |

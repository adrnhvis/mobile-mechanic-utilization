# Catatan data riwayat run

Dokumen ini mencatat hasil pemeriksaan basis data server terkait pertanyaan "mengapa Run #2 tidak muncul".

## Temuan

Basis data `database/database.sqlite` pada repo server berisi run dengan id berikut:

| id | status | keterangan |
|---|---|---|
| 1 | completed | n=28, k=2 |
| 2 | — | **tidak ada baris** |
| 3 | queued | |
| 4 | failed | kode `ENVIRONMENT` (`python_tidak_ada`) |
| 5 | completed | n=30, k=4, kualitas lemah |
| 6 | completed | n=85, k=2, silhouette 0,383 |
| 7 | completed | n=451, k=2, silhouette 0,365 |

- `clustering_runs.id` memakai `AUTOINCREMENT`. Urutan id sudah melewati 2, jadi run tersebut pernah dibuat lalu **dihapus permanen**, bukan id yang dilompati.
- Tidak ada baris anak pada `clustering_k_scores`, `clustering_centroids`, maupun `clustering_results` untuk id 2, konsisten dengan penghapusan berantai.
- Tabel `activity_log` kosong, sehingga penghapusan tidak memiliki jejak audit.
- Tidak ada migration maupun seeder yang mengisi run. `DatabaseSeeder` hanya menjalankan `SettingsSeeder` dan `SohUserSeeder`; run dibuat dari halaman Filament `KMeansClustering`.

## Dampak

Tidak ada. Layar Riwayat Run mengambil daftar dari `GET /api/v1/clustering-runs`, tidak menghardcode id. Aplikasi cukup menampilkan run yang dikirim server.

## Kesimpulan

Run #2 adalah artefak data (run percobaan yang dihapus), bukan bug aplikasi maupun API. Tidak perlu tindakan.

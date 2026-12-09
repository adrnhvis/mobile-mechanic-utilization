package com.adrnhvis.mechanicutilization.ui.anomaly;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.adrnhvis.mechanicutilization.model.response.AnomalyItem;
import com.adrnhvis.mechanicutilization.model.response.Paged;
import com.adrnhvis.mechanicutilization.repository.AnomalyRepository;
import com.adrnhvis.mechanicutilization.util.Result;

import java.util.ArrayList;
import java.util.List;

/**
 * Anomali berhalaman dengan filter. Mengganti filter mengosongkan daftar dan memuat dari halaman 1
 * (PRD §4.5). Daftar dan filter dipegang ViewModel, sehingga rotasi tidak memanggil API ulang.
 */
public class AnomalyViewModel extends ViewModel {

    private final AnomalyRepository repository;
    private final MutableLiveData<Result<List<AnomalyItem>>> daftar = new MutableLiveData<>();
    private final MutableLiveData<Boolean> masihAdaHalaman = new MutableLiveData<>(false);

    private final List<AnomalyItem> terkumpul = new ArrayList<>();
    private String severity = null;
    private String code = null;
    private int halamanTerakhir = 0;
    private int lastPage = 1;
    private boolean sedangMemuat = false;
    /** Naik setiap filter berubah; balasan dari filter lama dibuang. */
    private int generasi = 0;

    AnomalyViewModel(AnomalyRepository repository) {
        this.repository = repository;
    }

    public LiveData<Result<List<AnomalyItem>>> getDaftar() {
        return daftar;
    }

    public LiveData<Boolean> getMasihAdaHalaman() {
        return masihAdaHalaman;
    }

    public String getSeverity() {
        return severity;
    }

    public String getCode() {
        return code;
    }

    /** Memuat halaman pertama bila belum pernah dimuat. */
    public synchronized void mulai() {
        if (halamanTerakhir == 0 && !sedangMemuat) {
            muatHalaman(1, true);
        }
    }

    /** Dipanggil saat baris terakhir terlihat. */
    public synchronized void muatBerikutnya() {
        if (sedangMemuat || halamanTerakhir >= lastPage) {
            return;
        }
        muatHalaman(halamanTerakhir + 1, false);
    }

    /** Tarik untuk segarkan dan tombol Coba lagi: mulai ulang dari halaman pertama dengan filter yang sama. */
    public synchronized void segarkan() {
        muatHalaman(1, true);
    }

    /** Ubah filter severity (null = semua). Nilai sama tidak memuat ulang (AC-M-12). */
    public synchronized void ubahSeverity(String nilai) {
        if (java.util.Objects.equals(severity, nilai)) {
            return;
        }
        severity = nilai;
        mulaiUlang();
    }

    /** Ubah filter kode (null = semua). Nilai sama tidak memuat ulang (AC-M-12). */
    public synchronized void ubahKode(String nilai) {
        if (java.util.Objects.equals(code, nilai)) {
            return;
        }
        code = nilai;
        mulaiUlang();
    }

    private void mulaiUlang() {
        generasi++;
        terkumpul.clear();
        halamanTerakhir = 0;
        lastPage = 1;
        sedangMemuat = false;
        muatHalaman(1, true);
    }

    private synchronized void muatHalaman(int halaman, boolean halamanPertama) {
        sedangMemuat = true;
        int gen = generasi;
        if (halamanPertama) {
            daftar.setValue(new Result.Loading<>());
        }
        repository.daftar(severity, code, halaman, hasil -> {
            synchronized (this) {
                if (gen != generasi) {
                    return; // balasan filter lama
                }
                sedangMemuat = false;
                if (hasil instanceof Result.Success) {
                    Paged<AnomalyItem> p = ((Result.Success<Paged<AnomalyItem>>) hasil).getData();
                    if (halaman == 1) {
                        terkumpul.clear();
                    }
                    terkumpul.addAll(p.data());
                    halamanTerakhir = p.meta().currentPage();
                    lastPage = p.meta().lastPage();
                    masihAdaHalaman.postValue(halamanTerakhir < lastPage);
                    daftar.postValue(new Result.Success<>(new ArrayList<>(terkumpul)));
                } else if (hasil instanceof Result.Error) {
                    Result.Error<Paged<AnomalyItem>> galat = (Result.Error<Paged<AnomalyItem>>) hasil;
                    daftar.postValue(new Result.Error<>(galat.getHttpCode(), galat.getMessage()));
                }
            }
        });
    }

    /** Factory karena ViewModel membutuhkan AnomalyRepository. */
    public static class Factory implements ViewModelProvider.Factory {
        private final AnomalyRepository repository;

        public Factory(AnomalyRepository repository) {
            this.repository = repository;
        }

        @NonNull
        @Override
        @SuppressWarnings("unchecked")
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
            return (T) new AnomalyViewModel(repository);
        }
    }
}

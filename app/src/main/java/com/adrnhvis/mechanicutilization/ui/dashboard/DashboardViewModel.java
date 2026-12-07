package com.adrnhvis.mechanicutilization.ui.dashboard;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.adrnhvis.mechanicutilization.model.response.DashboardMetrics;
import com.adrnhvis.mechanicutilization.repository.DashboardRepository;
import com.adrnhvis.mechanicutilization.util.Result;

/**
 * Periode yang dipilih dan hasilnya. Memuat ulang hanya saat periode berubah atau pengguna
 * menarik untuk segarkan, sehingga rotasi layar tidak memanggil server.
 */
public class DashboardViewModel extends ViewModel {

    private final DashboardRepository repository;
    private final MutableLiveData<Result<DashboardMetrics>> hasil = new MutableLiveData<>();

    private int tahun;
    @Nullable
    private Integer bulan;
    private boolean sudahDimuat = false;

    DashboardViewModel(DashboardRepository repository) {
        this.repository = repository;
    }

    public LiveData<Result<DashboardMetrics>> getHasil() {
        return hasil;
    }

    public int getTahun() {
        return tahun;
    }

    @Nullable
    public Integer getBulan() {
        return bulan;
    }

    /** Dipanggil saat layar dibuka pertama kali: tahun dan bulan berjalan. */
    public void mulaiDenganPeriode(int tahunAwal, int bulanAwal) {
        if (sudahDimuat) {
            return;
        }
        sudahDimuat = true;
        tahun = tahunAwal;
        bulan = bulanAwal;
        muatUlang();
    }

    /** bulan null = satu tahun penuh. */
    public void ubahPeriode(int tahunBaru, @Nullable Integer bulanBaru) {
        if (tahunBaru == tahun && java.util.Objects.equals(bulanBaru, bulan)) {
            return;
        }
        tahun = tahunBaru;
        bulan = bulanBaru;
        muatUlang();
    }

    /** Tarik untuk segarkan: periode sama, data diambil ulang. */
    public void muatUlang() {
        hasil.setValue(new Result.Loading<>());
        repository.muat(tahun, bulan, hasil::postValue);
    }

    /** Factory karena ViewModel membutuhkan DashboardRepository. */
    public static class Factory implements ViewModelProvider.Factory {
        private final DashboardRepository repository;

        public Factory(DashboardRepository repository) {
            this.repository = repository;
        }

        @NonNull
        @Override
        @SuppressWarnings("unchecked")
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
            return (T) new DashboardViewModel(repository);
        }
    }
}

package com.adrnhvis.mechanicutilization.ui.runs;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.adrnhvis.mechanicutilization.model.response.Paged;
import com.adrnhvis.mechanicutilization.model.response.RunSummary;
import com.adrnhvis.mechanicutilization.repository.RunRepository;
import com.adrnhvis.mechanicutilization.util.Result;

import java.util.ArrayList;
import java.util.List;

/**
 * Riwayat run berhalaman. Halaman berikutnya ditambahkan ke daftar; tidak ada pemuatan ulang
 * saat rotasi karena daftar dipegang ViewModel.
 */
public class RunListViewModel extends ViewModel {

    private final RunRepository repository;
    private final MutableLiveData<Result<List<RunSummary>>> daftar = new MutableLiveData<>();
    private final MutableLiveData<Boolean> masihAdaHalaman = new MutableLiveData<>(false);

    private final List<RunSummary> terkumpul = new ArrayList<>();
    private int halamanTerakhir = 0;
    private int lastPage = 1;
    private boolean sedangMemuat = false;

    RunListViewModel(RunRepository repository) {
        this.repository = repository;
    }

    public LiveData<Result<List<RunSummary>>> getDaftar() {
        return daftar;
    }

    /** true bila server masih punya halaman berikutnya. */
    public LiveData<Boolean> getMasihAdaHalaman() {
        return masihAdaHalaman;
    }

    /** Memuat halaman pertama bila belum pernah dimuat. */
    public void mulai() {
        if (halamanTerakhir == 0) {
            muatHalaman(1, true);
        }
    }

    /** Dipanggil saat baris terakhir terlihat. */
    public void muatBerikutnya() {
        if (sedangMemuat || halamanTerakhir >= lastPage) {
            return;
        }
        muatHalaman(halamanTerakhir + 1, false);
    }

    /** Tarik untuk segarkan: mulai ulang dari halaman pertama. */
    public void segarkan() {
        synchronized (this) {
            terkumpul.clear();
            halamanTerakhir = 0;
            lastPage = 1;
        }
        muatHalaman(1, true);
    }

    private synchronized void muatHalaman(int halaman, boolean halamanPertama) {
        sedangMemuat = true;
        if (halamanPertama) {
            daftar.setValue(new Result.Loading<>());
        }
        repository.daftar(halaman, hasil -> {
            sedangMemuat = false;
            if (hasil instanceof Result.Success) {
                Paged<RunSummary> p = ((Result.Success<Paged<RunSummary>>) hasil).getData();
                List<RunSummary> salinan;
                synchronized (this) {
                    if (halaman == 1) {
                        terkumpul.clear();
                    }
                    terkumpul.addAll(p.data());
                    halamanTerakhir = p.meta().currentPage();
                    lastPage = p.meta().lastPage();
                    salinan = new ArrayList<>(terkumpul);
                }
                masihAdaHalaman.postValue(halamanTerakhir < lastPage);
                daftar.postValue(new Result.Success<>(salinan));
            } else if (hasil instanceof Result.Error) {
                Result.Error<Paged<RunSummary>> galat = (Result.Error<Paged<RunSummary>>) hasil;
                daftar.postValue(new Result.Error<>(galat.getHttpCode(), galat.getMessage()));
            }
        });
    }

    /** Factory karena ViewModel membutuhkan RunRepository. */
    public static class Factory implements ViewModelProvider.Factory {
        private final RunRepository repository;

        public Factory(RunRepository repository) {
            this.repository = repository;
        }

        @NonNull
        @Override
        @SuppressWarnings("unchecked")
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
            return (T) new RunListViewModel(repository);
        }
    }
}

package com.adrnhvis.mechanicutilization.ui.runs;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.adrnhvis.mechanicutilization.model.response.Paged;
import com.adrnhvis.mechanicutilization.model.response.RunResultItem;
import com.adrnhvis.mechanicutilization.repository.RunRepository;
import com.adrnhvis.mechanicutilization.util.Result;

import java.util.ArrayList;
import java.util.List;

/**
 * Titik hasil satu run untuk grafik sebaran (PRD §10). Semua halaman dimuat berurutan.
 * Pilihan sumbu disimpan di sini agar rotasi tidak mengubahnya dan tidak memuat ulang data.
 */
public class ScatterViewModel extends ViewModel {

    /** Batas halaman (50 titik per halaman) agar run sangat besar tidak dimuat tanpa akhir. */
    static final int MAX_HALAMAN = 20;

    private final RunRepository repository;
    private final int runId;
    private final MutableLiveData<Result<List<RunResultItem>>> titik = new MutableLiveData<>();
    private boolean sudahDimuat = false;
    private int sumbuX = 0;
    private int sumbuY = 1;

    ScatterViewModel(RunRepository repository, int runId) {
        this.repository = repository;
        this.runId = runId;
    }

    public LiveData<Result<List<RunResultItem>>> getTitik() {
        return titik;
    }

    public int getSumbuX() {
        return sumbuX;
    }

    public int getSumbuY() {
        return sumbuY;
    }

    public void setSumbuX(int indeks) {
        sumbuX = indeks;
    }

    public void setSumbuY(int indeks) {
        sumbuY = indeks;
    }

    public void mulai() {
        if (sudahDimuat) {
            return;
        }
        muatUlang();
    }

    public void muatUlang() {
        sudahDimuat = true;
        titik.setValue(new Result.Loading<>());
        muatHalaman(1, new ArrayList<>());
    }

    private void muatHalaman(int halaman, List<RunResultItem> akumulasi) {
        repository.hasil(runId, halaman, hasil -> {
            if (!(hasil instanceof Result.Success)) {
                int kode = hasil instanceof Result.Error
                        ? ((Result.Error<Paged<RunResultItem>>) hasil).getHttpCode() : 0;
                titik.postValue(new Result.Error<>(kode, null));
                return;
            }
            Paged<RunResultItem> data = ((Result.Success<Paged<RunResultItem>>) hasil).getData();
            if (data.data() != null) {
                akumulasi.addAll(data.data());
            }
            int halamanTerakhir = data.meta() == null ? halaman : data.meta().lastPage();
            if (halaman < halamanTerakhir && halaman < MAX_HALAMAN) {
                muatHalaman(halaman + 1, akumulasi);
            } else {
                titik.postValue(new Result.Success<>(akumulasi));
            }
        });
    }

    /** Factory karena ViewModel membutuhkan RunRepository dan id run. */
    public static class Factory implements ViewModelProvider.Factory {
        private final RunRepository repository;
        private final int runId;

        public Factory(RunRepository repository, int runId) {
            this.repository = repository;
            this.runId = runId;
        }

        @NonNull
        @Override
        @SuppressWarnings("unchecked")
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
            return (T) new ScatterViewModel(repository, runId);
        }
    }
}

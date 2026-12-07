package com.adrnhvis.mechanicutilization.ui.runs;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.adrnhvis.mechanicutilization.model.response.RunDetail;
import com.adrnhvis.mechanicutilization.repository.RunRepository;
import com.adrnhvis.mechanicutilization.util.Result;

/** Detail satu run. Hasil dipegang ViewModel, sehingga rotasi tidak memanggil server lagi. */
public class RunDetailViewModel extends ViewModel {

    private final RunRepository repository;
    private final int runId;
    private final MutableLiveData<Result<RunDetail>> detail = new MutableLiveData<>();
    private boolean sudahDimuat = false;

    RunDetailViewModel(RunRepository repository, int runId) {
        this.repository = repository;
        this.runId = runId;
    }

    public LiveData<Result<RunDetail>> getDetail() {
        return detail;
    }

    public void mulai() {
        if (sudahDimuat) {
            return;
        }
        muatUlang();
    }

    /** Dipakai juga oleh tombol Muat ulang untuk run yang masih antri atau berjalan. */
    public void muatUlang() {
        sudahDimuat = true;
        detail.setValue(new Result.Loading<>());
        repository.detail(runId, detail::postValue);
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
            return (T) new RunDetailViewModel(repository, runId);
        }
    }
}

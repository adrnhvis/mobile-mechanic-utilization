package com.adrnhvis.mechanicutilization.ui.login;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.adrnhvis.mechanicutilization.model.response.UserInfo;
import com.adrnhvis.mechanicutilization.repository.AuthRepository;
import com.adrnhvis.mechanicutilization.util.Result;

/**
 * Status untuk LoginActivity. Cek sesi hanya dijalankan sekali per ViewModel, sehingga rotasi
 * layar tidak memanggil /me lagi.
 */
public class LoginViewModel extends ViewModel {

    private final AuthRepository repository;
    private final MutableLiveData<Result<UserInfo>> sesi = new MutableLiveData<>();
    private boolean cekSesiSudahJalan = false;

    LoginViewModel(AuthRepository repository) {
        this.repository = repository;
    }

    /** Hasil cek token saat layar dibuka. Loading dikirim sebelum permintaan. */
    public LiveData<Result<UserInfo>> getSesi() {
        return sesi;
    }

    public void cekSesiAwal() {
        if (cekSesiSudahJalan) {
            return;
        }
        cekSesiSudahJalan = true;
        sesi.setValue(new Result.Loading<>());
        repository.cekSesi(sesi::postValue);
    }

    public void login(@NonNull String email, @NonNull String password, @NonNull String deviceName,
                      AuthRepository.OnResult<UserInfo> onResult) {
        repository.login(email, password, deviceName, onResult);
    }

    /** Factory karena ViewModel membutuhkan AuthRepository. */
    public static class Factory implements ViewModelProvider.Factory {
        private final AuthRepository repository;

        public Factory(AuthRepository repository) {
            this.repository = repository;
        }

        @NonNull
        @Override
        @SuppressWarnings("unchecked")
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
            return (T) new LoginViewModel(repository);
        }
    }
}

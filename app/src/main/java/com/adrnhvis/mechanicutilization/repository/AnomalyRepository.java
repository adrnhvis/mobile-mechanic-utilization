package com.adrnhvis.mechanicutilization.repository;

import androidx.annotation.NonNull;

import com.adrnhvis.mechanicutilization.model.response.AnomalyItem;
import com.adrnhvis.mechanicutilization.model.response.Paged;
import com.adrnhvis.mechanicutilization.network.ApiService;
import com.adrnhvis.mechanicutilization.util.Result;

import retrofit2.Call;
import retrofit2.Response;

/** Daftar anomali berhalaman dengan filter severity dan kode (FEAT-11 bagian c). Hanya baca. */
public class AnomalyRepository {

    public interface OnResult {
        void onResult(Result<Paged<AnomalyItem>> result);
    }

    private final ApiService api;

    public AnomalyRepository(ApiService api) {
        this.api = api;
    }

    /**
     * @param severity nilai severity server (error, warning, info) atau null untuk semua
     * @param code     kode anomali server (mis. UNKNOWN_SHIFT) atau null untuk semua
     */
    public void daftar(String severity, String code, int halaman, @NonNull OnResult onResult) {
        api.anomalies(severity, code, halaman).enqueue(new retrofit2.Callback<Paged<AnomalyItem>>() {
            @Override
            public void onResponse(Call<Paged<AnomalyItem>> call, Response<Paged<AnomalyItem>> response) {
                Paged<AnomalyItem> body = response.body();
                if (response.isSuccessful() && body != null) {
                    onResult.onResult(new Result.Success<>(body));
                } else {
                    onResult.onResult(new Result.Error<>(response.code(), null));
                }
            }

            @Override
            public void onFailure(Call<Paged<AnomalyItem>> call, Throwable t) {
                onResult.onResult(new Result.Error<>(0, null));
            }
        });
    }
}

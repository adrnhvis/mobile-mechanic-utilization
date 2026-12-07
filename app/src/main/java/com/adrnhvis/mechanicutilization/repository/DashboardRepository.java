package com.adrnhvis.mechanicutilization.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.adrnhvis.mechanicutilization.model.response.DashboardMetrics;
import com.adrnhvis.mechanicutilization.model.response.Wrapped;
import com.adrnhvis.mechanicutilization.network.ApiService;
import com.adrnhvis.mechanicutilization.util.Result;

import retrofit2.Call;
import retrofit2.Response;

/**
 * Angka dashboard satu periode dari GET /api/v1/dashboard. Data tidak disimpan di perangkat;
 * setiap pemanggilan mengambil dari server (yang sudah di-cache di sisi Laravel).
 */
public class DashboardRepository {

    public interface OnResult {
        void onResult(Result<DashboardMetrics> result);
    }

    private final ApiService api;

    public DashboardRepository(ApiService api) {
        this.api = api;
    }

    /**
     * @param month null berarti satu tahun penuh ("Semua" di spinner bulan).
     */
    public void muat(int year, @Nullable Integer month, @NonNull OnResult onResult) {
        api.dashboard(year, month).enqueue(new retrofit2.Callback<Wrapped<DashboardMetrics>>() {
            @Override
            public void onResponse(Call<Wrapped<DashboardMetrics>> call, Response<Wrapped<DashboardMetrics>> response) {
                Wrapped<DashboardMetrics> body = response.body();
                if (response.isSuccessful() && body != null && body.data() != null) {
                    onResult.onResult(new Result.Success<>(body.data()));
                } else {
                    onResult.onResult(new Result.Error<>(response.code(), null));
                }
            }

            @Override
            public void onFailure(Call<Wrapped<DashboardMetrics>> call, Throwable t) {
                onResult.onResult(new Result.Error<>(0, null));
            }
        });
    }
}

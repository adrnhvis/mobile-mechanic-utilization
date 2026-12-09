package com.adrnhvis.mechanicutilization.repository;

import androidx.annotation.NonNull;

import com.adrnhvis.mechanicutilization.model.response.Paged;
import com.adrnhvis.mechanicutilization.model.response.RunDetail;
import com.adrnhvis.mechanicutilization.model.response.RunResultItem;
import com.adrnhvis.mechanicutilization.model.response.RunSummary;
import com.adrnhvis.mechanicutilization.model.response.Wrapped;
import com.adrnhvis.mechanicutilization.network.ApiService;
import com.adrnhvis.mechanicutilization.util.Result;

import retrofit2.Call;
import retrofit2.Response;

/**
 * Riwayat run (berhalaman) dan detail satu run (FEAT-11 bagian c). Hanya baca.
 */
public class RunRepository {

    public interface OnListResult {
        void onResult(Result<Paged<RunSummary>> result);
    }

    public interface OnDetailResult {
        void onResult(Result<RunDetail> result);
    }

    public interface OnResultsResult {
        void onResult(Result<Paged<RunResultItem>> result);
    }

    private final ApiService api;

    public RunRepository(ApiService api) {
        this.api = api;
    }

    public void daftar(int halaman, @NonNull OnListResult onResult) {
        api.runs(halaman).enqueue(new retrofit2.Callback<Paged<RunSummary>>() {
            @Override
            public void onResponse(Call<Paged<RunSummary>> call, Response<Paged<RunSummary>> response) {
                Paged<RunSummary> body = response.body();
                if (response.isSuccessful() && body != null) {
                    onResult.onResult(new Result.Success<>(body));
                } else {
                    onResult.onResult(new Result.Error<>(response.code(), null));
                }
            }

            @Override
            public void onFailure(Call<Paged<RunSummary>> call, Throwable t) {
                onResult.onResult(new Result.Error<>(0, null));
            }
        });
    }

    public void detail(int id, @NonNull OnDetailResult onResult) {
        api.run(id).enqueue(new retrofit2.Callback<Wrapped<RunDetail>>() {
            @Override
            public void onResponse(Call<Wrapped<RunDetail>> call, Response<Wrapped<RunDetail>> response) {
                Wrapped<RunDetail> body = response.body();
                if (response.isSuccessful() && body != null && body.data() != null) {
                    onResult.onResult(new Result.Success<>(body.data()));
                } else {
                    onResult.onResult(new Result.Error<>(response.code(), null));
                }
            }

            @Override
            public void onFailure(Call<Wrapped<RunDetail>> call, Throwable t) {
                onResult.onResult(new Result.Error<>(0, null));
            }
        });
    }

    /** Satu halaman titik hasil run untuk grafik sebaran (PRD §10). */
    public void hasil(int runId, int halaman, @NonNull OnResultsResult onResult) {
        api.runResults(runId, halaman).enqueue(new retrofit2.Callback<Paged<RunResultItem>>() {
            @Override
            public void onResponse(Call<Paged<RunResultItem>> call,
                                   Response<Paged<RunResultItem>> response) {
                Paged<RunResultItem> body = response.body();
                if (response.isSuccessful() && body != null && body.data() != null) {
                    onResult.onResult(new Result.Success<>(body));
                } else {
                    onResult.onResult(new Result.Error<>(response.code(), null));
                }
            }

            @Override
            public void onFailure(Call<Paged<RunResultItem>> call, Throwable t) {
                onResult.onResult(new Result.Error<>(0, null));
            }
        });
    }
}

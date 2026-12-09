package com.adrnhvis.mechanicutilization.network;

import com.adrnhvis.mechanicutilization.model.request.LoginRequest;
import com.adrnhvis.mechanicutilization.model.response.AnomalyItem;
import com.adrnhvis.mechanicutilization.model.response.DashboardMetrics;
import com.adrnhvis.mechanicutilization.model.response.LoginResponse;
import com.adrnhvis.mechanicutilization.model.response.Paged;
import com.adrnhvis.mechanicutilization.model.response.RunDetail;
import com.adrnhvis.mechanicutilization.model.response.RunResultItem;
import com.adrnhvis.mechanicutilization.model.response.RunSummary;
import com.adrnhvis.mechanicutilization.model.response.SettingsInfo;
import com.adrnhvis.mechanicutilization.model.response.UserInfo;
import com.adrnhvis.mechanicutilization.model.response.Wrapped;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

/**
 * Sembilan endpoint /api/v1 (FEAT-11 bagian c). Hanya baca, kecuali login dan logout.
 * Parameter null tidak dikirim, sehingga "Semua" berarti tanpa filter.
 */
public interface ApiService {

    @POST("api/v1/auth/token")
    Call<LoginResponse> login(@Body LoginRequest body);

    @POST("api/v1/auth/logout")
    Call<Void> logout();

    @GET("api/v1/me")
    Call<Wrapped<UserInfo>> me();

    @GET("api/v1/dashboard")
    Call<Wrapped<DashboardMetrics>> dashboard(@Query("year") int year, @Query("month") Integer month);

    @GET("api/v1/clustering-runs")
    Call<Paged<RunSummary>> runs(@Query("page") int page);

    @GET("api/v1/clustering-runs/{id}")
    Call<Wrapped<RunDetail>> run(@Path("id") int id);

    /** Titik per hari beserta label cluster (PRD §4.4); belum ditampilkan, untuk grafik (§10). */
    @GET("api/v1/clustering-runs/{id}/results")
    Call<Paged<RunResultItem>> runResults(@Path("id") int id, @Query("page") int page);

    @GET("api/v1/anomalies")
    Call<Paged<AnomalyItem>> anomalies(
            @Query("severity") String severity,
            @Query("code") String code,
            @Query("page") int page);

    @GET("api/v1/settings")
    Call<Wrapped<SettingsInfo>> settings();
}

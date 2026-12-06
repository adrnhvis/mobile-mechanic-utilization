package com.adrnhvis.mechanicutilization.network;

import com.adrnhvis.mechanicutilization.BuildConfig;
import com.adrnhvis.mechanicutilization.util.TokenManager;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Retrofit singleton. Dibuat sekali di App dan dipakai semua repository.
 */
public final class ApiClient {

    private static ApiService service;

    private ApiClient() {}

    /**
     * @param tokenManager sumber token untuk header Authorization
     * @param onUnauthorized dipanggil saat server membalas 401 (hapus token, kembali ke Login)
     */
    public static synchronized void init(TokenManager tokenManager, AuthInterceptor.UnauthorizedListener onUnauthorized) {
        if (service != null) {
            return;
        }

        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        logging.setLevel(BuildConfig.DEBUG
                ? HttpLoggingInterceptor.Level.BASIC
                : HttpLoggingInterceptor.Level.NONE);

        OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(new AuthInterceptor(tokenManager, onUnauthorized))
                .addInterceptor(logging)
                .connectTimeout(15, TimeUnit.SECONDS)
                // /dashboard setahun bisa lambat saat cache server masih kosong (PRD §6.5).
                .readTimeout(30, TimeUnit.SECONDS)
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BuildConfig.BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        service = retrofit.create(ApiService.class);
    }

    public static ApiService service() {
        if (service == null) {
            throw new IllegalStateException("ApiClient.init() belum dipanggil di App");
        }
        return service;
    }
}

package com.adrnhvis.mechanicutilization.repository;

import androidx.annotation.NonNull;

import com.adrnhvis.mechanicutilization.model.request.LoginRequest;
import com.adrnhvis.mechanicutilization.model.response.ApiError;
import com.adrnhvis.mechanicutilization.model.response.LoginResponse;
import com.adrnhvis.mechanicutilization.model.response.UserInfo;
import com.adrnhvis.mechanicutilization.model.response.Wrapped;
import com.adrnhvis.mechanicutilization.network.ApiService;
import com.adrnhvis.mechanicutilization.util.Result;
import com.adrnhvis.mechanicutilization.util.TokenManager;
import com.google.gson.Gson;

import retrofit2.Call;
import retrofit2.Response;

/**
 * Login, cek sesi (/me), dan logout. Balasan HTTP diubah menjadi Result agar ViewModel tidak
 * berurusan dengan Retrofit. Callback berjalan di thread OkHttp.
 */
public class AuthRepository {

    /** Callback hasil satu operasi. */
    public interface OnResult<T> {
        void onResult(Result<T> result);
    }

    private final TokenManager tokens;
    private final ApiService api;
    private final Gson gson = new Gson();

    public AuthRepository(TokenManager tokens, ApiService api) {
        this.tokens = tokens;
        this.api = api;
    }

    /**
     * Error 422 dan 429 dibawa sebagai kode HTTP; ViewModel yang memilih pesan yang ditampilkan.
     * Gagal jaringan memakai kode 0.
     */
    public void login(@NonNull String email, @NonNull String password, @NonNull String deviceName,
                      @NonNull OnResult<UserInfo> onResult) {
        api.login(new LoginRequest(email, password, deviceName))
                .enqueue(new retrofit2.Callback<LoginResponse>() {
                    @Override
                    public void onResponse(Call<LoginResponse> call, Response<LoginResponse> response) {
                        LoginResponse body = response.body();
                        if (response.isSuccessful() && body != null) {
                            tokens.save(body.token(), body.expiresAt());
                            onResult.onResult(new Result.Success<>(body.user()));
                        } else {
                            onResult.onResult(new Result.Error<>(response.code(), pesanValidasi(response)));
                        }
                    }

                    @Override
                    public void onFailure(Call<LoginResponse> call, Throwable t) {
                        onResult.onResult(new Result.Error<>(0, null));
                    }
                });
    }

    /** Pesan dari body error Laravel (422), utamakan errors.email[0] (PRD §4.1). */
    private String pesanValidasi(Response<?> response) {
        if (response.errorBody() == null) {
            return null;
        }
        try {
            ApiError error = gson.fromJson(response.errorBody().string(), ApiError.class);
            return error == null ? null : error.pesanPertama();
        } catch (Exception e) {
            return null;
        }
    }

    /** Memeriksa token tersimpan dengan /me. Tanpa token atau sudah kedaluwarsa dianggap tidak sah. */
    public void cekSesi(@NonNull OnResult<UserInfo> onResult) {
        if (!tokens.hasValidToken()) {
            onResult.onResult(new Result.Error<>(401, null));
            return;
        }
        api.me().enqueue(new retrofit2.Callback<Wrapped<UserInfo>>() {
            @Override
            public void onResponse(Call<Wrapped<UserInfo>> call, Response<Wrapped<UserInfo>> response) {
                Wrapped<UserInfo> body = response.body();
                if (response.isSuccessful() && body != null) {
                    onResult.onResult(new Result.Success<>(body.data()));
                } else {
                    onResult.onResult(new Result.Error<>(response.code(), null));
                }
            }

            @Override
            public void onFailure(Call<Wrapped<UserInfo>> call, Throwable t) {
                // Tanpa jaringan: token tetap disimpan dan Login menampilkan form.
                onResult.onResult(new Result.Error<>(0, null));
            }
        });
    }

    /** Mencabut token di server lalu menghapusnya lokal, meski panggilan server gagal. */
    public void logout(@NonNull Runnable selesai) {
        api.logout().enqueue(new retrofit2.Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                tokens.clear();
                selesai.run();
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                tokens.clear();
                selesai.run();
            }
        });
    }
}

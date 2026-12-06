package com.adrnhvis.mechanicutilization.network;

import androidx.annotation.Nullable;

import com.adrnhvis.mechanicutilization.util.TokenManager;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Menyisipkan "Authorization: Bearer" dan memberi tahu saat server membalas 401.
 * Pembersihan token dan pindah ke Login dilakukan oleh pemanggil lewat callback.
 */
public final class AuthInterceptor implements Interceptor {

    /** Dipanggil sekali per balasan 401. */
    public interface UnauthorizedListener {
        void onUnauthorized();
    }

    private final TokenManager tokenManager;
    @Nullable
    private final UnauthorizedListener listener;

    public AuthInterceptor(TokenManager tokenManager, @Nullable UnauthorizedListener listener) {
        this.tokenManager = tokenManager;
        this.listener = listener;
    }

    @Override
    public Response intercept(Chain chain) throws IOException {
        Request original = chain.request();
        String token = tokenManager.getToken();

        Request.Builder builder = original.newBuilder().header("Accept", "application/json");
        // Login tidak perlu token; endpoint lain memakai token bila ada.
        if (token != null && original.header("Authorization") == null) {
            builder.header("Authorization", "Bearer " + token);
        }

        Response response = chain.proceed(builder.build());

        // 401 dari endpoint selain login berarti token dicabut atau kedaluwarsa.
        boolean bukanLogin = !original.url().encodedPath().endsWith("/auth/token");
        if (response.code() == 401 && bukanLogin && listener != null) {
            tokenManager.clear();
            listener.onUnauthorized();
        }
        return response;
    }
}

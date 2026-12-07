package com.adrnhvis.mechanicutilization;

import android.app.Application;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

import com.adrnhvis.mechanicutilization.network.ApiClient;
import com.adrnhvis.mechanicutilization.ui.login.LoginActivity;
import com.adrnhvis.mechanicutilization.util.TokenManager;

import java.io.IOException;
import java.security.GeneralSecurityException;

/**
 * Inisialisasi sekali: TokenManager dan ApiClient. Balasan 401 membuka Login dan membersihkan back stack.
 */
public class App extends Application {

    private static TokenManager tokenManager;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    public void onCreate() {
        super.onCreate();
        try {
            tokenManager = new TokenManager(this);
        } catch (GeneralSecurityException | IOException e) {
            throw new IllegalStateException("Penyimpanan token tidak dapat dibuka", e);
        }
        ApiClient.init(tokenManager, this::onSessionExpired);
    }

    public static TokenManager tokens() {
        return tokenManager;
    }

    /** Dipanggil dari thread OkHttp, sehingga navigasi dikirim ke main thread. */
    private void onSessionExpired() {
        mainHandler.post(() -> {
            Intent intent = new Intent(this, LoginActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    .putExtra(LoginActivity.EXTRA_SESSION_EXPIRED, true);
            startActivity(intent);
        });
    }
}

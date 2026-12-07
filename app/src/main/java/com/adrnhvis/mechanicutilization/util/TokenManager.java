package com.adrnhvis.mechanicutilization.util;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import java.io.IOException;
import java.security.GeneralSecurityException;

/**
 * Menyimpan token Sanctum dan waktu kedaluwarsanya secara terenkripsi.
 */
public final class TokenManager {

    private static final String FILE = "auth_secure";
    private static final String KEY_TOKEN = "token";
    private static final String KEY_EXPIRES_AT = "expires_at";

    private final SharedPreferences prefs;

    public TokenManager(Context context) throws GeneralSecurityException, IOException {
        MasterKey masterKey = new MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build();
        this.prefs = EncryptedSharedPreferences.create(
                context,
                FILE,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM);
    }

    /**
     * Konstruktor untuk tes JVM (tanpa Context). Tidak dipakai aplikasi.
     *
     * @hide
     */
    public static TokenManager untukTes(SharedPreferences prefs) {
        return new TokenManager(prefs);
    }

    private TokenManager(SharedPreferences prefs) {
        this.prefs = prefs;
    }

    public void save(String token, String expiresAtIso) {
        prefs.edit()
                .putString(KEY_TOKEN, token)
                .putString(KEY_EXPIRES_AT, expiresAtIso)
                .apply();
    }

    /** @return token, atau null bila tidak ada. Tidak memeriksa kedaluwarsa. */
    public String getToken() {
        return prefs.getString(KEY_TOKEN, null);
    }

    public String getExpiresAt() {
        return prefs.getString(KEY_EXPIRES_AT, null);
    }

    public void clear() {
        prefs.edit().clear().apply();
    }

    public boolean hasToken() {
        return getToken() != null;
    }
}

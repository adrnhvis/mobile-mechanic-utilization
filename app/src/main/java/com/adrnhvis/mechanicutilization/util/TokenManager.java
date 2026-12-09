package com.adrnhvis.mechanicutilization.util;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Menyimpan token Sanctum dan waktu kedaluwarsanya secara terenkripsi.
 */
public final class TokenManager {

    private static final String FILE = "auth_secure";
    private static final String KEY_TOKEN = "token";
    private static final String KEY_EXPIRES_AT = "expires_at";

    /** Format ISO-8601 yang mungkin dikirim server, termasuk offset dan Z. */
    private static final String[] POLA_ISO = {
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
    };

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

    /** True bila token ada dan expires_at belum lewat (PRD §3.2). */
    public boolean hasValidToken() {
        return hasToken() && !sudahKedaluwarsa(getExpiresAt(), System.currentTimeMillis());
    }

    /**
     * Membandingkan waktu kedaluwarsa ISO-8601 dengan waktu sekarang (epoch ms).
     * Format yang tidak dikenal dianggap belum kedaluwarsa agar token tidak terhapus keliru.
     */
    public static boolean sudahKedaluwarsa(String expiresAtIso, long sekarangMs) {
        if (expiresAtIso == null || expiresAtIso.isBlank()) {
            return false;
        }
        String teks = expiresAtIso.trim();
        for (String pola : POLA_ISO) {
            try {
                SimpleDateFormat format = new SimpleDateFormat(pola, Locale.US);
                format.setLenient(false);
                Date waktu = format.parse(teks);
                if (waktu != null) {
                    return waktu.getTime() <= sekarangMs;
                }
            } catch (ParseException ignored) {
                // Coba pola berikutnya.
            }
        }
        return false;
    }
}

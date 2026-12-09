package com.adrnhvis.mechanicutilization.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Menyimpan token Sanctum dan waktu kedaluwarsanya secara terenkripsi.
 *
 * <p>Token dienkripsi AES-GCM dengan kunci yang disimpan Android Keystore; ciphertext dan IV
 * berada di SharedPreferences biasa. Berkas lama "auth_secure" (EncryptedSharedPreferences,
 * kini deprecated) dihapus pada konstruksi pertama: token lama tidak terbaca sehingga pengguna
 * masuk ulang satu kali setelah pembaruan.
 */
public final class TokenManager {

    private static final String FILE_BARU = "auth_secure_v2";
    private static final String FILE_LAMA = "auth_secure";
    private static final String KEY_TOKEN = "token_enc";
    private static final String KEY_TOKEN_IV = "token_iv";
    private static final String KEY_EXPIRES = "expires_enc";
    private static final String KEY_EXPIRES_IV = "expires_iv";
    private static final String KEY_TOKEN_POLOS = "token";
    private static final String KEY_EXPIRES_POLOS = "expires_at";
    private static final String ALIAS_KUNCI = "mechanic_utilization_token_key";
    private static final String TRANSFORMASI = "AES/GCM/NoPadding";
    private static final int TAG_BIT = 128;

    /** Format ISO-8601 yang mungkin dikirim server, termasuk offset dan Z. */
    private static final String[] POLA_ISO = {
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
    };

    private final SharedPreferences prefs;
    private final boolean enkripsiAktif;

    public TokenManager(Context context) throws GeneralSecurityException, IOException {
        this.prefs = context.getSharedPreferences(FILE_BARU, Context.MODE_PRIVATE);
        this.enkripsiAktif = true;
        // Berkas lama tidak lagi dipakai; hapus agar tidak tertinggal tanpa pemilik.
        context.deleteSharedPreferences(FILE_LAMA);
    }

    /**
     * Konstruktor untuk tes JVM (tanpa Context): menyimpan polos. Tidak dipakai aplikasi.
     *
     * @hide
     */
    public static TokenManager untukTes(SharedPreferences prefs) {
        return new TokenManager(prefs, false);
    }

    private TokenManager(SharedPreferences prefs, boolean enkripsiAktif) {
        this.prefs = prefs;
        this.enkripsiAktif = enkripsiAktif;
    }

    public void save(String token, String expiresAtIso) {
        if (!enkripsiAktif) {
            prefs.edit()
                    .putString(KEY_TOKEN_POLOS, token)
                    .putString(KEY_EXPIRES_POLOS, expiresAtIso)
                    .apply();
            return;
        }
        try {
            String[] tokenTerenkripsi = enkripsi(token);
            SharedPreferences.Editor editor = prefs.edit()
                    .putString(KEY_TOKEN, tokenTerenkripsi[0])
                    .putString(KEY_TOKEN_IV, tokenTerenkripsi[1]);
            if (expiresAtIso == null) {
                editor.remove(KEY_EXPIRES).remove(KEY_EXPIRES_IV);
            } else {
                String[] expiresTerenkripsi = enkripsi(expiresAtIso);
                editor.putString(KEY_EXPIRES, expiresTerenkripsi[0])
                        .putString(KEY_EXPIRES_IV, expiresTerenkripsi[1]);
            }
            editor.apply();
        } catch (GeneralSecurityException | IOException e) {
            // Kunci gagal dibuat/dipakai: jangan simpan token polos sebagai gantinya.
            throw new IllegalStateException("Gagal mengenkripsi token", e);
        }
    }

    /** @return token, atau null bila tidak ada atau tidak dapat didekripsi. */
    public String getToken() {
        if (!enkripsiAktif) {
            return prefs.getString(KEY_TOKEN_POLOS, null);
        }
        return dekripsi(prefs.getString(KEY_TOKEN, null), prefs.getString(KEY_TOKEN_IV, null));
    }

    public String getExpiresAt() {
        if (!enkripsiAktif) {
            return prefs.getString(KEY_EXPIRES_POLOS, null);
        }
        return dekripsi(prefs.getString(KEY_EXPIRES, null), prefs.getString(KEY_EXPIRES_IV, null));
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

    private SecretKey kunci() throws GeneralSecurityException, IOException {
        KeyStore gudang = KeyStore.getInstance("AndroidKeyStore");
        gudang.load(null);
        KeyStore.Entry entry = gudang.getEntry(ALIAS_KUNCI, null);
        if (entry instanceof KeyStore.SecretKeyEntry) {
            return ((KeyStore.SecretKeyEntry) entry).getSecretKey();
        }
        KeyGenerator generator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(
                ALIAS_KUNCI,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build());
        return generator.generateKey();
    }

    /** @return [ciphertext Base64, IV Base64] */
    private String[] enkripsi(String teks) throws GeneralSecurityException, IOException {
        Cipher cipher = Cipher.getInstance(TRANSFORMASI);
        cipher.init(Cipher.ENCRYPT_MODE, kunci());
        byte[] hasil = cipher.doFinal(teks.getBytes(StandardCharsets.UTF_8));
        return new String[]{
                Base64.encodeToString(hasil, Base64.NO_WRAP),
                Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP)};
    }

    private String dekripsi(String ciphertextBase64, String ivBase64) {
        if (ciphertextBase64 == null || ivBase64 == null) {
            return null;
        }
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMASI);
            cipher.init(Cipher.DECRYPT_MODE, kunci(),
                    new GCMParameterSpec(TAG_BIT, Base64.decode(ivBase64, Base64.NO_WRAP)));
            byte[] hasil = cipher.doFinal(Base64.decode(ciphertextBase64, Base64.NO_WRAP));
            return new String(hasil, StandardCharsets.UTF_8);
        } catch (Exception e) {
            // Kunci hilang/berubah atau data rusak: anggap tidak ada sesi, bukan crash.
            return null;
        }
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

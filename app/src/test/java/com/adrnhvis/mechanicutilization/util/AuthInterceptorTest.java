package com.adrnhvis.mechanicutilization.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.adrnhvis.mechanicutilization.network.AuthInterceptor;

import android.content.SharedPreferences;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * AuthInterceptor: header Bearer, dan 401 menghapus token sekali lalu memanggil listener.
 * SharedPreferences diganti map sederhana di tes, sehingga tidak butuh emulator.
 */
public class AuthInterceptorTest {

    private MockWebServer server;
    private TokenManager tokens;
    private final AtomicInteger unauthorizedCalls = new AtomicInteger();

    @Before
    public void mulai() throws IOException {
        server = new MockWebServer();
        server.start();
        tokens = new TokenManager(new FakePrefs());
        tokens.save("1|rahasia", "2026-12-12T10:00:00+07:00");
    }

    @After
    public void selesai() throws IOException {
        server.shutdown();
    }

    private OkHttpClient klien() {
        return new OkHttpClient.Builder()
                .addInterceptor(new AuthInterceptor(tokens, unauthorizedCalls::incrementAndGet))
                .build();
    }

    private Request permintaan(String path) {
        return new Request.Builder().url(server.url(path)).build();
    }

    @Test
    public void endpoint_baca_membawa_header_bearer() throws Exception {
        server.enqueue(new MockResponse().setBody("{}"));

        klien().newCall(permintaan("/api/v1/me")).execute().close();

        RecordedRequest diterima = server.takeRequest();
        assertEquals("Bearer 1|rahasia", diterima.getHeader("Authorization"));
        assertEquals("application/json", diterima.getHeader("Accept"));
    }

    @Test
    public void tanpa_token_tidak_ada_header_authorization() throws Exception {
        tokens.clear();
        server.enqueue(new MockResponse().setBody("{}"));

        klien().newCall(permintaan("/api/v1/auth/token")).execute().close();

        assertNull(server.takeRequest().getHeader("Authorization"));
    }

    @Test
    public void balasan_401_menghapus_token_dan_memanggil_listener_sekali() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(401));

        klien().newCall(permintaan("/api/v1/dashboard?year=2026")).execute().close();

        assertFalse(tokens.hasToken());
        assertEquals(1, unauthorizedCalls.get());
    }

    @Test
    public void status_401_dari_login_tidak_dianggap_sesi_habis() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(401));

        klien().newCall(permintaan("/api/v1/auth/token")).execute().close();

        assertTrue(tokens.hasToken());
        assertEquals(0, unauthorizedCalls.get());
    }

    /** SharedPreferences minimal untuk tes JVM. */
    private static final class FakePrefs implements SharedPreferences {
        private final java.util.Map<String, Object> isi = new java.util.HashMap<>();

        @Override public java.util.Map<String, ?> getAll() { return isi; }
        @Override public String getString(String key, String def) {
            Object v = isi.get(key);
            return v == null ? def : (String) v;
        }
        @Override public java.util.Set<String> getStringSet(String key, java.util.Set<String> def) { return def; }
        @Override public int getInt(String key, int def) { return def; }
        @Override public long getLong(String key, long def) { return def; }
        @Override public float getFloat(String key, float def) { return def; }
        @Override public boolean getBoolean(String key, boolean def) { return def; }
        @Override public boolean contains(String key) { return isi.containsKey(key); }
        @Override public Editor edit() { return new Editor() {
            private final java.util.Map<String, Object> tulis = new java.util.HashMap<>();
            private boolean hapus;
            @Override public Editor putString(String k, String v) { tulis.put(k, v); return this; }
            @Override public Editor putStringSet(String k, java.util.Set<String> v) { return this; }
            @Override public Editor putInt(String k, int v) { return this; }
            @Override public Editor putLong(String k, long v) { return this; }
            @Override public Editor putFloat(String k, float v) { return this; }
            @Override public Editor putBoolean(String k, boolean v) { return this; }
            @Override public Editor remove(String k) { tulis.put(k, null); return this; }
            @Override public Editor clear() { hapus = true; return this; }
            @Override public boolean commit() { apply(); return true; }
            @Override public void apply() {
                if (hapus) { isi.clear(); }
                for (java.util.Map.Entry<String, Object> e : tulis.entrySet()) {
                    if (e.getValue() == null) { isi.remove(e.getKey()); } else { isi.put(e.getKey(), e.getValue()); }
                }
            }
        }; }
        @Override public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) {}
        @Override public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) {}
    }
}

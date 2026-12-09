package com.adrnhvis.mechanicutilization.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.adrnhvis.mechanicutilization.model.response.UserInfo;
import com.adrnhvis.mechanicutilization.network.ApiService;
import com.adrnhvis.mechanicutilization.network.AuthInterceptor;
import com.adrnhvis.mechanicutilization.util.Result;
import com.adrnhvis.mechanicutilization.util.MemoryPrefs;
import com.adrnhvis.mechanicutilization.util.TokenManager;

import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * AuthRepository terhadap server mock: kode status dan token tersimpan sesuai kontrak FEAT-11.
 */
public class AuthRepositoryTest {

    private MockWebServer server;
    private TokenManager tokens;
    private AuthRepository repo;

    @Before
    public void mulai() throws IOException {
        server = new MockWebServer();
        server.start();
        tokens = TokenManager.untukTes(new MemoryPrefs());
        // Klien sama dengan produksi: AuthInterceptor memasang header Bearer.
        OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(new AuthInterceptor(tokens, null))
                .build();
        ApiService api = new Retrofit.Builder()
                .baseUrl(server.url("/"))
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ApiService.class);
        repo = new AuthRepository(tokens, api);
    }

    @After
    public void selesai() throws IOException {
        server.shutdown();
    }

    /** Menunggu hasil asinkron dari thread OkHttp. */
    private Result<UserInfo> tunggu(java.util.function.Consumer<AuthRepository.OnResult<UserInfo>> aksi) throws InterruptedException {
        BlockingQueue<Result<UserInfo>> antrean = new LinkedBlockingQueue<>();
        aksi.accept(antrean::add);
        Result<UserInfo> hasil = antrean.poll(5, TimeUnit.SECONDS);
        assertTrue("callback tidak dipanggil", hasil != null);
        return hasil;
    }

    @Test
    public void login_sukses_menyimpan_token_dan_mengembalikan_user() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(201).setBody(
                "{\"token\":\"1|abc\",\"token_type\":\"Bearer\",\"expires_at\":\"2026-12-12T10:00:00+07:00\","
                        + "\"user\":{\"id\":1,\"name\":\"SOH\",\"email\":\"soh@example.test\"}}"));

        Result<UserInfo> hasil = tunggu((cb) -> repo.login("soh@example.test", "rahasia", "Pixel 7", cb));

        assertTrue(hasil instanceof Result.Success);
        assertEquals("soh@example.test", ((Result.Success<UserInfo>) hasil).getData().email());
        assertEquals("1|abc", tokens.getToken());
        RecordedRequest req = server.takeRequest();
        assertTrue(req.getBody().readUtf8().contains("\"device_name\":\"Pixel 7\""));
    }

    @Test
    public void login_salah_mengembalikan_422_dan_tidak_menyimpan_token() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(422).setBody(
                "{\"message\":\"Email atau kata sandi salah.\",\"errors\":{}}"));

        Result<UserInfo> hasil = tunggu((cb) -> repo.login("x@y.z", "salah", "Pixel 7", cb));

        assertTrue(hasil instanceof Result.Error);
        assertEquals(422, ((Result.Error<UserInfo>) hasil).getHttpCode());
        assertFalse(tokens.hasToken());
    }

    @Test
    public void login_422_membawa_pesan_errors_email() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(422).setBody(
                "{\"message\":\"Data tidak valid.\",\"errors\":{\"email\":[\"Email wajib diisi.\"]}}"));

        Result<UserInfo> hasil = tunggu((cb) -> repo.login("x@y.z", "salah", "Pixel 7", cb));

        assertTrue(hasil instanceof Result.Error);
        assertEquals(422, ((Result.Error<UserInfo>) hasil).getHttpCode());
        assertEquals("Email wajib diisi.", ((Result.Error<UserInfo>) hasil).getMessage());
    }

    @Test
    public void cek_sesi_dengan_token_kedaluwarsa_tidak_memanggil_server() throws Exception {
        tokens.save("1|abc", "2020-01-01T00:00:00+07:00");

        Result<UserInfo> hasil = tunggu((cb) -> repo.cekSesi(cb));

        assertEquals(401, ((Result.Error<UserInfo>) hasil).getHttpCode());
        assertEquals(0, server.getRequestCount());
    }

    @Test
    public void login_terlalu_sering_mengembalikan_429() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(429));

        Result<UserInfo> hasil = tunggu((cb) -> repo.login("x@y.z", "x", "Pixel 7", cb));

        assertEquals(429, ((Result.Error<UserInfo>) hasil).getHttpCode());
    }

    @Test
    public void cek_sesi_tanpa_token_tidak_memanggil_server() throws Exception {
        Result<UserInfo> hasil = tunggu((cb) -> repo.cekSesi(cb));

        assertEquals(401, ((Result.Error<UserInfo>) hasil).getHttpCode());
        assertEquals(0, server.getRequestCount());
    }

    @Test
    public void cek_sesi_dengan_token_valid_menjadi_sukses() throws Exception {
        tokens.save("1|abc", "2026-12-12T10:00:00+07:00");
        server.enqueue(new MockResponse().setBody(
                "{\"data\":{\"id\":1,\"name\":\"SOH\",\"email\":\"soh@example.test\"}}"));

        Result<UserInfo> hasil = tunggu((cb) -> repo.cekSesi(cb));

        assertTrue(hasil instanceof Result.Success);
        assertEquals("Bearer 1|abc", server.takeRequest(5, TimeUnit.SECONDS).getHeader("Authorization"));
    }

    @Test
    public void logout_menghapus_token_meski_server_gagal() throws Exception {
        tokens.save("1|abc", "2026-12-12T10:00:00+07:00");
        server.enqueue(new MockResponse().setResponseCode(500));
        BlockingQueue<Boolean> selesai = new LinkedBlockingQueue<>();

        repo.logout(() -> selesai.add(true));

        assertTrue(selesai.poll(5, TimeUnit.SECONDS));
        assertFalse(tokens.hasToken());
    }
}

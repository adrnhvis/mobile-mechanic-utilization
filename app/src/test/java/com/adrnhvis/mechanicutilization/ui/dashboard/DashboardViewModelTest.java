package com.adrnhvis.mechanicutilization.ui.dashboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.Observer;

import com.adrnhvis.mechanicutilization.model.response.DashboardMetrics;
import com.adrnhvis.mechanicutilization.network.ApiService;
import com.adrnhvis.mechanicutilization.repository.DashboardRepository;
import com.adrnhvis.mechanicutilization.util.Result;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.CountDownLatch;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Ganti periode dashboard (AC-M-07): mengganti tahun atau bulan memuat ulang dengan parameter yang
 * benar, dan "Semua bulan" (null) meminta satu tahun penuh. Juga memastikan rotasi
 * (muatUlang tanpa ubahPeriode) tidak memanggil server saat periode sudah dimuat.
 */
@RunWith(RobolectricTestRunner.class)
public class DashboardViewModelTest {

    private static final String BALASAN = "{\"data\":{"
            + "\"period\":{\"start\":\"2026-11-01\",\"end\":\"2026-11-30\",\"label\":\"November 2026\",\"days\":30},"
            + "\"billed_minutes\":0,\"recorded_minutes\":0,\"utilization_bp\":0,\"idle_minutes\":0,"
            + "\"efficiency_bp\":0,\"value_recorded_rupiah\":0,\"mo_done\":0,\"mo_pending\":0,"
            + "\"mo_pending_breakdown\":{},\"per_shift\":{},\"per_mechanic\":[],\"anomaly_counts\":{}}}";

    @Rule
    public InstantTaskExecutorRule instantTaskExecutor = new InstantTaskExecutorRule();

    private MockWebServer server;
    private DashboardViewModel viewModel;
    private CountDownLatch latch;
    private final AtomicInteger hitungHasil = new AtomicInteger();

    @Before
    public void mulai() throws Exception {
        server = new MockWebServer();
        server.start();
        ApiService api = new Retrofit.Builder()
                .baseUrl(server.url("/"))
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ApiService.class);
        viewModel = new DashboardViewModel(new DashboardRepository(api));
        viewModel.getHasil().observeForever(new Observer<Result<DashboardMetrics>>() {
            @Override
            public void onChanged(Result<DashboardMetrics> hasil) {
                if (hasil instanceof Result.Success && latch != null) {
                    hitungHasil.incrementAndGet();
                    latch.countDown();
                }
            }
        });
    }

    @After
    public void selesai() throws Exception {
        server.shutdown();
    }

    private RecordedRequest tungguPermintaan() throws InterruptedException {
        latch = new CountDownLatch(1);
        RecordedRequest req = server.takeRequest(5, TimeUnit.SECONDS);
        assertTrue("permintaan tidak tiba", req != null);
        assertTrue("hasil tidak tiba", latch.await(5, TimeUnit.SECONDS));
        return req;
    }

    @Test
    public void ganti_bulan_memuat_ulang_dengan_year_dan_month() throws Exception {
        server.enqueue(new MockResponse().setBody(BALASAN));
        server.enqueue(new MockResponse().setBody(BALASAN));

        latch = new CountDownLatch(1);
        viewModel.mulaiDenganPeriode(2026, 11);
        tungguPermintaan();

        latch = new CountDownLatch(1);
        viewModel.ubahPeriode(2026, 9);
        RecordedRequest kedua = tungguPermintaan();

        assertTrue(kedua.getPath().contains("year=2026"));
        assertTrue(kedua.getPath().contains("month=9"));
        assertEquals(2, server.getRequestCount());
    }

    @Test
    public void semua_bulan_meminta_satu_tahun_penuh() throws Exception {
        server.enqueue(new MockResponse().setBody(BALASAN));
        server.enqueue(new MockResponse().setBody(BALASAN));

        latch = new CountDownLatch(1);
        viewModel.mulaiDenganPeriode(2026, 11);
        tungguPermintaan();

        latch = new CountDownLatch(1);
        viewModel.ubahPeriode(2026, null);
        RecordedRequest kedua = tungguPermintaan();

        assertTrue(kedua.getPath().contains("year=2026"));
        assertFalse(kedua.getPath().contains("month="));
    }

    @Test
    public void periode_sama_tidak_memuat_ulang() throws Exception {
        server.enqueue(new MockResponse().setBody(BALASAN));

        latch = new CountDownLatch(1);
        viewModel.mulaiDenganPeriode(2026, 11);
        tungguPermintaan();

        viewModel.ubahPeriode(2026, 11);

        assertEquals(1, server.getRequestCount());
    }

    @Test
    public void rotasi_tidak_memanggil_server_ulang() throws Exception {
        server.enqueue(new MockResponse().setBody(BALASAN));

        latch = new CountDownLatch(1);
        viewModel.mulaiDenganPeriode(2026, 11);
        tungguPermintaan();

        viewModel.mulaiDenganPeriode(2026, 11);

        assertEquals(1, server.getRequestCount());
    }
}

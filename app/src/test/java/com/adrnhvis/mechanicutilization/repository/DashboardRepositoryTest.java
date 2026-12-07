package com.adrnhvis.mechanicutilization.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.adrnhvis.mechanicutilization.model.response.DashboardMetrics;
import com.adrnhvis.mechanicutilization.network.ApiService;
import com.adrnhvis.mechanicutilization.util.Result;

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
 * DashboardRepository terhadap server mock: parameter periode dan pemetaan angka mentah (AC-M-06, AC-M-07).
 */
public class DashboardRepositoryTest {

    private static final String BALASAN_NOVEMBER = "{\"data\":{"
            + "\"period\":{\"start\":\"2026-11-01\",\"end\":\"2026-11-30\",\"label\":\"November 2026\",\"days\":30},"
            + "\"billed_minutes\":120960,\"recorded_minutes\":84672,\"utilization_bp\":7000,"
            + "\"idle_minutes\":36288,\"efficiency_bp\":8750,\"value_recorded_rupiah\":198000000,"
            + "\"mo_done\":42,\"mo_pending\":7,"
            + "\"mo_pending_breakdown\":{\"waiting_part\":3,\"move_job\":2,\"hand_over\":1,\"no_keyword\":1},"
            + "\"per_shift\":{\"morning\":{\"billed\":40320,\"recorded\":30240,\"utilization_bp\":7500}},"
            + "\"per_mechanic\":[{\"mechanic_id\":1,\"code\":\"MP\",\"name\":\"Mekanik P\","
            + "\"utilization_bp\":7200,\"efficiency_bp\":8600,\"recorded_minutes\":5000}],"
            + "\"anomaly_counts\":{\"UNKNOWN_SHIFT\":2}}}";

    private MockWebServer server;
    private DashboardRepository repo;

    @Before
    public void mulai() throws IOException {
        server = new MockWebServer();
        server.start();
        ApiService api = new Retrofit.Builder()
                .baseUrl(server.url("/"))
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ApiService.class);
        repo = new DashboardRepository(api);
    }

    @After
    public void selesai() throws IOException {
        server.shutdown();
    }

    private Result<DashboardMetrics> tunggu(java.util.function.Consumer<DashboardRepository.OnResult> aksi) throws InterruptedException {
        BlockingQueue<Result<DashboardMetrics>> antrean = new LinkedBlockingQueue<>();
        aksi.accept(antrean::add);
        Result<DashboardMetrics> hasil = antrean.poll(5, TimeUnit.SECONDS);
        assertTrue("callback tidak dipanggil", hasil != null);
        return hasil;
    }

    @Test
    public void periode_bulan_mengirim_year_dan_month() throws Exception {
        server.enqueue(new MockResponse().setBody(BALASAN_NOVEMBER));

        tunggu(cb -> repo.muat(2026, 11, cb));

        RecordedRequest req = server.takeRequest(5, TimeUnit.SECONDS);
        assertTrue(req.getPath().contains("year=2026"));
        assertTrue(req.getPath().contains("month=11"));
    }

    @Test
    public void semua_bulan_tidak_mengirim_month() throws Exception {
        server.enqueue(new MockResponse().setBody(BALASAN_NOVEMBER));

        tunggu(cb -> repo.muat(2026, null, cb));

        RecordedRequest req = server.takeRequest(5, TimeUnit.SECONDS);
        assertTrue(req.getPath().contains("year=2026"));
        assertTrue("month tidak boleh ada untuk 'Semua bulan'", !req.getPath().contains("month="));
    }

    @Test
    public void angka_mentah_dari_server_dipetakan_utuh() throws Exception {
        server.enqueue(new MockResponse().setBody(BALASAN_NOVEMBER));

        Result<DashboardMetrics> hasil = tunggu(cb -> repo.muat(2026, 11, cb));

        assertTrue(hasil instanceof Result.Success);
        DashboardMetrics d = ((Result.Success<DashboardMetrics>) hasil).getData();
        assertEquals(Integer.valueOf(7000), d.utilizationBp());
        assertEquals(Integer.valueOf(8750), d.efficiencyBp());
        assertEquals(Integer.valueOf(36288), d.idleMinutes());
        assertEquals(Long.valueOf(198000000L), d.valueRecordedRupiah());
        assertEquals(Integer.valueOf(3), d.moPendingBreakdown().get("waiting_part"));
    }

    @Test
    public void server_gagal_mengembalikan_kode_http() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(500));

        Result<DashboardMetrics> hasil = tunggu(cb -> repo.muat(2026, 11, cb));

        assertTrue(hasil instanceof Result.Error);
        assertEquals(500, ((Result.Error<DashboardMetrics>) hasil).getHttpCode());
        assertNull(((Result.Error<DashboardMetrics>) hasil).getMessage());
    }
}

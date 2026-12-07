package com.adrnhvis.mechanicutilization.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.adrnhvis.mechanicutilization.model.response.AnomalyItem;
import com.adrnhvis.mechanicutilization.model.response.Paged;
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

/** AnomalyRepository terhadap server mock: parameter filter dan pemetaan balasan (PRD §4.5). */
public class AnomalyRepositoryTest {

    private static final String HALAMAN_1 = "{\"data\":[{\"id\":9,"
            + "\"code\":{\"value\":\"UNKNOWN_SHIFT\",\"label\":\"Shift Tidak Dikenal\"},"
            + "\"severity\":{\"value\":\"error\",\"label\":\"Error\"},"
            + "\"sheet_name\":\"Sheet 07\",\"excel_row\":170,\"work_date\":\"2026-11-07\","
            + "\"message\":\"Nilai shift S4 tidak dikenal\"}],"
            + "\"links\":{},\"meta\":{\"current_page\":1,\"last_page\":1,\"total\":1}}";

    private MockWebServer server;
    private AnomalyRepository repo;

    @Before
    public void mulai() throws IOException {
        server = new MockWebServer();
        server.start();
        ApiService api = new Retrofit.Builder()
                .baseUrl(server.url("/"))
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ApiService.class);
        repo = new AnomalyRepository(api);
    }

    @After
    public void selesai() throws IOException {
        server.shutdown();
    }

    @Test
    public void filter_severity_dan_kode_dikirim_sebagai_query() throws Exception {
        server.enqueue(new MockResponse().setBody(HALAMAN_1));
        BlockingQueue<Result<Paged<AnomalyItem>>> antrean = new LinkedBlockingQueue<>();

        repo.daftar("error", "UNKNOWN_SHIFT", 1, antrean::add);

        assertTrue(antrean.poll(5, TimeUnit.SECONDS) instanceof Result.Success);
        RecordedRequest req = server.takeRequest(5, TimeUnit.SECONDS);
        assertTrue(req.getPath().contains("severity=error"));
        assertTrue(req.getPath().contains("code=UNKNOWN_SHIFT"));
        assertTrue(req.getPath().contains("page=1"));
    }

    @Test
    public void tanpa_filter_parameter_tidak_dikirim() throws Exception {
        server.enqueue(new MockResponse().setBody(HALAMAN_1));
        BlockingQueue<Result<Paged<AnomalyItem>>> antrean = new LinkedBlockingQueue<>();

        repo.daftar(null, null, 2, antrean::add);

        antrean.poll(5, TimeUnit.SECONDS);
        RecordedRequest req = server.takeRequest(5, TimeUnit.SECONDS);
        assertTrue(!req.getPath().contains("severity="));
        assertTrue(!req.getPath().contains("code="));
        assertTrue(req.getPath().contains("page=2"));
    }

    @Test
    public void balasan_memetakan_kode_severity_dan_lokasi() throws Exception {
        server.enqueue(new MockResponse().setBody(HALAMAN_1));
        BlockingQueue<Result<Paged<AnomalyItem>>> antrean = new LinkedBlockingQueue<>();

        repo.daftar(null, null, 1, antrean::add);

        Paged<AnomalyItem> p = ((Result.Success<Paged<AnomalyItem>>) antrean.poll(5, TimeUnit.SECONDS)).getData();
        AnomalyItem a = p.data().get(0);
        assertEquals("UNKNOWN_SHIFT", a.code().value());
        assertEquals("Shift Tidak Dikenal", a.code().label());
        assertEquals("error", a.severity().value());
        assertEquals(Integer.valueOf(170), a.excelRow());
        assertEquals("Sheet 07", a.sheetName());
    }

    @Test
    public void server_error_menjadi_result_error() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(422));
        BlockingQueue<Result<Paged<AnomalyItem>>> antrean = new LinkedBlockingQueue<>();

        repo.daftar("salah", null, 1, antrean::add);

        Result<Paged<AnomalyItem>> hasil = antrean.poll(5, TimeUnit.SECONDS);
        assertTrue(hasil instanceof Result.Error);
        assertEquals(422, ((Result.Error<Paged<AnomalyItem>>) hasil).getHttpCode());
    }
}

package com.adrnhvis.mechanicutilization.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.adrnhvis.mechanicutilization.model.response.Paged;
import com.adrnhvis.mechanicutilization.model.response.RunDetail;
import com.adrnhvis.mechanicutilization.model.response.RunResultItem;
import com.adrnhvis.mechanicutilization.model.response.RunSummary;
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
 * RunRepository terhadap server mock: paginasi, detail, dan pemetaan error HTTP.
 */
public class RunRepositoryTest {

    private static final String HALAMAN_1 = "{\"data\":[{\"id\":6,\"status\":{\"value\":\"completed\",\"label\":\"Selesai\"},"
            + "\"unit\":{\"value\":\"daily\",\"label\":\"Harian\"},\"date_from\":\"2026-09-01\",\"date_to\":\"2026-11-30\","
            + "\"n_points\":85,\"selected_k\":2,\"silhouette\":0.3833,\"quality_flag\":\"ok\",\"error\":null}],"
            + "\"links\":{},\"meta\":{\"current_page\":1,\"last_page\":2,\"total\":21}}";

    private MockWebServer server;
    private ApiService api;
    private RunRepository repo;

    @Before
    public void mulai() throws IOException {
        server = new MockWebServer();
        server.start();
        api = new Retrofit.Builder()
                .baseUrl(server.url("/"))
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ApiService.class);
        repo = new RunRepository(api);
    }

    @After
    public void selesai() throws IOException {
        server.shutdown();
    }

    @Test
    public void daftar_mengirim_nomor_halaman_dan_memetakan_meta() throws Exception {
        server.enqueue(new MockResponse().setBody(HALAMAN_1));
        BlockingQueue<Result<Paged<RunSummary>>> antrean = new LinkedBlockingQueue<>();

        repo.daftar(1, antrean::add);

        Result<Paged<RunSummary>> hasil = antrean.poll(5, TimeUnit.SECONDS);
        assertTrue(hasil instanceof Result.Success);
        Paged<RunSummary> p = ((Result.Success<Paged<RunSummary>>) hasil).getData();
        assertEquals(6, p.data().get(0).id());
        assertEquals(2, p.meta().lastPage());
        RecordedRequest req = server.takeRequest(5, TimeUnit.SECONDS);
        assertTrue(req.getPath().contains("page=1"));
    }

    @Test
    public void daftar_server_error_menjadi_result_error_dengan_kode() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(500));
        BlockingQueue<Result<Paged<RunSummary>>> antrean = new LinkedBlockingQueue<>();

        repo.daftar(1, antrean::add);

        Result<Paged<RunSummary>> hasil = antrean.poll(5, TimeUnit.SECONDS);
        assertTrue(hasil instanceof Result.Error);
        assertEquals(500, ((Result.Error<Paged<RunSummary>>) hasil).getHttpCode());
    }

    @Test
    public void detail_run_gagal_membawa_pesan_error() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"data\":{"
                + "\"run\":{\"id\":4,\"status\":{\"value\":\"failed\",\"label\":\"Gagal\"},"
                + "\"unit\":{\"value\":\"daily\",\"label\":\"Harian\"},\"date_from\":\"2026-09-01\","
                + "\"date_to\":\"2026-11-30\",\"n_points\":null,\"selected_k\":null,\"silhouette\":null,"
                + "\"quality_flag\":null,\"error\":{\"code\":\"NOT_ENOUGH_DATA\",\"message\":\"Data kurang\"}},"
                + "\"k_scores\":[],\"profiles\":[],\"recommendations\":[],\"disclaimer\":\"Estimasi.\"}}"));
        BlockingQueue<Result<RunDetail>> antrean = new LinkedBlockingQueue<>();

        repo.detail(4, antrean::add);

        Result<RunDetail> hasil = antrean.poll(5, TimeUnit.SECONDS);
        assertTrue(hasil instanceof Result.Success);
        RunDetail d = ((Result.Success<RunDetail>) hasil).getData();
        assertEquals("Data kurang", d.run().error().message());
        assertTrue(d.profiles().isEmpty());
        RecordedRequest req = server.takeRequest(5, TimeUnit.SECONDS);
        assertTrue(req.getPath().endsWith("/clustering-runs/4"));
    }

    @Test
    public void detail_404_menjadi_result_error() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(404));
        BlockingQueue<Result<RunDetail>> antrean = new LinkedBlockingQueue<>();

        repo.detail(99, antrean::add);

        Result<RunDetail> hasil = antrean.poll(5, TimeUnit.SECONDS);
        assertTrue(hasil instanceof Result.Error);
        assertEquals(404, ((Result.Error<RunDetail>) hasil).getHttpCode());
    }

    @Test
    public void hasil_run_meminta_endpoint_results_dengan_halaman() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"data\":[{\"id\":59,"
                + "\"period_key\":\"2026-09-01\",\"period_start\":\"2026-09-01\","
                + "\"period_end\":\"2026-09-01\",\"label\":{\"value\":\"puncak\",\"label\":\"Puncak\"},"
                + "\"feature_values\":[10,5250],\"silhouette_sample\":0.1389,"
                + "\"distance_to_centroid\":2.4482,\"is_censored\":false,\"is_outlier\":false}],"
                + "\"links\":{},\"meta\":{\"current_page\":2,\"last_page\":2,\"total\":85}}"));

        retrofit2.Response<Paged<RunResultItem>> respons = api.runResults(6, 2).execute();

        assertTrue(respons.isSuccessful());
        assertEquals("puncak", respons.body().data().get(0).label().value());
        RecordedRequest req = server.takeRequest(5, TimeUnit.SECONDS);
        assertEquals("/api/v1/clustering-runs/6/results?page=2", req.getPath());
    }
}

package com.adrnhvis.mechanicutilization.ui.runs;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.Observer;

import com.adrnhvis.mechanicutilization.model.response.RunResultItem;
import com.adrnhvis.mechanicutilization.network.ApiService;
import com.adrnhvis.mechanicutilization.repository.RunRepository;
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

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Pemuatan titik hasil untuk grafik sebaran: semua halaman digabung, rotasi tidak memuat
 * ulang, dan pilihan sumbu tidak memicu permintaan.
 */
@RunWith(RobolectricTestRunner.class)
public class ScatterViewModelTest {

    @Rule
    public InstantTaskExecutorRule instantTaskExecutor = new InstantTaskExecutorRule();

    private MockWebServer server;
    private ScatterViewModel viewModel;
    private final AtomicReference<Result<List<RunResultItem>>> terakhir = new AtomicReference<>();
    private CountDownLatch latch;
    private int tungguJumlah;

    @Before
    public void mulai() throws Exception {
        server = new MockWebServer();
        server.start();
        ApiService api = new Retrofit.Builder()
                .baseUrl(server.url("/"))
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ApiService.class);
        viewModel = new ScatterViewModel(new RunRepository(api), 6);
        viewModel.getTitik().observeForever(new Observer<Result<List<RunResultItem>>>() {
            @Override
            public void onChanged(Result<List<RunResultItem>> hasil) {
                terakhir.set(hasil);
                if (latch != null && hasil instanceof Result.Success
                        && ((Result.Success<List<RunResultItem>>) hasil).getData().size() == tungguJumlah) {
                    latch.countDown();
                }
            }
        });
    }

    @After
    public void selesai() throws Exception {
        server.shutdown();
    }

    private List<RunResultItem> tungguSelesai(int jumlah) throws InterruptedException {
        tungguJumlah = jumlah;
        latch = new CountDownLatch(1);
        if (terakhir.get() instanceof Result.Success
                && ((Result.Success<List<RunResultItem>>) terakhir.get()).getData().size() == jumlah) {
            return ((Result.Success<List<RunResultItem>>) terakhir.get()).getData();
        }
        assertTrue("titik tidak tiba", latch.await(5, TimeUnit.SECONDS));
        return ((Result.Success<List<RunResultItem>>) terakhir.get()).getData();
    }

    private static String halaman(int nomor, int terakhir, int... ids) {
        StringBuilder data = new StringBuilder();
        for (int i = 0; i < ids.length; i++) {
            if (i > 0) data.append(',');
            data.append("{\"id\":").append(ids[i])
                    .append(",\"period_key\":\"2026-09-01\",\"period_start\":\"2026-09-01\","
                            + "\"period_end\":\"2026-09-01\","
                            + "\"label\":{\"value\":\"puncak\",\"label\":\"Puncak\"},"
                            + "\"feature_values\":[10,5250],\"silhouette_sample\":0.1389,"
                            + "\"distance_to_centroid\":2.4482,\"is_censored\":false,\"is_outlier\":false}");
        }
        return "{\"data\":[" + data + "],\"links\":{},\"meta\":{\"current_page\":" + nomor
                + ",\"last_page\":" + terakhir + ",\"total\":" + (ids.length * terakhir) + "}}";
    }

    @Test
    public void memuat_semua_halaman() throws Exception {
        server.enqueue(new MockResponse().setBody(halaman(1, 2, 59, 60)));
        server.enqueue(new MockResponse().setBody(halaman(2, 2, 61)));

        viewModel.mulai();
        List<RunResultItem> titik = tungguSelesai(3);

        assertEquals(3, titik.size());
        assertEquals(61, titik.get(2).id());
        RecordedRequest pertama = server.takeRequest();
        RecordedRequest kedua = server.takeRequest();
        assertEquals("/api/v1/clustering-runs/6/results?page=1", pertama.getPath());
        assertEquals("/api/v1/clustering-runs/6/results?page=2", kedua.getPath());
    }

    @Test
    public void rotasi_dan_ganti_sumbu_tidak_memanggil_server() throws Exception {
        server.enqueue(new MockResponse().setBody(halaman(1, 1, 59, 60)));
        viewModel.mulai();
        tungguSelesai(2);

        viewModel.mulai();
        viewModel.setSumbuX(2);
        viewModel.setSumbuY(0);

        assertEquals(2, viewModel.getSumbuX());
        assertEquals(0, viewModel.getSumbuY());
        assertEquals(1, server.getRequestCount());
    }
}

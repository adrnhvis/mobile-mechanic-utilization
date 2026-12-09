package com.adrnhvis.mechanicutilization.ui.runs;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.Observer;

import com.adrnhvis.mechanicutilization.model.response.RunSummary;
import com.adrnhvis.mechanicutilization.network.ApiService;
import com.adrnhvis.mechanicutilization.repository.RunRepository;
import com.adrnhvis.mechanicutilization.util.Result;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;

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
 * Paginasi Riwayat Run (AC-M-08): halaman berikutnya ditambahkan ke daftar, bukan menggantinya.
 * Dijalankan di Robolectric karena LiveData membutuhkan main looper. Panggilan jaringan bersifat
 * asinkron, sehingga tiap langkah menunggu hasil Success dengan jumlah item yang diharapkan.
 */
@RunWith(RobolectricTestRunner.class)
public class RunListViewModelTest {

    @Rule
    public InstantTaskExecutorRule instantTaskExecutor = new InstantTaskExecutorRule();

    private MockWebServer server;
    private RunListViewModel viewModel;
    private final AtomicReference<Result<List<RunSummary>>> terakhir = new AtomicReference<>();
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
        viewModel = new RunListViewModel(new RunRepository(api));
        viewModel.getDaftar().observeForever(new Observer<Result<List<RunSummary>>>() {
            @Override
            public void onChanged(Result<List<RunSummary>> hasil) {
                terakhir.set(hasil);
                if (latch != null && hasil instanceof Result.Success
                        && ((Result.Success<List<RunSummary>>) hasil).getData().size() == tungguJumlah) {
                    latch.countDown();
                }
            }
        });
    }

    @After
    public void selesai() throws Exception {
        server.shutdown();
    }

    /** Menunggu daftar Success dengan jumlah item tertentu. */
    private List<RunSummary> tungguDaftar(int jumlah) throws InterruptedException {
        tungguJumlah = jumlah;
        latch = new CountDownLatch(1);
        if (terakhir.get() instanceof Result.Success
                && ((Result.Success<List<RunSummary>>) terakhir.get()).getData().size() == jumlah) {
            return ((Result.Success<List<RunSummary>>) terakhir.get()).getData();
        }
        assertTrue("daftar dengan " + jumlah + " item tidak tiba", latch.await(5, TimeUnit.SECONDS));
        return ((Result.Success<List<RunSummary>>) terakhir.get()).getData();
    }

    private static String halaman(int nomor, int terakhir, int... ids) {
        StringBuilder data = new StringBuilder();
        for (int i = 0; i < ids.length; i++) {
            if (i > 0) data.append(',');
            data.append("{\"id\":").append(ids[i])
                    .append(",\"status\":{\"value\":\"completed\",\"label\":\"Selesai\"},")
                    .append("\"unit\":{\"value\":\"daily\",\"label\":\"Harian\"},")
                    .append("\"date_from\":\"2026-09-01\",\"date_to\":\"2026-11-30\",")
                    .append("\"n_points\":85,\"selected_k\":2,\"silhouette\":0.38,")
                    .append("\"quality_flag\":\"ok\",\"error\":null}");
        }
        return "{\"data\":[" + data + "],\"links\":{},\"meta\":{\"current_page\":" + nomor
                + ",\"last_page\":" + terakhir + ",\"total\":" + (ids.length * terakhir) + "}}";
    }

    @Test
    public void halaman_berikutnya_ditambahkan_ke_daftar() throws Exception {
        server.enqueue(new MockResponse().setBody(halaman(1, 2, 7, 6)));
        server.enqueue(new MockResponse().setBody(halaman(2, 2, 5, 4)));

        viewModel.mulai();
        assertEquals(2, tungguDaftar(2).size());

        viewModel.muatBerikutnya();
        List<RunSummary> gabungan = tungguDaftar(4);
        assertEquals(7, gabungan.get(0).id());
        assertEquals(4, gabungan.get(3).id());
    }

    @Test
    public void halaman_terakhir_tidak_meminta_halaman_baru() throws Exception {
        server.enqueue(new MockResponse().setBody(halaman(1, 1, 7)));

        viewModel.mulai();
        tungguDaftar(1);
        viewModel.muatBerikutnya();

        assertEquals(1, server.getRequestCount());
    }

    @Test
    public void rotasi_tidak_memanggil_server_ulang() throws Exception {
        server.enqueue(new MockResponse().setBody(halaman(1, 1, 7)));

        viewModel.mulai();
        tungguDaftar(1);

        // Activity dibuat ulang (rotasi) memanggil mulai() pada ViewModel yang sama (AC-M-12).
        viewModel.mulai();

        assertEquals(1, server.getRequestCount());
    }

    @Test
    public void segarkan_mengosongkan_daftar_lalu_memuat_halaman_pertama() throws Exception {
        server.enqueue(new MockResponse().setBody(halaman(1, 2, 7, 6)));
        server.enqueue(new MockResponse().setBody(halaman(2, 2, 5, 4)));
        server.enqueue(new MockResponse().setBody(halaman(1, 2, 7, 6)));

        viewModel.mulai();
        tungguDaftar(2);
        viewModel.muatBerikutnya();
        tungguDaftar(4);
        viewModel.segarkan();

        assertEquals(2, tungguDaftar(2).size());
        assertEquals(3, server.getRequestCount());
    }
}

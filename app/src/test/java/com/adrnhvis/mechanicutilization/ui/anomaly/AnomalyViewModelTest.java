package com.adrnhvis.mechanicutilization.ui.anomaly;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.Observer;

import com.adrnhvis.mechanicutilization.model.response.AnomalyItem;
import com.adrnhvis.mechanicutilization.network.ApiService;
import com.adrnhvis.mechanicutilization.repository.AnomalyRepository;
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
 * Filter Anomali (AC-M-10) dan pertahanan rotasi (AC-M-12): rotasi tidak memanggil server ulang,
 * mengganti filter memuat dari halaman 1 dengan query yang benar, dan nilai filter yang sama
 * tidak memicu permintaan baru.
 */
@RunWith(RobolectricTestRunner.class)
public class AnomalyViewModelTest {

    @Rule
    public InstantTaskExecutorRule instantTaskExecutor = new InstantTaskExecutorRule();

    private MockWebServer server;
    private AnomalyViewModel viewModel;
    private final AtomicReference<Result<List<AnomalyItem>>> terakhir = new AtomicReference<>();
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
        viewModel = new AnomalyViewModel(new AnomalyRepository(api));
        viewModel.getDaftar().observeForever(new Observer<Result<List<AnomalyItem>>>() {
            @Override
            public void onChanged(Result<List<AnomalyItem>> hasil) {
                terakhir.set(hasil);
                if (latch != null && hasil instanceof Result.Success
                        && ((Result.Success<List<AnomalyItem>>) hasil).getData().size() == tungguJumlah) {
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
    private List<AnomalyItem> tungguDaftar(int jumlah) throws InterruptedException {
        tungguJumlah = jumlah;
        latch = new CountDownLatch(1);
        if (terakhir.get() instanceof Result.Success
                && ((Result.Success<List<AnomalyItem>>) terakhir.get()).getData().size() == jumlah) {
            return ((Result.Success<List<AnomalyItem>>) terakhir.get()).getData();
        }
        assertTrue("daftar dengan " + jumlah + " item tidak tiba", latch.await(5, TimeUnit.SECONDS));
        return ((Result.Success<List<AnomalyItem>>) terakhir.get()).getData();
    }

    private static String halaman(int nomor, int terakhir, int... ids) {
        StringBuilder data = new StringBuilder();
        for (int i = 0; i < ids.length; i++) {
            if (i > 0) data.append(',');
            data.append("{\"id\":").append(ids[i])
                    .append(",\"code\":{\"value\":\"UNKNOWN_SHIFT\",\"label\":\"Shift Tidak Dikenal\"},")
                    .append("\"severity\":{\"value\":\"error\",\"label\":\"Error\"},")
                    .append("\"sheet_name\":\"Sheet 07\",\"excel_row\":170,")
                    .append("\"work_date\":\"2026-11-07\",\"message\":\"Nilai shift S4 tidak dikenal\"}");
        }
        return "{\"data\":[" + data + "],\"links\":{},\"meta\":{\"current_page\":" + nomor
                + ",\"last_page\":" + terakhir + ",\"total\":" + (ids.length * terakhir) + "}}";
    }

    @Test
    public void rotasi_tidak_memanggil_server_ulang() throws Exception {
        server.enqueue(new MockResponse().setBody(halaman(1, 1, 1)));

        viewModel.mulai();
        tungguDaftar(1);

        // Activity dibuat ulang (rotasi) memanggil mulai() pada ViewModel yang sama.
        viewModel.mulai();

        assertEquals(1, server.getRequestCount());
    }

    @Test
    public void ubah_severity_memuat_halaman_pertama_dengan_query() throws Exception {
        server.enqueue(new MockResponse().setBody(halaman(1, 2, 1, 2)));
        viewModel.mulai();
        tungguDaftar(2);

        server.enqueue(new MockResponse().setBody(halaman(1, 1, 3)));
        viewModel.ubahSeverity("error");
        tungguDaftar(1);

        RecordedRequest awal = server.takeRequest();
        RecordedRequest filter = server.takeRequest();
        assertEquals("/api/v1/anomalies?page=1", awal.getPath());
        assertEquals("/api/v1/anomalies?severity=error&page=1", filter.getPath());
    }

    @Test
    public void filter_sama_tidak_memanggil_server_ulang() throws Exception {
        server.enqueue(new MockResponse().setBody(halaman(1, 1, 1)));
        viewModel.mulai();
        tungguDaftar(1);

        // Nilai filter masih bawaan (null): tidak boleh ada permintaan baru.
        viewModel.ubahSeverity(null);
        viewModel.ubahKode(null);
        assertEquals(1, server.getRequestCount());

        server.enqueue(new MockResponse().setBody(halaman(1, 1, 1)));
        viewModel.ubahSeverity("error");
        tungguDaftar(1);
        viewModel.ubahSeverity("error");
        viewModel.ubahSeverity("error");

        assertEquals(2, server.getRequestCount());
    }

    @Test
    public void ubah_kode_mengirim_kode_dan_mereset_ke_halaman_pertama() throws Exception {
        server.enqueue(new MockResponse().setBody(halaman(1, 2, 1, 2)));
        server.enqueue(new MockResponse().setBody(halaman(2, 2, 3, 4)));
        viewModel.mulai();
        tungguDaftar(2);
        viewModel.muatBerikutnya();
        tungguDaftar(4);

        server.enqueue(new MockResponse().setBody(halaman(1, 1, 5)));
        viewModel.ubahKode("UNKNOWN_SHIFT");
        tungguDaftar(1);

        RecordedRequest halaman1 = server.takeRequest();
        RecordedRequest halaman2 = server.takeRequest();
        RecordedRequest filterKode = server.takeRequest();
        assertEquals("/api/v1/anomalies?page=1", halaman1.getPath());
        assertEquals("/api/v1/anomalies?page=2", halaman2.getPath());
        assertEquals("/api/v1/anomalies?code=UNKNOWN_SHIFT&page=1", filterKode.getPath());
    }
}

package com.adrnhvis.mechanicutilization.ui.dashboard;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.adrnhvis.mechanicutilization.App;
import com.adrnhvis.mechanicutilization.R;
import com.adrnhvis.mechanicutilization.databinding.ActivityDashboardBinding;
import com.adrnhvis.mechanicutilization.model.response.DashboardMetrics;
import com.adrnhvis.mechanicutilization.model.response.DashboardMetrics.ShiftStat;
import com.adrnhvis.mechanicutilization.network.ApiClient;
import com.adrnhvis.mechanicutilization.repository.AuthRepository;
import com.adrnhvis.mechanicutilization.repository.DashboardRepository;
import com.adrnhvis.mechanicutilization.ui.login.LoginActivity;
import com.adrnhvis.mechanicutilization.util.Formatter;
import com.adrnhvis.mechanicutilization.util.InsetsHelper;
import com.adrnhvis.mechanicutilization.util.Result;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Map;

/**
 * Dashboard utama (PRD §4.2). Angka selalu dari server; layar ini tidak menghitung apa pun.
 */
public class DashboardActivity extends AppCompatActivity {

    private static final String[] NAMA_BULAN = {
            "Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    };

    private DashboardViewModel viewModel;
    private ActivityDashboardBinding binding;
    private MechanicAdapter mechanicAdapter;
    private boolean menyiapkanSpinner = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDashboardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        InsetsHelper.terapkanSystemBars(binding.getRoot());
        setTitle(R.string.dashboard_title);

        DashboardRepository repository = new DashboardRepository(ApiClient.service());
        viewModel = new ViewModelProvider(this, new DashboardViewModel.Factory(repository))
                .get(DashboardViewModel.class);

        mechanicAdapter = new MechanicAdapter();
        binding.rvMechanics.setLayoutManager(new LinearLayoutManager(this));
        binding.rvMechanics.setAdapter(mechanicAdapter);

        binding.swipeRefresh.setOnRefreshListener(viewModel::muatUlang);
        binding.state.stateRetry.setOnClickListener(v -> viewModel.muatUlang());
        // Banner anomali membuka daftar anomali (PRD §4.2).
        binding.tvAnomaly.setOnClickListener(v ->
                startActivity(new Intent(this, com.adrnhvis.mechanicutilization.ui.anomaly.AnomalyActivity.class)));

        siapkanSpinner();

        viewModel.getHasil().observe(this, this::tampilkan);
        Calendar hariIni = Calendar.getInstance();
        viewModel.mulaiDenganPeriode(hariIni.get(Calendar.YEAR), hariIni.get(Calendar.MONTH) + 1);
    }

    private void siapkanSpinner() {
        int tahunSekarang = Calendar.getInstance().get(Calendar.YEAR);
        List<String> tahun = new ArrayList<>();
        for (int y = tahunSekarang; y >= tahunSekarang - 4; y--) {
            tahun.add(String.valueOf(y));
        }
        AutoCompleteTextView ddTahun = binding.ddYear;
        ddTahun.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, tahun));

        List<String> bulan = new ArrayList<>();
        bulan.add(getString(R.string.dashboard_all_months));
        for (String nama : NAMA_BULAN) {
            bulan.add(nama);
        }
        AutoCompleteTextView ddBulan = binding.ddMonth;
        ddBulan.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, bulan));

        ddTahun.setOnItemClickListener((parent, view, pos, id) -> ubahDariSpinner());
        ddBulan.setOnItemClickListener((parent, view, pos, id) -> ubahDariSpinner());

        // Nilai awal diisi setelah ViewModel menerima periode (lihat tampilkan()).
    }

    private void ubahDariSpinner() {
        if (menyiapkanSpinner) {
            return;
        }
        int tahunDipilih = Integer.parseInt(binding.ddYear.getText().toString());
        String bulanTeks = binding.ddMonth.getText().toString();
        Integer bulanDipilih = bulanDariTeks(bulanTeks);
        viewModel.ubahPeriode(tahunDipilih, bulanDipilih);
    }

    /** null untuk "Semua bulan". */
    @Nullable
    private Integer bulanDariTeks(String teks) {
        for (int i = 0; i < NAMA_BULAN.length; i++) {
            if (NAMA_BULAN[i].equals(teks)) {
                return i + 1;
            }
        }
        return null;
    }

    private void tampilkan(Result<DashboardMetrics> hasil) {
        if (hasil instanceof Result.Loading) {
            // Tarik-untuk-segarkan sudah menampilkan indikatornya sendiri; yang lain disembunyikan.
            if (!binding.swipeRefresh.isRefreshing()) {
                binding.content.setVisibility(View.GONE);
                tampilStatus(true, null);
            }
            return;
        }

        binding.swipeRefresh.setRefreshing(false);

        if (hasil instanceof Result.Error) {
            binding.content.setVisibility(View.GONE);
            Result.Error<DashboardMetrics> error = (Result.Error<DashboardMetrics>) hasil;
            if (error.getHttpCode() == 401) {
                // Sesi habis: kembali ke Login tanpa menampilkan pesan di sini.
                kembaliKeLogin();
                return;
            }
            tampilStatus(false, pesanError(error.getHttpCode()));
            return;
        }

        DashboardMetrics data = ((Result.Success<DashboardMetrics>) hasil).getData();
        isiPeriode();
        isiLabelPeriode(data);

        // Periode tanpa data tetap harus punya state kosong (PRD §4, AC-M-11).
        if (tidakAdaData(data)) {
            binding.content.setVisibility(View.GONE);
            tampilkanKosong(getString(R.string.state_empty));
            return;
        }

        tampilStatus(false, null);
        isiData(data);
        binding.content.setVisibility(View.VISIBLE);
    }

    /** Menampilkan pesan loading, error, atau menyembunyikannya. */
    private void tampilStatus(boolean memuat, @Nullable String pesanError) {
        binding.state.stateIcon.setVisibility(View.GONE);
        binding.state.stateProgress.setVisibility(memuat ? View.VISIBLE : View.GONE);
        binding.state.stateMessage.setVisibility(memuat || pesanError != null ? View.VISIBLE : View.GONE);
        binding.state.stateRetry.setVisibility(pesanError != null ? View.VISIBLE : View.GONE);
        binding.state.stateMessage.setText(memuat ? getString(R.string.state_loading) : pesanError);
    }

    /** State kosong: ikon + teks, tanpa tombol Coba lagi (PRD §4). */
    private void tampilkanKosong(String pesan) {
        binding.state.stateIcon.setVisibility(View.VISIBLE);
        binding.state.stateProgress.setVisibility(View.GONE);
        binding.state.stateMessage.setVisibility(View.VISIBLE);
        binding.state.stateMessage.setText(pesan);
        binding.state.stateRetry.setVisibility(View.GONE);
    }

    /** True bila server tidak mengirim angka maupun mekanik untuk periode ini. */
    private static boolean tidakAdaData(DashboardMetrics d) {
        boolean adaAngka = d.billedMinutes() != null || d.recordedMinutes() != null
                || d.utilizationBp() != null || d.moDone() != null || d.moPending() != null;
        boolean adaMekanik = d.perMechanic() != null && !d.perMechanic().isEmpty();
        return !adaAngka && !adaMekanik;
    }

    private String pesanError(int kode) {
        if (kode == 0) {
            return getString(R.string.login_error_network);
        }
        return getString(R.string.error_generic, kode);
    }

    private void isiPeriode() {
        menyiapkanSpinner = true;
        binding.ddYear.setText(String.valueOf(viewModel.getTahun()), false);
        Integer bulan = viewModel.getBulan();
        binding.ddMonth.setText(bulan == null ? getString(R.string.dashboard_all_months) : NAMA_BULAN[bulan - 1], false);
        menyiapkanSpinner = false;
    }

    /** Label periode tampil juga saat state kosong, di luar isi layar. */
    private void isiLabelPeriode(DashboardMetrics d) {
        if (d.period() == null) {
            binding.tvPeriod.setText(Formatter.DASH);
        } else {
            binding.tvPeriod.setText(d.period().label() + " · " + d.period().days() + " hari");
        }
    }

    private void isiData(DashboardMetrics d) {
        binding.kpiUtilization.setText(Formatter.basisPointKePersen(d.utilizationBp()));
        binding.kpiEfficiency.setText(Formatter.basisPointKePersen(d.efficiencyBp()));
        binding.kpiIdle.setText(Formatter.menitKeJam(d.idleMinutes()));
        binding.kpiValue.setText(Formatter.rupiahRingkas(d.valueRecordedRupiah()));

        binding.tvMoDetail.setText(buatRingkasanMo(d));
        binding.tvShift.setText(buatTabelShift(d.perShift()));

        mechanicAdapter.submitList(d.perMechanic());

        int jumlahAnomali = jumlahAnomali(d.anomalyCounts());
        binding.tvAnomaly.setText(jumlahAnomali == 0
                ? getString(R.string.anomaly_none)
                : getString(R.string.anomaly_banner, jumlahAnomali));
    }

    private String buatRingkasanMo(DashboardMetrics d) {
        StringBuilder sb = new StringBuilder();
        sb.append("Selesai ").append(d.moDone() == null ? Formatter.DASH : d.moDone());
        sb.append(" · Pending ").append(d.moPending() == null ? Formatter.DASH : d.moPending());
        Map<String, Integer> rincian = d.moPendingBreakdown();
        if (rincian != null) {
            sb.append("\nTunggu part ").append(rincian.getOrDefault("waiting_part", 0));
            sb.append(" · Pindah job ").append(rincian.getOrDefault("move_job", 0));
            sb.append(" · Hand over ").append(rincian.getOrDefault("hand_over", 0));
            sb.append(" · Tanpa kata kunci ").append(rincian.getOrDefault("no_keyword", 0));
        }
        return sb.toString();
    }

    /** Tiga baris shift; kunci API diterjemahkan di sini (PRD §4.2). */
    private String buatTabelShift(Map<String, ShiftStat> perShift) {
        if (perShift == null) {
            return Formatter.DASH;
        }
        StringBuilder sb = new StringBuilder();
        tambahBarisShift(sb, getString(R.string.shift_morning), perShift.get("morning"));
        tambahBarisShift(sb, getString(R.string.shift_evening), perShift.get("evening"));
        tambahBarisShift(sb, getString(R.string.shift_overnight), perShift.get("overnight"));
        return sb.toString().trim();
    }

    private void tambahBarisShift(StringBuilder sb, String nama, ShiftStat s) {
        sb.append(String.format("%-6s", nama));
        if (s == null) {
            sb.append(Formatter.DASH).append('\n');
            return;
        }
        sb.append(Formatter.menitKeJam(s.billed())).append("  ")
                .append(Formatter.basisPointKePersen(s.utilizationBp())).append('\n');
    }

    private int jumlahAnomali(Map<String, Integer> counts) {
        if (counts == null) {
            return 0;
        }
        int total = 0;
        for (Integer n : counts.values()) {
            total += n == null ? 0 : n;
        }
        return total;
    }

    private void kembaliKeLogin() {
        Intent intent = new Intent(this, LoginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_dashboard, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_runs) {
            startActivity(new Intent(this, com.adrnhvis.mechanicutilization.ui.runs.RunListActivity.class));
            return true;
        }
        if (item.getItemId() == R.id.action_anomaly) {
            startActivity(new Intent(this, com.adrnhvis.mechanicutilization.ui.anomaly.AnomalyActivity.class));
            return true;
        }
        if (item.getItemId() == R.id.action_logout) {
            new AuthRepository(App.tokens(), ApiClient.service()).logout(this::kembaliKeLogin);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}

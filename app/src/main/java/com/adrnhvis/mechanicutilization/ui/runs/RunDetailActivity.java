package com.adrnhvis.mechanicutilization.ui.runs;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.adrnhvis.mechanicutilization.R;
import com.adrnhvis.mechanicutilization.databinding.ActivityRunDetailBinding;
import com.adrnhvis.mechanicutilization.model.response.RunDetail;
import com.adrnhvis.mechanicutilization.model.response.RunSummary;
import com.adrnhvis.mechanicutilization.network.ApiClient;
import com.adrnhvis.mechanicutilization.repository.RunRepository;
import com.adrnhvis.mechanicutilization.ui.login.LoginActivity;
import com.adrnhvis.mechanicutilization.util.Formatter;
import com.adrnhvis.mechanicutilization.ui.BottomNavHelper;
import com.adrnhvis.mechanicutilization.util.InsetsHelper;
import com.adrnhvis.mechanicutilization.util.Result;

/**
 * Detail satu run (PRD §4.4). Aturan tampilan:
 * - disclaimer dari API selalu tampil;
 * - run gagal hanya menampilkan pesan error;
 * - run antri atau berjalan hanya menampilkan pesan diproses;
 * - banner lemah hanya untuk run selesai dengan quality_flag weak.
 */
public class RunDetailActivity extends AppCompatActivity {

    public static final String EXTRA_RUN_ID = "run_id";

    private RunDetailViewModel viewModel;
    private ActivityRunDetailBinding binding;
    private ProfileAdapter profileAdapter;
    private RecommendationAdapter recommendationAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRunDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        InsetsHelper.terapkanSystemBars(binding.getRoot());
        setSupportActionBar(binding.toolbar);
        setTitle(R.string.run_detail_title);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        int runId = getIntent().getIntExtra(EXTRA_RUN_ID, -1);
        RunRepository repository = new RunRepository(ApiClient.service());
        viewModel = new ViewModelProvider(this, new RunDetailViewModel.Factory(repository, runId))
                .get(RunDetailViewModel.class);

        binding.state.stateRetry.setOnClickListener(v -> viewModel.muatUlang());

        profileAdapter = new ProfileAdapter();
        recommendationAdapter = new RecommendationAdapter();
        binding.rvProfiles.setLayoutManager(new LinearLayoutManager(this));
        binding.rvProfiles.setAdapter(profileAdapter);
        binding.rvRecommendations.setLayoutManager(new LinearLayoutManager(this));
        binding.rvRecommendations.setAdapter(recommendationAdapter);

        viewModel.getDetail().observe(this, this::tampilkan);
        viewModel.mulai();
    }

    private void tampilkan(Result<RunDetail> hasil) {
        if (hasil instanceof Result.Loading) {
            binding.content.setVisibility(View.GONE);
            tampilStatus(true, null, false);
            return;
        }

        if (hasil instanceof Result.Error) {
            int kode = ((Result.Error<RunDetail>) hasil).getHttpCode();
            if (kode == 401) {
                kembaliKeLogin();
                return;
            }
            binding.content.setVisibility(View.GONE);
            tampilStatus(false, kode == 0
                    ? getString(R.string.login_error_network)
                    : getString(R.string.error_generic, kode), true);
            return;
        }

        RunDetail d = ((Result.Success<RunDetail>) hasil).getData();
        tampilStatus(false, null, false);
        binding.content.setVisibility(View.VISIBLE);
        isi(d);
    }

    private void isi(RunDetail d) {
        RunSummary.RunError error = d.run().error();
        String statusValue = d.run().status() == null ? "" : d.run().status().value();
        boolean selesai = "completed".equals(statusValue);

        binding.tvDisclaimer.setText(d.disclaimer() == null ? "" : d.disclaimer());

        binding.cardWeak.setVisibility(selesai && "weak".equals(d.run().qualityFlag()) ? View.VISIBLE : View.GONE);

        if (!selesai) {
            // Run gagal atau belum selesai: tidak ada angka untuk ditampilkan.
            binding.tvSummary.setText("");
            binding.tvKScoresTitle.setVisibility(View.GONE);
            binding.chartKScores.setVisibility(View.GONE);
            binding.tvKScores.setVisibility(View.GONE);
            binding.tvProfilesTitle.setVisibility(View.GONE);
            binding.rvProfiles.setVisibility(View.GONE);
            binding.tvRecommendTitle.setVisibility(View.GONE);
            binding.rvRecommendations.setVisibility(View.GONE);
            binding.btnScatter.setVisibility(View.GONE);
            if ("failed".equals(statusValue)) {
                // Run gagal: pesan error saja, tanpa tombol muat ulang.
                tampilStatus(false, error != null
                        ? getString(R.string.run_failed_message, error.message())
                        : getString(R.string.run_failed_default), false);
            } else {
                // Run antri atau berjalan: pengguna bisa memuat ulang.
                tampilStatus(false, getString(R.string.run_pending_message), true);
            }
            return;
        }
        tampilStatus(false, null, false);

        binding.tvKScoresTitle.setVisibility(View.VISIBLE);
        binding.chartKScores.setVisibility(View.VISIBLE);
        binding.tvKScores.setVisibility(View.VISIBLE);
        binding.tvProfilesTitle.setVisibility(View.VISIBLE);
        binding.rvProfiles.setVisibility(View.VISIBLE);
        binding.tvRecommendTitle.setVisibility(View.VISIBLE);
        binding.rvRecommendations.setVisibility(View.VISIBLE);

        binding.tvSummary.setText(getString(R.string.run_detail_summary,
                Formatter.tanggal(d.run().dateFrom()), Formatter.tanggal(d.run().dateTo()),
                angka(d.run().nPoints()), angka(d.run().selectedK()),
                Formatter.silhouette(d.run().silhouette())));

        binding.tvKScores.setText(buatTabelK(d));
        binding.chartKScores.setSkor(d.kScores());
        isiProfil(d);
        isiRekomendasi(d);

        binding.btnScatter.setVisibility(View.VISIBLE);
        java.util.ArrayList<String> fitur = d.run().usedFeatures() == null
                ? new java.util.ArrayList<>() : new java.util.ArrayList<>(d.run().usedFeatures());
        int idRun = d.run().id();
        binding.btnScatter.setOnClickListener(v -> {
            Intent intent = new Intent(this, ScatterActivity.class);
            intent.putExtra(EXTRA_RUN_ID, idRun);
            intent.putExtra(ScatterActivity.EXTRA_FEATURES, fitur);
            startActivity(intent);
        });
    }

    private static String angka(Integer nilai) {
        return nilai == null ? Formatter.DASH : String.valueOf(nilai);
    }

    private String buatTabelK(RunDetail d) {
        StringBuilder sb = new StringBuilder("k    silhouette   inertia\n");
        if (d.kScores() == null) {
            return sb.toString();
        }
        for (RunDetail.KScore s : d.kScores()) {
            sb.append(String.format("%-4d %-12s %s%s%n",
                    s.k(),
                    Formatter.silhouette(s.silhouette()),
                    s.inertia() == null ? Formatter.DASH : String.format("%.1f", s.inertia()),
                    s.isSelected() ? "  ✓" : ""));
        }
        return sb.toString();
    }

    private void isiProfil(RunDetail d) {
        profileAdapter.submitList(d.profiles() == null ? java.util.Collections.emptyList() : d.profiles());
    }

    private void isiRekomendasi(RunDetail d) {
        recommendationAdapter.submitList(
                d.recommendations() == null ? java.util.Collections.emptyList() : d.recommendations());
    }

    /** @param tombolCoba true untuk error jaringan atau server. */
    private void tampilStatus(boolean memuat, String pesan, boolean tombolCoba) {
        binding.state.stateIcon.setVisibility(View.GONE);
        binding.state.stateProgress.setVisibility(memuat ? View.VISIBLE : View.GONE);
        binding.state.stateMessage.setVisibility(memuat || pesan != null ? View.VISIBLE : View.GONE);
        binding.state.stateRetry.setVisibility(tombolCoba && pesan != null ? View.VISIBLE : View.GONE);
        binding.state.stateMessage.setText(memuat ? getString(R.string.state_loading) : pesan);
    }

    private void kembaliKeLogin() {
        Intent intent = new Intent(this, LoginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}

package com.adrnhvis.mechanicutilization.ui.runs;

import android.content.Intent;
import android.os.Bundle;
import android.graphics.Color;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.adrnhvis.mechanicutilization.R;
import com.adrnhvis.mechanicutilization.databinding.ActivityRunDetailBinding;
import com.adrnhvis.mechanicutilization.model.response.RunDetail;
import com.adrnhvis.mechanicutilization.model.response.RunSummary;
import com.adrnhvis.mechanicutilization.network.ApiClient;
import com.adrnhvis.mechanicutilization.repository.RunRepository;
import com.adrnhvis.mechanicutilization.ui.login.LoginActivity;
import com.adrnhvis.mechanicutilization.util.Formatter;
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRunDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setTitle(R.string.run_detail_title);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        int runId = getIntent().getIntExtra(EXTRA_RUN_ID, -1);
        RunRepository repository = new RunRepository(ApiClient.service());
        viewModel = new ViewModelProvider(this, new RunDetailViewModel.Factory(repository, runId))
                .get(RunDetailViewModel.class);

        binding.state.stateRetry.setOnClickListener(v -> viewModel.muatUlang());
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
            binding.tvKScores.setVisibility(View.GONE);
            binding.tvProfilesTitle.setVisibility(View.GONE);
            binding.containerProfiles.setVisibility(View.GONE);
            binding.tvRecommendTitle.setVisibility(View.GONE);
            binding.containerRecommend.setVisibility(View.GONE);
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
        binding.tvKScores.setVisibility(View.VISIBLE);
        binding.tvProfilesTitle.setVisibility(View.VISIBLE);
        binding.containerProfiles.setVisibility(View.VISIBLE);
        binding.tvRecommendTitle.setVisibility(View.VISIBLE);
        binding.containerRecommend.setVisibility(View.VISIBLE);

        binding.tvSummary.setText(
                "Rentang " + d.run().dateFrom() + " s.d. " + d.run().dateTo()
                        + "\nn = " + d.run().nPoints() + " hari · k terpilih = " + d.run().selectedK()
                        + " · silhouette " + Formatter.silhouette(d.run().silhouette()));

        binding.tvKScores.setText(buatTabelK(d));
        isiProfil(d);
        isiRekomendasi(d);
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
        binding.containerProfiles.removeAllViews();
        if (d.profiles() == null) {
            return;
        }
        for (RunDetail.Profile p : d.profiles()) {
            TextView tv = new TextView(this);
            tv.setTextAppearance(android.R.style.TextAppearance_Material_Body1);
            StringBuilder sb = new StringBuilder();
            sb.append(p.label() == null ? Formatter.DASH : p.label().label())
                    .append(" — ").append(p.memberCount()).append(" hari (")
                    .append(p.memberPercent()).append("%)\n");
            sb.append("Tersensor ").append(p.censoredPercent() == null ? Formatter.DASH : p.censoredPercent() + "%")
                    .append(" · VST dari default ").append(p.vstDefaultPercent() == null ? Formatter.DASH : p.vstDefaultPercent() + "%");
            if (p.vstDefaultWarning()) {
                sb.append("\n⚠ VST dari default di atas 30%");
            }
            tv.setText(sb.toString());
            tv.setPadding(0, 12, 0, 12);
            binding.containerProfiles.addView(tv);
        }
    }

    private void isiRekomendasi(RunDetail d) {
        binding.containerRecommend.removeAllViews();
        if (d.recommendations() == null) {
            return;
        }
        for (RunDetail.Recommendation r : d.recommendations()) {
            TextView tv = new TextView(this);
            tv.setTextAppearance(android.R.style.TextAppearance_Material_Body1);
            StringBuilder sb = new StringBuilder();
            sb.append(r.label() == null ? Formatter.DASH : r.label().label()).append('\n');
            sb.append("Kebutuhan ").append(Formatter.menitKeJam(
                    r.needHours() == null ? null : (int) Math.round(r.needHours() * 60))).append(" per hari\n");
            sb.append("Mekanik per hari ").append(r.mechanicsPerDay()).append(" · per shift ")
                    .append(r.mechanicsPerShift()).append('\n');
            sb.append("Kontrak ").append(r.contractMechanicsPerShift()).append(" per shift\n");
            sb.append(r.gapText() == null ? Formatter.DASH : r.gapText());
            tv.setText(sb.toString());
            tv.setTextColor(warnaGap(r.gapColor()));
            tv.setPadding(0, 12, 0, 12);
            binding.containerRecommend.addView(tv);
        }
    }

    /** Warna dari gap_color API: danger merah, success hijau, selain itu abu-abu. */
    private int warnaGap(String gapColor) {
        if ("danger".equals(gapColor)) {
            return Color.parseColor("#B3261E");
        }
        if ("success".equals(gapColor)) {
            return Color.parseColor("#2E7D32");
        }
        return Color.parseColor("#757575");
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

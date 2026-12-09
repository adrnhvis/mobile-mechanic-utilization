package com.adrnhvis.mechanicutilization.ui.runs;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.adrnhvis.mechanicutilization.R;
import com.adrnhvis.mechanicutilization.databinding.ActivityScatterBinding;
import com.adrnhvis.mechanicutilization.model.response.RunResultItem;
import com.adrnhvis.mechanicutilization.network.ApiClient;
import com.adrnhvis.mechanicutilization.repository.RunRepository;
import com.adrnhvis.mechanicutilization.ui.login.LoginActivity;
import com.adrnhvis.mechanicutilization.util.Formatter;
import com.adrnhvis.mechanicutilization.ui.BottomNavHelper;
import com.adrnhvis.mechanicutilization.util.InsetsHelper;
import com.adrnhvis.mechanicutilization.util.Result;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Grafik sebaran titik hasil run (PRD §10). Sumbu dipilih dari used_features run;
 * titik tersensor digambar sebagai lingkaran kosong (lihat ScatterView).
 */
public class ScatterActivity extends AppCompatActivity {

    public static final String EXTRA_FEATURES = "features";

    private ScatterViewModel viewModel;
    private ActivityScatterBinding binding;
    private List<RunResultItem> data = new ArrayList<>();
    private List<String> fitur = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityScatterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        InsetsHelper.terapkanSystemBars(binding.getRoot());
        setSupportActionBar(binding.toolbar);
        setTitle(R.string.scatter_title);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        int runId = getIntent().getIntExtra(RunDetailActivity.EXTRA_RUN_ID, -1);
        ArrayList<String> dariIntent = getIntent().getStringArrayListExtra(EXTRA_FEATURES);
        fitur = dariIntent == null ? new ArrayList<>() : dariIntent;

        RunRepository repository = new RunRepository(ApiClient.service());
        viewModel = new ViewModelProvider(this, new ScatterViewModel.Factory(repository, runId))
                .get(ScatterViewModel.class);

        if (fitur.size() < 2) {
            binding.state.stateIcon.setVisibility(View.GONE);
            binding.state.stateProgress.setVisibility(View.GONE);
            binding.state.stateMessage.setVisibility(View.VISIBLE);
            binding.state.stateMessage.setText(R.string.scatter_no_features);
            binding.state.stateRetry.setVisibility(View.GONE);
            return;
        }

        pasangDropdown();
        binding.scatter.setOnPointClickListener(this::tampilkanDetailTitik);
        binding.state.stateRetry.setOnClickListener(v -> viewModel.muatUlang());
        viewModel.getTitik().observe(this, this::tampilkan);
        viewModel.mulai();
    }

    private void pasangDropdown() {
        String[] label = new String[fitur.size()];
        for (int i = 0; i < fitur.size(); i++) {
            label[i] = fitur.get(i).replace('_', ' ');
        }
        binding.dropdownX.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, label));
        binding.dropdownY.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, label));
        binding.dropdownX.setText(label[Math.min(viewModel.getSumbuX(), label.length - 1)], false);
        binding.dropdownY.setText(label[Math.min(viewModel.getSumbuY(), label.length - 1)], false);
        binding.dropdownX.setOnItemClickListener((parent, view, position, id) -> {
            viewModel.setSumbuX(position);
            gambarUlang();
        });
        binding.dropdownY.setOnItemClickListener((parent, view, position, id) -> {
            viewModel.setSumbuY(position);
            gambarUlang();
        });
    }

    private void tampilkan(Result<List<RunResultItem>> hasil) {
        if (hasil instanceof Result.Loading) {
            binding.content.setVisibility(View.GONE);
            tampilStatus(true, null, false);
            return;
        }
        if (hasil instanceof Result.Error) {
            int kode = ((Result.Error<List<RunResultItem>>) hasil).getHttpCode();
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

        data = ((Result.Success<List<RunResultItem>>) hasil).getData();
        if (data == null) {
            data = new ArrayList<>();
        }
        tampilStatus(false, data.isEmpty() ? getString(R.string.scatter_empty) : null, false);
        binding.content.setVisibility(data.isEmpty() ? View.GONE : View.VISIBLE);
        gambarUlang();
    }

    private void gambarUlang() {
        binding.scatter.setData(data, viewModel.getSumbuX(), viewModel.getSumbuY());
        buatLegenda(binding.scatter.getLegenda());
    }

    private void buatLegenda(Map<String, Integer> legenda) {
        binding.containerLegend.removeAllViews();
        boolean pertama = true;
        for (Map.Entry<String, Integer> entri : legenda.entrySet()) {
            TextView tv = new TextView(this);
            tv.setTextAppearance(android.R.style.TextAppearance_Material_Body2);
            tv.setText(getString(R.string.scatter_legend_item, entri.getKey()));
            tv.setTextColor(entri.getValue() == null ? Color.BLACK : entri.getValue());
            android.widget.LinearLayout.LayoutParams params =
                    new android.widget.LinearLayout.LayoutParams(
                            android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                            android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
            if (!pertama) {
                params.setMarginStart((int) (12 * getResources().getDisplayMetrics().density));
            }
            tv.setLayoutParams(params);
            binding.containerLegend.addView(tv);
            pertama = false;
        }
    }

    /** Dialog detail satu titik: tanggal, cluster, silhouette, jarak, status, dan nilai fitur. */
    private void tampilkanDetailTitik(RunResultItem t) {
        String label = t.label() == null ? Formatter.DASH
                : (t.label().label() != null ? t.label().label() : t.label().value());
        StringBuilder isi = new StringBuilder(label);
        isi.append('\n').append(getString(R.string.scatter_detail_silhouette,
                Formatter.silhouette(t.silhouetteSample())));
        isi.append('\n').append(getString(R.string.scatter_detail_distance,
                Formatter.angkaRingkas(t.distanceToCentroid())));
        isi.append('\n').append(getString(R.string.scatter_detail_censored,
                getString(t.censored() ? R.string.scatter_yes : R.string.scatter_no)));
        isi.append('\n').append(getString(R.string.scatter_detail_outlier,
                getString(t.outlier() ? R.string.scatter_yes : R.string.scatter_no)));
        if (t.featureValues() != null) {
            for (int i = 0; i < t.featureValues().size(); i++) {
                String nama = i < fitur.size() ? fitur.get(i).replace('_', ' ') : Formatter.DASH;
                isi.append('\n').append(nama).append(": ")
                        .append(Formatter.angkaRingkas(t.featureValues().get(i)));
            }
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(Formatter.tanggal(t.periodStart()))
                .setMessage(isi.toString())
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    /** @param tombolCoba true untuk error jaringan atau server. */
    private void tampilStatus(boolean memuat, @Nullable String pesan, boolean tombolCoba) {
        binding.state.stateIcon.setVisibility(
                !memuat && pesan != null && !tombolCoba ? View.VISIBLE : View.GONE);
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

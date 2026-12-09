package com.adrnhvis.mechanicutilization.ui.anomaly;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.adrnhvis.mechanicutilization.R;
import com.adrnhvis.mechanicutilization.databinding.ActivityAnomalyBinding;
import com.adrnhvis.mechanicutilization.model.response.AnomalyItem;
import com.adrnhvis.mechanicutilization.network.ApiClient;
import com.adrnhvis.mechanicutilization.repository.AnomalyRepository;
import com.adrnhvis.mechanicutilization.ui.login.LoginActivity;
import com.adrnhvis.mechanicutilization.ui.BottomNavHelper;
import com.adrnhvis.mechanicutilization.util.InsetsHelper;
import com.adrnhvis.mechanicutilization.util.Result;

import java.util.List;

/**
 * Anomali data (PRD §4.5). Filter severity memakai ChipGroup; filter kode memakai dropdown.
 * Nilai yang dikirim ke server selalu kode asli (mis. UNKNOWN_SHIFT), label hanya untuk tampilan.
 */
public class AnomalyActivity extends AppCompatActivity {

    /** Indeks 0 = semua kode (null); indeks 1..7 sama dengan urutan array anomaly_code_labels. */
    private static final String[] KODE = {
            null, "HEADER_NOT_FOUND", "UNKNOWN_SHIFT", "UNKNOWN_MECHANIC", "MISSING_START_OR_FINISH",
            "NEGATIVE_DURATION", "HOURS_WITHOUT_MO", "EXCEEDS_MAX_SHIFT_HOURS"
    };

    private AnomalyViewModel viewModel;
    private ActivityAnomalyBinding binding;
    private AnomalyAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAnomalyBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        InsetsHelper.terapkanSystemBars(binding.getRoot());
        setSupportActionBar(binding.toolbar);
        BottomNavHelper.pasang(this, binding.bottomNav, R.id.nav_anomaly);
        setTitle(R.string.anomaly_title);

        AnomalyRepository repository = new AnomalyRepository(ApiClient.service());
        viewModel = new ViewModelProvider(this, new AnomalyViewModel.Factory(repository))
                .get(AnomalyViewModel.class);

        adapter = new AnomalyAdapter();
        binding.rvAnomalies.setLayoutManager(new LinearLayoutManager(this));
        binding.rvAnomalies.setAdapter(adapter);
        binding.rvAnomalies.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(RecyclerView rv, int dx, int dy) {
                LinearLayoutManager lm = (LinearLayoutManager) rv.getLayoutManager();
                if (lm != null && lm.findLastVisibleItemPosition() >= adapter.getItemCount() - 5) {
                    viewModel.muatBerikutnya();
                }
            }
        });

        String[] labelKode = getResources().getStringArray(R.array.anomaly_code_labels);
        binding.dropdownCode.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, labelKode));
        binding.dropdownCode.setOnItemClickListener((parent, view, position, id) ->
                viewModel.ubahKode(KODE[position]));

        binding.chipGroupSeverity.setOnCheckedStateChangeListener((group, ids) -> {
            if (ids.isEmpty()) {
                return;
            }
            int id = ids.get(0);
            String severity = id == R.id.chip_error ? "error"
                    : id == R.id.chip_warning ? "warning" : null;
            viewModel.ubahSeverity(severity);
        });

        // Rotasi membuat ulang Activity; tampilan filter harus mengikuti ViewModel (AC-M-12).
        terapkanFilterDariViewModel();

        binding.swipeRefresh.setOnRefreshListener(viewModel::segarkan);
        binding.state.stateRetry.setOnClickListener(v -> viewModel.segarkan());

        viewModel.getDaftar().observe(this, this::tampilkan);
        viewModel.mulai();
    }

    /** Menyamakan chip severity dan dropdown kode dengan filter yang dipegang ViewModel. */
    private void terapkanFilterDariViewModel() {
        String[] labelKode = getResources().getStringArray(R.array.anomaly_code_labels);
        int indeks = 0;
        for (int i = 1; i < KODE.length; i++) {
            if (KODE[i].equals(viewModel.getCode())) {
                indeks = i;
                break;
            }
        }
        binding.dropdownCode.setText(labelKode[indeks], false);

        int chip = R.id.chip_all;
        if ("error".equals(viewModel.getSeverity())) {
            chip = R.id.chip_error;
        } else if ("warning".equals(viewModel.getSeverity())) {
            chip = R.id.chip_warning;
        }
        binding.chipGroupSeverity.check(chip);
    }

    private void tampilkan(Result<List<AnomalyItem>> hasil) {
        if (hasil instanceof Result.Loading) {
            if (!binding.swipeRefresh.isRefreshing()) {
                tampilStatus(true, null, false);
            }
            return;
        }

        binding.swipeRefresh.setRefreshing(false);

        if (hasil instanceof Result.Error) {
            int kode = ((Result.Error<List<AnomalyItem>>) hasil).getHttpCode();
            if (kode == 401) {
                kembaliKeLogin();
                return;
            }
            adapter.submitList(null);
            tampilStatus(false, kode == 0
                    ? getString(R.string.login_error_network)
                    : getString(R.string.error_generic, kode), true);
            return;
        }

        List<AnomalyItem> data = ((Result.Success<List<AnomalyItem>>) hasil).getData();
        adapter.submitList(data);
        if (data.isEmpty()) {
            boolean adaFilter = viewModel.getSeverity() != null || viewModel.getCode() != null;
            tampilStatus(false, getString(adaFilter ? R.string.anomaly_empty_filtered : R.string.anomaly_empty), false);
        } else {
            tampilStatus(false, null, false);
        }
    }

    /** @param tombolCoba true untuk error jaringan atau server; false untuk kosong. */
    private void tampilStatus(boolean memuat, String pesan, boolean tombolCoba) {
        binding.state.stateIcon.setVisibility(!memuat && pesan != null && !tombolCoba ? View.VISIBLE : View.GONE);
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

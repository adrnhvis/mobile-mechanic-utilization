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
        setTitle(R.string.anomaly_title);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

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
        binding.dropdownCode.setText(labelKode[0], false);

        binding.chipGroupSeverity.setOnCheckedStateChangeListener((group, ids) -> {
            if (ids.isEmpty()) {
                return;
            }
            int id = ids.get(0);
            String severity = id == R.id.chip_error ? "error"
                    : id == R.id.chip_warning ? "warning" : null;
            viewModel.ubahSeverity(severity);
        });

        binding.swipeRefresh.setOnRefreshListener(viewModel::segarkan);
        binding.state.stateRetry.setOnClickListener(v -> viewModel.segarkan());

        viewModel.getDaftar().observe(this, this::tampilkan);
        viewModel.mulai();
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

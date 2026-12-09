package com.adrnhvis.mechanicutilization.ui.runs;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.adrnhvis.mechanicutilization.R;
import com.adrnhvis.mechanicutilization.databinding.ActivityRunListBinding;
import com.adrnhvis.mechanicutilization.model.response.RunSummary;
import com.adrnhvis.mechanicutilization.network.ApiClient;
import com.adrnhvis.mechanicutilization.repository.RunRepository;
import com.adrnhvis.mechanicutilization.ui.BottomNavHelper;
import com.adrnhvis.mechanicutilization.util.InsetsHelper;
import com.adrnhvis.mechanicutilization.util.Result;

import java.util.List;

/**
 * Riwayat run K-Means (PRD §4.3). Paginasi: baris terakhir terlihat memicu halaman berikutnya.
 */
public class RunListActivity extends AppCompatActivity {

    private RunListViewModel viewModel;
    private ActivityRunListBinding binding;
    private RunAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRunListBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        InsetsHelper.terapkanSystemBars(binding.getRoot());
        setSupportActionBar(binding.toolbar);
        BottomNavHelper.pasang(this, binding.bottomNav, R.id.nav_runs);
        setTitle(R.string.runs_title);

        RunRepository repository = new RunRepository(ApiClient.service());
        viewModel = new ViewModelProvider(this, new RunListViewModel.Factory(repository))
                .get(RunListViewModel.class);

        adapter = new RunAdapter(run -> {
            Intent intent = new Intent(this, RunDetailActivity.class);
            intent.putExtra(RunDetailActivity.EXTRA_RUN_ID, run.id());
            startActivity(intent);
        });
        binding.rvRuns.setLayoutManager(new LinearLayoutManager(this));
        binding.rvRuns.setAdapter(adapter);
        binding.rvRuns.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(RecyclerView rv, int dx, int dy) {
                LinearLayoutManager lm = (LinearLayoutManager) rv.getLayoutManager();
                if (lm != null && lm.findLastVisibleItemPosition() >= adapter.getItemCount() - 3) {
                    viewModel.muatBerikutnya();
                }
            }
        });

        binding.swipeRefresh.setOnRefreshListener(viewModel::segarkan);
        binding.state.stateRetry.setOnClickListener(v -> viewModel.segarkan());

        viewModel.getDaftar().observe(this, this::tampilkan);
        viewModel.mulai();
    }

    private void tampilkan(Result<List<RunSummary>> hasil) {
        if (hasil instanceof Result.Loading) {
            if (!binding.swipeRefresh.isRefreshing()) {
                tampilStatus(true, null, false);
            }
            return;
        }

        binding.swipeRefresh.setRefreshing(false);

        if (hasil instanceof Result.Error) {
            int kode = ((Result.Error<List<RunSummary>>) hasil).getHttpCode();
            if (kode == 401) {
                kembaliKeLogin();
                return;
            }
            tampilStatus(false, kode == 0
                    ? getString(R.string.login_error_network)
                    : getString(R.string.error_generic, kode), true);
            return;
        }

        List<RunSummary> data = ((Result.Success<List<RunSummary>>) hasil).getData();
        adapter.submitList(data);
        if (data.isEmpty()) {
            tampilStatus(false, getString(R.string.runs_empty), false);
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
        Intent intent = new Intent(this, com.adrnhvis.mechanicutilization.ui.login.LoginActivity.class)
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

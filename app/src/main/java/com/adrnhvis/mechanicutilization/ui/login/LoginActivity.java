package com.adrnhvis.mechanicutilization.ui.login;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.View;

import androidx.activity.result.ActivityResult;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.adrnhvis.mechanicutilization.App;
import com.adrnhvis.mechanicutilization.R;
import com.adrnhvis.mechanicutilization.databinding.ActivityLoginBinding;
import com.adrnhvis.mechanicutilization.model.response.UserInfo;
import com.adrnhvis.mechanicutilization.network.ApiClient;
import com.adrnhvis.mechanicutilization.repository.AuthRepository;
import com.adrnhvis.mechanicutilization.ui.dashboard.DashboardActivity;
import com.adrnhvis.mechanicutilization.util.InsetsHelper;
import com.adrnhvis.mechanicutilization.util.Result;

/**
 * Launcher aplikasi. Cek token dengan /me; bila sah langsung ke Dashboard, bila tidak tampilkan form.
 */
public class LoginActivity extends AppCompatActivity {

    public static final String EXTRA_SESSION_EXPIRED = "session_expired";

    private LoginViewModel viewModel;
    private ActivityLoginBinding binding;
    private boolean sedangLogin = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        InsetsHelper.terapkanSystemBars(binding.getRoot());

        AuthRepository repository = new AuthRepository(App.tokens(), ApiClient.service());
        viewModel = new ViewModelProvider(this, new LoginViewModel.Factory(repository))
                .get(LoginViewModel.class);

        if (getIntent().getBooleanExtra(EXTRA_SESSION_EXPIRED, false)) {
            tampilError(getString(R.string.login_session_expired));
        }

        binding.btnLogin.setOnClickListener(v -> kirimLogin());
        viewModel.getSesi().observe(this, this::tanganiCekSesi);
        viewModel.cekSesiAwal();
    }

    private void tanganiCekSesi(Result<UserInfo> hasil) {
        if (hasil instanceof Result.Loading) {
            tampilMemuat(true);
        } else if (hasil instanceof Result.Success) {
            bukaDashboard();
        } else {
            // Token tidak ada, tidak sah, atau server tidak terjangkau: tampilkan form.
            tampilMemuat(false);
        }
    }

    private void kirimLogin() {
        if (sedangLogin) {
            return;
        }
        String email = textOf(binding.etEmail);
        String password = textOf(binding.etPassword);
        if (email.isEmpty() || password.isEmpty()) {
            tampilError(getString(R.string.login_error_empty));
            return;
        }

        sedangLogin = true;
        tampilMemuat(true);
        tampilError(null);
        binding.tilEmail.setError(null);

        String deviceName = Build.MODEL;
        viewModel.login(email, password, deviceName, hasil -> runOnUiThread(() -> {
            sedangLogin = false;
            tampilMemuat(false);
            if (hasil instanceof Result.Success) {
                bukaDashboard();
            } else {
                Result.Error<UserInfo> error = (Result.Error<UserInfo>) hasil;
                tampilKesalahanLogin(error.getHttpCode(), error.getMessage());
            }
        }));
    }

    /** 422 dengan pesan dari server ditampilkan di bawah field email (PRD §4.1). */
    private void tampilKesalahanLogin(int kode, String pesanServer) {
        binding.tilEmail.setError(null);
        if (kode == 422 && pesanServer != null) {
            tampilError(null);
            binding.tilEmail.setError(pesanServer);
            return;
        }
        tampilError(pesanError(kode));
    }

    private String pesanError(int kode) {
        switch (kode) {
            case 422:
                return getString(R.string.login_error_credentials);
            case 429:
                return getString(R.string.login_error_rate_limit);
            case 0:
                return getString(R.string.login_error_network);
            default:
                return getString(R.string.error_generic, kode);
        }
    }

    private void bukaDashboard() {
        startActivity(new Intent(this, DashboardActivity.class));
        finish();
    }

    private void tampilMemuat(boolean memuat) {
        binding.progress.setVisibility(memuat ? View.VISIBLE : View.GONE);
        binding.btnLogin.setEnabled(!memuat);
        binding.etEmail.setEnabled(!memuat);
        binding.etPassword.setEnabled(!memuat);
    }

    private void tampilError(String pesan) {
        binding.tvError.setText(pesan);
        binding.tvError.setVisibility(pesan == null ? View.GONE : View.VISIBLE);
    }

    private static String textOf(android.widget.EditText edit) {
        return edit.getText() == null ? "" : edit.getText().toString().trim();
    }
}

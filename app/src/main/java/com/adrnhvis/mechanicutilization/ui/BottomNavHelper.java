package com.adrnhvis.mechanicutilization.ui;

import android.app.Activity;
import android.content.Intent;

import androidx.annotation.IdRes;

import com.adrnhvis.mechanicutilization.R;
import com.adrnhvis.mechanicutilization.ui.anomaly.AnomalyActivity;
import com.adrnhvis.mechanicutilization.ui.dashboard.DashboardActivity;
import com.adrnhvis.mechanicutilization.ui.runs.RunListActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * Navigasi bawah antar-layar utama. Activity tujuan dibuka dengan REORDER_TO_FRONT agar
 * tumpukan layar utama ringkas; tombol Back keluar dari aplikasi dari tab mana pun.
 */
public final class BottomNavHelper {

    private BottomNavHelper() {}

    public static void pasang(Activity activity, BottomNavigationView nav, @IdRes int terpilih) {
        nav.setSelectedItemId(terpilih);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == terpilih) {
                return true;
            }
            Class<?> tujuan;
            if (id == R.id.nav_dashboard) {
                tujuan = DashboardActivity.class;
            } else if (id == R.id.nav_runs) {
                tujuan = RunListActivity.class;
            } else if (id == R.id.nav_anomaly) {
                tujuan = AnomalyActivity.class;
            } else {
                return false;
            }
            Intent intent = new Intent(activity, tujuan);
            intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            activity.startActivity(intent);
            return true;
        });
    }
}

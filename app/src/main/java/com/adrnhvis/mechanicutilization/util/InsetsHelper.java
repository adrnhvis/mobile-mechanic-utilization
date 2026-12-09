package com.adrnhvis.mechanicutilization.util;

import android.content.res.Configuration;
import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * Penyesuaian inset system bar untuk aplikasi yang menargetkan SDK 35 (edge-to-edge wajib).
 * Padding awal view (mis. 24dp pada layar login) dipertahankan; inset ditambahkan di atasnya.
 */
public final class InsetsHelper {

    private InsetsHelper() {}

    public static void terapkanSystemBars(View root) {
        int kiri = root.getPaddingLeft();
        int atas = root.getPaddingTop();
        int kanan = root.getPaddingRight();
        int bawah = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bar = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(kiri + bar.left, atas + bar.top, kanan + bar.right, bawah + bar.bottom);
            return insets;
        });
        ViewCompat.requestApplyInsets(root);

        androidx.core.view.WindowInsetsControllerCompat controller =
                ViewCompat.getWindowInsetsController(root);
        if (controller != null) {
            boolean terang = modeTerang(root.getContext().getResources().getConfiguration());
            controller.setAppearanceLightStatusBars(terang);
            controller.setAppearanceLightNavigationBars(terang);
        }
    }

    /** Ikon status/navigation bar gelap di mode terang, terang di mode malam. */
    public static boolean modeTerang(Configuration konfigurasi) {
        return (konfigurasi.uiMode & Configuration.UI_MODE_NIGHT_MASK)
                != Configuration.UI_MODE_NIGHT_YES;
    }
}

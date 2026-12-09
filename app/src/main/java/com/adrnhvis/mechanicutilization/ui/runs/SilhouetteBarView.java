package com.adrnhvis.mechanicutilization.ui.runs;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import com.adrnhvis.mechanicutilization.model.response.RunDetail;
import com.adrnhvis.mechanicutilization.util.Formatter;

import java.util.ArrayList;
import java.util.List;

/**
 * Batang silhouette per k (PRD §10) dari k_scores yang sudah ada di Detail Run.
 * Batang k terpilih berwarna aksen; lainnya abu-abu. Nilai nol digambar sebagai garis dasar.
 */
public class SilhouetteBarView extends View {

    private final Paint paintBatang = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintSumbu = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintTeks = new Paint(Paint.ANTI_ALIAS_FLAG);

    private List<RunDetail.KScore> skor = new ArrayList<>();

    public SilhouetteBarView(Context context) {
        super(context);
        init();
    }

    public SilhouetteBarView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        paintSumbu.setColor(warnaTema(com.google.android.material.R.attr.colorOnSurfaceVariant));
        paintSumbu.setStrokeWidth(2f);
        paintTeks.setColor(warnaTema(com.google.android.material.R.attr.colorOnSurface));
        paintTeks.setTextSize(sp(11));
        paintTeks.setTextAlign(Paint.Align.CENTER);
    }

    public void setSkor(List<RunDetail.KScore> data) {
        this.skor = data == null ? new ArrayList<>() : data;
        invalidate();
    }

    /** Posisi batang relatif terhadap dasar grafik (0 di bawah, 1 di puncak skala). */
    static float fraksi(Double nilai, double min, double max) {
        if (nilai == null || max <= min) {
            return 0f;
        }
        return (float) ((nilai - min) / (max - min));
    }

    static double skalaMin(List<RunDetail.KScore> data) {
        double min = 0;
        for (RunDetail.KScore s : data) {
            if (s.silhouette() != null) {
                min = Math.min(min, s.silhouette());
            }
        }
        return min;
    }

    static double skalaMax(List<RunDetail.KScore> data) {
        double max = 0;
        for (RunDetail.KScore s : data) {
            if (s.silhouette() != null) {
                max = Math.max(max, s.silhouette());
            }
        }
        return max <= skalaMin(data) ? skalaMin(data) + 1 : max;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (skor.isEmpty()) {
            return;
        }
        float bawah = getHeight() - dp(24);
        float atas = dp(20);
        float kiri = dp(8);
        float kanan = getWidth() - dp(8);

        canvas.drawLine(kiri, bawah, kanan, bawah, paintSumbu);

        double min = skalaMin(skor);
        double max = skalaMax(skor);
        float nolY = bawah - fraksi(0.0, min, max) * (bawah - atas);

        float lebarSlot = (kanan - kiri) / skor.size();
        float lebarBatang = Math.min(dp(44), lebarSlot * 0.62f);
        for (int i = 0; i < skor.size(); i++) {
            RunDetail.KScore s = skor.get(i);
            float tengah = kiri + lebarSlot * i + lebarSlot / 2f;
            float yNilai = bawah - fraksi(s.silhouette(), min, max) * (bawah - atas);

            paintBatang.setColor(s.isSelected()
                    ? Color.parseColor("#1565C0") : Color.parseColor("#BDBDBD"));
            paintBatang.setStyle(Paint.Style.FILL);
            canvas.drawRect(tengah - lebarBatang / 2f, Math.min(yNilai, nolY),
                    tengah + lebarBatang / 2f, Math.max(yNilai, nolY), paintBatang);

            paintTeks.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(Formatter.silhouette(s.silhouette()),
                    tengah, Math.min(yNilai, nolY) - dp(4), paintTeks);
            canvas.drawText(String.valueOf(s.k()), tengah, bawah + dp(16), paintTeks);
        }
    }

    private float dp(float nilai) {
        return nilai * getResources().getDisplayMetrics().density;
    }

    private int warnaTema(int attr) {
        android.content.res.TypedArray a = getContext().obtainStyledAttributes(new int[]{attr});
        int warna = a.getColor(0, Color.BLACK);
        a.recycle();
        return warna;
    }

    private float sp(float nilai) {
        return nilai * getResources().getDisplayMetrics().scaledDensity;
    }
}

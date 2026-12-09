package com.adrnhvis.mechanicutilization.ui.runs;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import com.adrnhvis.mechanicutilization.model.response.RunResultItem;
import com.adrnhvis.mechanicutilization.util.Formatter;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Grafik sebaran titik hasil run (PRD §10) digambar sendiri, tanpa library grafik.
 * Warna titik per label cluster; titik tersensor digambar sebagai lingkaran kosong.
 */
public class ScatterView extends View {

    private static final String[] PALET = {
            "#1565C0", "#C62828", "#2E7D32", "#EF6C00",
            "#6A1B9A", "#00838F", "#AD1457", "#283593"};

    private final Paint paintTitik = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintSumbu = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintTeks = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int warnaPilih = Color.BLACK;

    public interface OnPointClick {
        void onPointClick(RunResultItem titik);
    }

    private static final class TitikGambar {
        RunResultItem item;
        float x;
        float y;

        TitikGambar(RunResultItem item, float x, float y) {
            this.item = item;
            this.x = x;
            this.y = y;
        }
    }

    private List<RunResultItem> titik = new ArrayList<>();
    private final List<TitikGambar> tergambar = new ArrayList<>();
    private int jumlahTergambar;
    private RunResultItem terpilih;
    private OnPointClick pointClickListener;
    private int sumbuX = 0;
    private int sumbuY = 1;
    private final Map<String, Integer> warnaPerLabel = new LinkedHashMap<>();
    private double minX;
    private double maxX;
    private double minY;
    private double maxY;

    public ScatterView(Context context) {
        super(context);
        init();
    }

    public ScatterView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        setClickable(true);
        paintSumbu.setColor(warnaTema(com.google.android.material.R.attr.colorOnSurfaceVariant));
        paintSumbu.setStrokeWidth(2f);
        paintTeks.setColor(warnaTema(com.google.android.material.R.attr.colorOnSurface));
        warnaPilih = paintTeks.getColor();
        paintTeks.setTextSize(sp(11));
        paintTitik.setStrokeWidth(dp(2));
    }

    public void setData(List<RunResultItem> data, int sumbuX, int sumbuY) {
        this.titik = data == null ? new ArrayList<>() : data;
        this.terpilih = null;
        while (tergambar.size() < this.titik.size()) {
            tergambar.add(new TitikGambar(null, 0, 0));
        }
        this.sumbuX = Math.max(0, sumbuX);
        this.sumbuY = Math.max(0, sumbuY);
        hitungRentang();
        invalidate();
    }

    public void setOnPointClickListener(OnPointClick listener) {
        this.pointClickListener = listener;
    }

    /** Label cluster beserta warnanya, untuk legenda di Activity. */
    public Map<String, Integer> getLegenda() {
        return new LinkedHashMap<>(warnaPerLabel);
    }

    private void hitungRentang() {
        warnaPerLabel.clear();
        minX = Double.POSITIVE_INFINITY;
        maxX = Double.NEGATIVE_INFINITY;
        minY = Double.POSITIVE_INFINITY;
        maxY = Double.NEGATIVE_INFINITY;
        int urutanWarna = 0;
        for (RunResultItem t : titik) {
            String label = labelDari(t);
            if (!warnaPerLabel.containsKey(label)) {
                warnaPerLabel.put(label, Color.parseColor(PALET[urutanWarna++ % PALET.length]));
            }
            Double x = nilai(t, sumbuX);
            Double y = nilai(t, sumbuY);
            if (x != null) {
                minX = Math.min(minX, x);
                maxX = Math.max(maxX, x);
            }
            if (y != null) {
                minY = Math.min(minY, y);
                maxY = Math.max(maxY, y);
            }
        }
        if (!Double.isFinite(minX)) {
            minX = 0;
            maxX = 1;
        }
        if (!Double.isFinite(minY)) {
            minY = 0;
            maxY = 1;
        }
        double selisihX = rentangBerjaga(maxX - minX);
        double selisihY = rentangBerjaga(maxY - minY);
        minX -= selisihX * 0.05;
        maxX += selisihX * 0.05;
        minY -= selisihY * 0.05;
        maxY += selisihY * 0.05;
    }

    private static double rentangBerjaga(double selisih) {
        return selisih <= 0 ? 1.0 : selisih;
    }

    private static Double nilai(RunResultItem t, int indeks) {
        if (t.featureValues() == null || indeks < 0 || indeks >= t.featureValues().size()) {
            return null;
        }
        return t.featureValues().get(indeks);
    }

    private static String labelDari(RunResultItem t) {
        if (t.label() == null) {
            return Formatter.DASH;
        }
        return t.label().label() != null ? t.label().label() : t.label().value();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float kiri = dp(52);
        float atas = dp(12);
        float kanan = getWidth() - dp(12);
        float bawah = getHeight() - dp(28);
        if (kanan <= kiri || bawah <= atas) {
            return;
        }

        canvas.drawLine(kiri, bawah, kanan, bawah, paintSumbu);
        canvas.drawLine(kiri, atas, kiri, bawah, paintSumbu);

        // Label batas sumbu.
        paintTeks.setTextAlign(Paint.Align.LEFT);
        canvas.drawText(Formatter.angkaRingkas(minX), kiri, bawah + dp(18), paintTeks);
        paintTeks.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(Formatter.angkaRingkas(maxX), kanan, bawah + dp(18), paintTeks);
        paintTeks.setTextAlign(Paint.Align.LEFT);
        canvas.drawText(Formatter.angkaRingkas(maxY), dp(4), atas + dp(10), paintTeks);
        canvas.drawText(Formatter.angkaRingkas(minY), dp(4), bawah, paintTeks);

        float radius = dp(5);
        int idx = 0;
        for (RunResultItem t : titik) {
            Double x = nilai(t, sumbuX);
            Double y = nilai(t, sumbuY);
            if (x == null || y == null) {
                continue;
            }
            float px = kiri + (float) ((x - minX) / (maxX - minX)) * (kanan - kiri);
            float py = bawah - (float) ((y - minY) / (maxY - minY)) * (bawah - atas);
            TitikGambar g = tergambar.get(idx);
            g.item = t;
            g.x = px;
            g.y = py;
            idx++;
            paintTitik.setColor(warnaPerLabel.getOrDefault(labelDari(t), Color.BLACK));
            paintTitik.setStyle(t.censored() ? Paint.Style.STROKE : Paint.Style.FILL);
            canvas.drawCircle(px, py, radius, paintTitik);
            if (t == terpilih) {
                paintTitik.setColor(warnaPilih);
                paintTitik.setStyle(Paint.Style.STROKE);
                canvas.drawCircle(px, py, radius + dp(4), paintTitik);
            }
        }
        jumlahTergambar = idx;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    /** Ketukan memilih titik terdekat dalam jarak sentuh dan memberi tahu Activity. */
    @Override
    public boolean onTouchEvent(android.view.MotionEvent event) {
        if (event.getAction() == android.view.MotionEvent.ACTION_UP && pointClickListener != null) {
            float batas = dp(28);
            TitikGambar terdekat = null;
            float jarakTerbaik = Float.MAX_VALUE;
            for (int i = 0; i < jumlahTergambar; i++) {
                TitikGambar g = tergambar.get(i);
                float jarak = (float) Math.hypot(g.x - event.getX(), g.y - event.getY());
                if (jarak < jarakTerbaik) {
                    jarakTerbaik = jarak;
                    terdekat = g;
                }
            }
            if (terdekat != null && jarakTerbaik <= batas) {
                terpilih = terdekat.item;
                invalidate();
                performClick();
                pointClickListener.onPointClick(terdekat.item);
                return true;
            }
        }
        return super.onTouchEvent(event);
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

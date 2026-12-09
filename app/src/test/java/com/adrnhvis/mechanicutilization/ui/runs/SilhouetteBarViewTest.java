package com.adrnhvis.mechanicutilization.ui.runs;

import static org.junit.Assert.assertEquals;

import com.adrnhvis.mechanicutilization.model.response.RunDetail;

import org.junit.Test;

import java.util.List;

/** Skala batang silhouette: nol selalu menjadi garis dasar dan nilai negatif menggantung di bawahnya. */
public class SilhouetteBarViewTest {

    private static RunDetail.KScore skor(int k, Double silhouette) {
        return new RunDetail.KScore(k, silhouette, 100.0, false);
    }

    @Test
    public void fraksi_dan_skala() {
        List<RunDetail.KScore> data = List.of(skor(2, 0.383), skor(3, 0.301), skor(4, 0.385));
        assertEquals(0.0, SilhouetteBarView.skalaMin(data), 1e-9);
        assertEquals(0.385, SilhouetteBarView.skalaMax(data), 1e-9);
        assertEquals(0f, SilhouetteBarView.fraksi(0.0, 0, 0.385), 1e-6);
        assertEquals(1f, SilhouetteBarView.fraksi(0.385, 0, 0.385), 1e-6);
        assertEquals(0.5f, SilhouetteBarView.fraksi(0.1925, 0, 0.385), 1e-6);
    }

    @Test
    public void nilai_negatif_memperluas_skala_ke_bawah() {
        List<RunDetail.KScore> data = List.of(skor(2, -0.1), skor(3, 0.3));
        assertEquals(-0.1, SilhouetteBarView.skalaMin(data), 1e-9);
        assertEquals(0.3, SilhouetteBarView.skalaMax(data), 1e-9);
        // Nol berada di seperempat tinggi dari bawah.
        assertEquals(0.25f, SilhouetteBarView.fraksi(0.0, -0.1, 0.3), 1e-6);
    }

    @Test
    public void tanpa_silhouette_skala_aman() {
        List<RunDetail.KScore> data = List.of(skor(2, null));
        assertEquals(0f, SilhouetteBarView.fraksi(null, 0, 1), 1e-6);
        assertEquals(1.0, SilhouetteBarView.skalaMax(data), 1e-9);
    }
}

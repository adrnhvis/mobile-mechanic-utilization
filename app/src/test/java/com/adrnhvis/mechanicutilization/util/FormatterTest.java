package com.adrnhvis.mechanicutilization.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * Aturan pemformatan dari PRD §5.4. Contoh di kolom "Contoh" PRD diuji satu per satu.
 */
public class FormatterTest {

    @Test
    public void menit_ke_jam_satu_desimal() {
        assertEquals("604,8 jam", Formatter.menitKeJam(36288));
        assertEquals("0,0 jam", Formatter.menitKeJam(0));
    }

    @Test
    public void basis_point_ke_persen() {
        assertEquals("70,0%", Formatter.basisPointKePersen(7000));
        assertEquals("87,5%", Formatter.basisPointKePersen(8750));
    }

    @Test
    public void rupiah_dengan_pemisah_titik() {
        assertEquals("Rp 198.000.000", Formatter.rupiah(198000000L));
        assertEquals("Rp 66.000.000", Formatter.rupiah(66_000_000L));
    }

    @Test
    public void silhouette_tiga_desimal_koma() {
        assertEquals("0,383", Formatter.silhouette(0.3833));
    }

    @Test
    public void null_menjadi_strip() {
        assertEquals(Formatter.DASH, Formatter.menitKeJam(null));
        assertEquals(Formatter.DASH, Formatter.basisPointKePersen(null));
        assertEquals(Formatter.DASH, Formatter.rupiah(null));
        assertEquals(Formatter.DASH, Formatter.silhouette(null));
    }
}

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
    public void rupiah_ringkas_memakai_juta() {
        assertEquals("Rp 198 jt", Formatter.rupiahRingkas(198000000L));
        assertEquals("Rp 66,5 jt", Formatter.rupiahRingkas(66_500_000L));
        assertEquals("Rp 750.000", Formatter.rupiahRingkas(750_000L));
    }

    @Test
    public void tanggal_memakai_locale_indonesia() {
        assertEquals("7 Nov 2026", Formatter.tanggal("2026-11-07"));
        assertEquals("1 Sep 2026", Formatter.tanggal("2026-09-01T00:00:00+07:00"));
        assertEquals("teks bebas", Formatter.tanggal("teks bebas"));
    }

    @Test
    public void jam_dan_angka_ringkas() {
        assertEquals("19,2 jam", Formatter.jam(19.2));
        assertEquals("1820", Formatter.angkaRingkas(1820.0));
        assertEquals("12,5", Formatter.angkaRingkas(12.5));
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
        assertEquals(Formatter.DASH, Formatter.rupiahRingkas(null));
        assertEquals(Formatter.DASH, Formatter.tanggal(null));
        assertEquals(Formatter.DASH, Formatter.silhouette(null));
    }
}

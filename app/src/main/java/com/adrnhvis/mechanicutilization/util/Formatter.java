package com.adrnhvis.mechanicutilization.util;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Pemformatan angka dan tanggal dari API (PRD §5.4). API mengirim nilai mentah (AP-2);
 * tampilan diformat di sini. Null menjadi "-", sama dengan Format::DASH di web.
 */
public final class Formatter {

    public static final String DASH = "-";

    private static final Locale INDONESIA = new Locale("id", "ID");
    private static final String POLA_ISO = "yyyy-MM-dd";
    private static final String POLA_TANGGAL = "d MMM yyyy";

    private Formatter() {}

    /** Menit ke jam, 1 desimal dengan koma. 36288 menit -> "604,8 jam". */
    public static String menitKeJam(Integer menit) {
        if (menit == null) {
            return DASH;
        }
        return String.format(Locale.forLanguageTag("id-ID"), "%.1f jam", menit / 60.0);
    }

    /** Basis point ke persen. 7000 -> "70,0%". */
    public static String basisPointKePersen(Integer bp) {
        if (bp == null) {
            return DASH;
        }
        return String.format(Locale.forLanguageTag("id-ID"), "%.1f%%", bp / 100.0);
    }

    /** Rupiah dengan pemisah ribuan titik. 198000000 -> "Rp 198.000.000". */
    public static String rupiah(Long rupiah) {
        if (rupiah == null) {
            return DASH;
        }
        return "Rp " + String.format(Locale.forLanguageTag("id-ID"), "%,d", rupiah).replace(',', '.');
    }

    /** Rupiah ringkas untuk kartu: juta menjadi "jt". 198000000 -> "Rp 198 jt". */
    public static String rupiahRingkas(Long rupiah) {
        if (rupiah == null) {
            return DASH;
        }
        if (Math.abs(rupiah) < 1_000_000L) {
            return rupiah(rupiah);
        }
        String juta = String.format(INDONESIA, "%.1f", rupiah / 1_000_000.0);
        if (juta.endsWith(",0")) {
            juta = juta.substring(0, juta.length() - 2);
        }
        return "Rp " + juta + " jt";
    }

    /**
     * Tanggal ISO-8601 atau yyyy-MM-dd menjadi "d MMM yyyy" locale id-ID.
     * 2026-11-07 -> "7 Nov 2026". Bila tidak bisa diurai, teks asli dikembalikan.
     */
    public static String tanggal(String iso) {
        if (iso == null || iso.isEmpty()) {
            return DASH;
        }
        String bagianTanggal = iso.length() >= 10 ? iso.substring(0, 10) : iso;
        try {
            Date tanggal = new SimpleDateFormat(POLA_ISO, Locale.US).parse(bagianTanggal);
            if (tanggal == null) {
                return iso;
            }
            return new SimpleDateFormat(POLA_TANGGAL, INDONESIA).format(tanggal);
        } catch (ParseException e) {
            return iso;
        }
    }

    /** Jam desimal dengan koma. 19.2 -> "19,2 jam". */
    public static String jam(Double jam) {
        if (jam == null) {
            return DASH;
        }
        return String.format(INDONESIA, "%.1f jam", jam);
    }

    /** Angka umum: tanpa desimal bila bulat, satu desimal bila tidak. 1820.0 -> "1820". */
    public static String angkaRingkas(Double nilai) {
        if (nilai == null) {
            return DASH;
        }
        if (Math.abs(nilai - Math.rint(nilai)) < 1e-9) {
            return String.format(INDONESIA, "%.0f", nilai);
        }
        return String.format(INDONESIA, "%.1f", nilai);
    }

    /** Silhouette 3 desimal. 0.3833 -> "0,383". */
    public static String silhouette(Double nilai) {
        if (nilai == null) {
            return DASH;
        }
        return String.format(Locale.forLanguageTag("id-ID"), "%.3f", nilai);
    }
}

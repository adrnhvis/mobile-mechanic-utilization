package com.adrnhvis.mechanicutilization.util;

import java.util.Locale;

/**
 * Pemformatan angka dari API. API mengirim integer mentah (AP-2); tampilan diformat di sini.
 * Null menjadi "-", sama dengan Format::DASH di web.
 */
public final class Formatter {

    public static final String DASH = "-";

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

    /** Silhouette 3 desimal. 0.3833 -> "0,383". */
    public static String silhouette(Double nilai) {
        if (nilai == null) {
            return DASH;
        }
        return String.format(Locale.forLanguageTag("id-ID"), "%.3f", nilai);
    }
}

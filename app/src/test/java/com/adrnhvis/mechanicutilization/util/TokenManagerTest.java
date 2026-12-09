package com.adrnhvis.mechanicutilization.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import java.time.Instant;

/**
 * Penyimpanan token dan pemeriksaan expires_at (PRD §3.2). Memakai MemoryPrefs, tanpa Android.
 */
public class TokenManagerTest {

    private TokenManager tokens;

    @Before
    public void mulai() {
        tokens = TokenManager.untukTes(new MemoryPrefs());
    }

    @Test
    public void simpan_baca_dan_hapus() {
        assertFalse(tokens.hasToken());
        tokens.save("1|abc", "2026-12-12T10:00:00+07:00");
        assertEquals("1|abc", tokens.getToken());
        assertEquals("2026-12-12T10:00:00+07:00", tokens.getExpiresAt());
        assertTrue(tokens.hasToken());

        tokens.clear();
        assertNull(tokens.getToken());
        assertFalse(tokens.hasToken());
    }

    @Test
    public void token_belum_kedaluwarsa_dianggap_sah() {
        tokens.save("1|abc", "2026-12-12T10:00:00+07:00");
        assertTrue(tokens.hasValidToken());
    }

    @Test
    public void token_lewat_waktu_dianggap_tidak_sah() {
        tokens.save("1|abc", "2020-01-01T00:00:00+07:00");
        assertFalse(tokens.hasValidToken());
    }

    @Test
    public void batas_waktu_sama_dianggap_kedaluwarsa() {
        long batas = Instant.parse("2026-12-12T03:00:00Z").toEpochMilli();
        assertFalse(TokenManager.sudahKedaluwarsa("2026-12-12T10:00:00+07:00", batas - 1));
        assertTrue(TokenManager.sudahKedaluwarsa("2026-12-12T10:00:00+07:00", batas));
    }

    @Test
    public void format_z_dan_fraksi_detik_dikenali() {
        long batas = Instant.parse("2026-12-12T03:00:00Z").toEpochMilli();
        assertTrue(TokenManager.sudahKedaluwarsa("2026-12-12T03:00:00Z", batas));
        assertTrue(TokenManager.sudahKedaluwarsa("2026-12-12T03:00:00.000Z", batas));
    }

    @Test
    public void format_tidak_dikenal_tidak_memaksa_logout() {
        tokens.save("1|abc", "besok pagi");
        assertTrue(tokens.hasValidToken());
    }

    @Test
    public void tanpa_token_tidak_pernah_sah() {
        assertFalse(tokens.hasValidToken());
    }
}

package com.adrnhvis.mechanicutilization.model.response;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.util.List;
import java.util.Map;

/** Pemilihan pesan validasi 422 (PRD §4.1): utamakan errors.email[0]. */
public class ApiErrorTest {

    @Test
    public void memakai_errors_email_pertama() {
        ApiError error = new ApiError("Data tidak valid.",
                Map.of("email", List.of("Email wajib diisi.", "Email tidak valid.")));
        assertEquals("Email wajib diisi.", error.pesanPertama());
    }

    @Test
    public void memakai_field_lain_bila_email_tidak_ada() {
        ApiError error = new ApiError("Data tidak valid.",
                Map.of("password", List.of("Kata sandi minimal 8 karakter.")));
        assertEquals("Kata sandi minimal 8 karakter.", error.pesanPertama());
    }

    @Test
    public void memakai_message_bila_tidak_ada_errors() {
        assertEquals("Email atau kata sandi salah.",
                new ApiError("Email atau kata sandi salah.", Map.of()).pesanPertama());
    }

    @Test
    public void tanpa_pesan_mengembalikan_null() {
        assertNull(new ApiError(null, null).pesanPertama());
    }
}

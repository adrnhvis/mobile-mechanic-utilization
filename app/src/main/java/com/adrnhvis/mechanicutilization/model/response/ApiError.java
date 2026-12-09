package com.adrnhvis.mechanicutilization.model.response;

import java.util.List;
import java.util.Map;

/**
 * Badan error validasi Laravel (422): {"message": "...", "errors": {"email": ["..."]}}.
 * Dipakai AuthRepository untuk mengambil pesan pertama (PRD §4.1).
 */
public record ApiError(String message, Map<String, List<String>> errors) {

    /** Pesan pertama; utamakan errors.email[0], lalu field lain, lalu message. */
    public String pesanPertama() {
        if (errors != null) {
            String email = pesanPertama(errors.get("email"));
            if (email != null) {
                return email;
            }
            for (List<String> daftar : errors.values()) {
                String pesan = pesanPertama(daftar);
                if (pesan != null) {
                    return pesan;
                }
            }
        }
        return message == null || message.isBlank() ? null : message;
    }

    private static String pesanPertama(List<String> daftar) {
        if (daftar == null || daftar.isEmpty()) {
            return null;
        }
        String pesan = daftar.get(0);
        return pesan == null || pesan.isBlank() ? null : pesan;
    }
}

package com.adrnhvis.mechanicutilization.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.adrnhvis.mechanicutilization.model.response.DashboardMetrics;
import com.adrnhvis.mechanicutilization.model.response.LoginResponse;
import com.adrnhvis.mechanicutilization.model.response.Paged;
import com.adrnhvis.mechanicutilization.model.response.RunDetail;
import com.adrnhvis.mechanicutilization.model.response.RunResultItem;
import com.adrnhvis.mechanicutilization.model.response.RunSummary;
import com.adrnhvis.mechanicutilization.model.response.Wrapped;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import org.junit.Test;

import java.lang.reflect.Type;

/**
 * Memastikan record cocok dengan JSON nyata dari FEAT-11 (docs/features/FEAT-11-mobile-api.md).
 * Gson diuji langsung, tanpa jaringan.
 */
public class ModelDeserializationTest {

    private final Gson gson = new Gson();

    @Test
    public void login_memetakan_token_dan_user() {
        String json = "{\"token\":\"1|abc\",\"token_type\":\"Bearer\","
                + "\"expires_at\":\"2026-12-12T10:00:00+07:00\","
                + "\"user\":{\"id\":1,\"name\":\"SOH\",\"email\":\"soh@example.test\"}}";

        LoginResponse r = gson.fromJson(json, LoginResponse.class);

        assertEquals("1|abc", r.token());
        assertEquals("Bearer", r.tokenType());
        assertEquals("soh@example.test", r.user().email());
    }

    @Test
    public void dashboard_memetakan_angka_mentah_dan_mengabaikan_field_lain() {
        String json = "{\"data\":{"
                + "\"period\":{\"start\":\"2026-11-01\",\"end\":\"2026-11-30\",\"label\":\"November 2026\",\"days\":30},"
                + "\"billed_minutes\":120960,\"recorded_minutes\":84672,\"utilization_bp\":7000,"
                + "\"idle_minutes\":36288,\"efficiency_bp\":8750,\"value_recorded_rupiah\":198000000,"
                + "\"mo_done\":42,\"mo_pending\":7,"
                + "\"mo_pending_breakdown\":{\"waiting_part\":3,\"move_job\":2,\"hand_over\":1,\"no_keyword\":1},"
                + "\"per_shift\":{\"morning\":{\"billed\":40320,\"recorded\":30240,\"utilization_bp\":7500}},"
                + "\"per_mechanic\":[{\"mechanic_id\":1,\"code\":\"MP\",\"name\":\"Mekanik P\","
                + "\"utilization_bp\":7200,\"efficiency_bp\":8600,\"recorded_minutes\":5000}],"
                + "\"anomaly_counts\":{\"UNKNOWN_SHIFT\":2},"
                + "\"weeks\":4.29,\"breakdown\":[]}}";

        Type tipe = new TypeToken<Wrapped<DashboardMetrics>>() {}.getType();
        DashboardMetrics d = ((Wrapped<DashboardMetrics>) gson.fromJson(json, tipe)).data();

        assertEquals("November 2026", d.period().label());
        assertEquals(Integer.valueOf(7000), d.utilizationBp());
        assertEquals(Long.valueOf(198000000L), d.valueRecordedRupiah());
        assertEquals(Integer.valueOf(3), d.moPendingBreakdown().get("waiting_part"));
        assertEquals(Integer.valueOf(7500), d.perShift().get("morning").utilizationBp());
        assertEquals("MP", d.perMechanic().get(0).code());
        assertEquals(Integer.valueOf(2), d.anomalyCounts().get("UNKNOWN_SHIFT"));
    }

    @Test
    public void riwayat_run_berhalaman_dan_field_null_aman() {
        String json = "{\"data\":[{\"id\":7,\"status\":{\"value\":\"completed\",\"label\":\"Selesai\"},"
                + "\"unit\":{\"value\":\"daily\",\"label\":\"Harian\"},"
                + "\"date_from\":\"2026-09-01\",\"date_to\":\"2026-11-30\",\"n_points\":85,\"selected_k\":2,"
                + "\"silhouette\":0.3833,\"quality_flag\":\"ok\",\"error\":null},"
                + "{\"id\":4,\"status\":{\"value\":\"failed\",\"label\":\"Gagal\"},\"unit\":null,"
                + "\"date_from\":null,\"date_to\":null,\"n_points\":null,\"selected_k\":null,"
                + "\"silhouette\":null,\"quality_flag\":null,"
                + "\"error\":{\"code\":\"ENVIRONMENT\",\"message\":\"Python tidak ditemukan\"}}],"
                + "\"links\":{\"first\":\"x\"},\"meta\":{\"current_page\":1,\"last_page\":1,\"total\":2}}";

        Type tipe = new TypeToken<Paged<RunSummary>>() {}.getType();
        Paged<RunSummary> halaman = gson.fromJson(json, tipe);

        assertEquals(2, halaman.data().size());
        assertEquals(Integer.valueOf(85), halaman.data().get(0).nPoints());
        assertEquals("completed", halaman.data().get(0).status().value());
        assertNull(halaman.data().get(1).nPoints());
        assertEquals("ENVIRONMENT", halaman.data().get(1).error().code());
        assertEquals(2, halaman.meta().total());
    }

    @Test
    public void detail_run_memetakan_profil_rekomendasi_dan_disclaimer() {
        String json = "{\"data\":{"
                + "\"run\":{\"id\":6,\"status\":{\"value\":\"completed\",\"label\":\"Selesai\"},"
                + "\"unit\":{\"value\":\"daily\",\"label\":\"Harian\"},\"date_from\":\"2026-09-01\","
                + "\"date_to\":\"2026-11-30\",\"n_points\":85,\"selected_k\":2,\"silhouette\":0.3833,"
                + "\"quality_flag\":\"ok\",\"used_features\":[\"active_mo_count\",\"vst_demand_minutes\"],\"error\":null},"
                + "\"k_scores\":[{\"k\":2,\"silhouette\":0.3833,\"inertia\":221.4,\"is_selected\":true}],"
                + "\"profiles\":[{\"label\":{\"value\":\"normal\",\"label\":\"Normal\"},\"member_count\":51,"
                + "\"member_percent\":60,\"feature_means\":[{\"feature\":\"vst_demand_minutes\",\"value\":1820}],"
                + "\"censored_percent\":12.5,\"vst_default_percent\":8.3,\"vst_default_warning\":false}],"
                + "\"recommendations\":[{\"label\":{\"value\":\"puncak\",\"label\":\"Puncak\"},"
                + "\"need_hours\":60.0,\"capacity_hours_per_mechanic\":19.2,\"mechanics_per_day\":4,"
                + "\"mechanics_per_shift\":2,\"contract_mechanics_per_shift\":2,\"gap_vs_contract\":0,"
                + "\"gap_text\":\"Sesuai kontrak\",\"gap_color\":\"success\"}],"
                + "\"disclaimer\":\"Estimasi deskriptif dari pola historis.\"}}";

        Type tipe = new TypeToken<Wrapped<RunDetail>>() {}.getType();
        RunDetail d = ((Wrapped<RunDetail>) gson.fromJson(json, tipe)).data();

        assertEquals(6, d.run().id());
        assertEquals(Integer.valueOf(2), d.run().selectedK());
        assertEquals("vst_demand_minutes", d.run().usedFeatures().get(1));
        assertTrue(d.kScores().get(0).isSelected());
        assertEquals("normal", d.profiles().get(0).label().value());
        assertEquals(Integer.valueOf(2), d.recommendations().get(0).mechanicsPerShift());
        assertEquals("success", d.recommendations().get(0).gapColor());
        assertTrue(d.disclaimer().startsWith("Estimasi"));
    }

    @Test
    public void detail_run_gagal_membawa_error_tanpa_profil() {
        String json = "{\"data\":{"
                + "\"run\":{\"id\":4,\"status\":{\"value\":\"failed\",\"label\":\"Gagal\"},"
                + "\"unit\":{\"value\":\"daily\",\"label\":\"Harian\"},\"date_from\":\"2026-09-01\","
                + "\"date_to\":\"2026-11-30\",\"n_points\":null,\"selected_k\":null,\"silhouette\":null,"
                + "\"quality_flag\":null,\"error\":{\"code\":\"NOT_ENOUGH_DATA\",\"message\":\"Data kurang\"}},"
                + "\"k_scores\":[],\"profiles\":[],\"recommendations\":[],"
                + "\"disclaimer\":\"Estimasi deskriptif dari pola historis.\"}}";

        Type tipe = new TypeToken<Wrapped<RunDetail>>() {}.getType();
        RunDetail d = ((Wrapped<RunDetail>) gson.fromJson(json, tipe)).data();

        assertEquals("failed", d.run().status().value());
        assertEquals("Data kurang", d.run().error().message());
        assertNull(d.run().selectedK());
        assertTrue(d.profiles().isEmpty());
    }

    @Test
    public void hasil_run_berhalaman_memetakan_titik_harian() {
        // Sampel nyata GET /clustering-runs/6/results?page=1 (id 59).
        String json = "{\"data\":[{\"id\":59,\"period_key\":\"2026-09-01\","
                + "\"period_start\":\"2026-09-01\",\"period_end\":\"2026-09-01\","
                + "\"label\":{\"value\":\"puncak\",\"label\":\"Puncak\"},"
                + "\"feature_values\":[10,5250,0,1581,4],\"silhouette_sample\":0.1389,"
                + "\"distance_to_centroid\":2.4482,\"is_censored\":false,\"is_outlier\":false},"
                + "{\"id\":60,\"period_key\":\"2026-09-02\",\"period_start\":\"2026-09-02\","
                + "\"period_end\":\"2026-09-02\",\"label\":null,\"feature_values\":[],"
                + "\"silhouette_sample\":null,\"distance_to_centroid\":null,"
                + "\"is_censored\":true,\"is_outlier\":false}],"
                + "\"links\":{},\"meta\":{\"current_page\":1,\"last_page\":2,\"total\":85}}";

        Type tipe = new TypeToken<Paged<RunResultItem>>() {}.getType();
        Paged<RunResultItem> halaman = gson.fromJson(json, tipe);

        RunResultItem titik = halaman.data().get(0);
        assertEquals(59, titik.id());
        assertEquals("2026-09-01", titik.periodKey());
        assertEquals("puncak", titik.label().value());
        assertEquals(5, titik.featureValues().size());
        assertEquals(Double.valueOf(5250.0), titik.featureValues().get(1));
        assertEquals(Double.valueOf(0.1389), titik.silhouetteSample());
        assertEquals(false, titik.censored());

        assertNull(halaman.data().get(1).label());
        assertNull(halaman.data().get(1).silhouetteSample());
        assertEquals(true, halaman.data().get(1).censored());
        assertEquals(2, halaman.meta().lastPage());
    }

    @Test
    public void detail_run_antri_tanpa_error_dan_tanpa_angka() {
        String json = "{\"data\":{"
                + "\"run\":{\"id\":3,\"status\":{\"value\":\"queued\",\"label\":\"Antre\"},"
                + "\"unit\":{\"value\":\"daily\",\"label\":\"Harian\"},\"date_from\":\"2026-09-01\","
                + "\"date_to\":\"2026-11-30\",\"n_points\":null,\"selected_k\":null,\"silhouette\":null,"
                + "\"quality_flag\":null,\"error\":null},"
                + "\"k_scores\":null,\"profiles\":null,\"recommendations\":null,"
                + "\"disclaimer\":\"Estimasi deskriptif dari pola historis.\"}}";

        Type tipe = new TypeToken<Wrapped<RunDetail>>() {}.getType();
        RunDetail d = ((Wrapped<RunDetail>) gson.fromJson(json, tipe)).data();

        assertEquals("queued", d.run().status().value());
        assertNull(d.run().error());
        assertNull(d.kScores());
        assertNull(d.recommendations());
    }
}

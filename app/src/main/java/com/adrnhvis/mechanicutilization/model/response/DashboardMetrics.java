package com.adrnhvis.mechanicutilization.model.response;

import com.google.gson.annotations.SerializedName;

import java.util.List;
import java.util.Map;

/**
 * Field dashboard yang ditampilkan aplikasi (PRD §4.2). Field lain di JSON diabaikan Gson.
 * Semua angka mentah: menit, basis point, rupiah.
 */
public record DashboardMetrics(
        Period period,
        @SerializedName("billed_minutes") Integer billedMinutes,
        @SerializedName("recorded_minutes") Integer recordedMinutes,
        @SerializedName("utilization_bp") Integer utilizationBp,
        @SerializedName("idle_minutes") Integer idleMinutes,
        @SerializedName("efficiency_bp") Integer efficiencyBp,
        @SerializedName("value_recorded_rupiah") Long valueRecordedRupiah,
        @SerializedName("mo_done") Integer moDone,
        @SerializedName("mo_pending") Integer moPending,
        @SerializedName("mo_pending_breakdown") Map<String, Integer> moPendingBreakdown,
        @SerializedName("per_shift") Map<String, ShiftStat> perShift,
        @SerializedName("per_mechanic") List<MechanicStat> perMechanic,
        @SerializedName("anomaly_counts") Map<String, Integer> anomalyCounts) {

    public record Period(String start, String end, String label, int days) {}

    public record ShiftStat(
            Integer billed,
            Integer recorded,
            @SerializedName("utilization_bp") Integer utilizationBp) {}

    public record MechanicStat(
            @SerializedName("mechanic_id") int mechanicId,
            String code,
            String name,
            @SerializedName("utilization_bp") Integer utilizationBp,
            @SerializedName("efficiency_bp") Integer efficiencyBp,
            @SerializedName("recorded_minutes") Integer recordedMinutes) {}
}

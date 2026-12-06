package com.adrnhvis.mechanicutilization.model.response;

import com.google.gson.annotations.SerializedName;

/** Asumsi kontrak aktif (GET /settings). Hanya baca. */
public record SettingsInfo(
        @SerializedName("weekly_fee_rupiah") Long weeklyFeeRupiah,
        @SerializedName("mechanics_per_shift") Integer mechanicsPerShift,
        @SerializedName("minutes_per_shift") Integer minutesPerShift,
        @SerializedName("shifts_per_day") Integer shiftsPerDay,
        @SerializedName("days_per_week") Integer daysPerWeek,
        @SerializedName("default_vst_minutes") Integer defaultVstMinutes,
        @SerializedName("target_utilization_bp") Integer targetUtilizationBp,
        @SerializedName("day_basis") EnumValue dayBasis) {}

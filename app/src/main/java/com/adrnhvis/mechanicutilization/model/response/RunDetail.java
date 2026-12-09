package com.adrnhvis.mechanicutilization.model.response;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * Detail satu run (FEAT-11 bagian c). Untuk run gagal, profiles dan recommendations kosong.
 */
public record RunDetail(
        Run run,
        @SerializedName("k_scores") List<KScore> kScores,
        List<Profile> profiles,
        List<Recommendation> recommendations,
        String disclaimer) {

    public record Run(
            int id,
            EnumValue status,
            EnumValue unit,
            @SerializedName("date_from") String dateFrom,
            @SerializedName("date_to") String dateTo,
            @SerializedName("n_points") Integer nPoints,
            @SerializedName("selected_k") Integer selectedK,
            Double silhouette,
            @SerializedName("quality_flag") String qualityFlag,
            @SerializedName("used_features") List<String> usedFeatures,
            RunSummary.RunError error) {}

    public record KScore(int k, Double silhouette, Double inertia,
                         @SerializedName("is_selected") boolean isSelected) {}

    public record Profile(
            EnumValue label,
            @SerializedName("member_count") int memberCount,
            @SerializedName("member_percent") int memberPercent,
            @SerializedName("feature_means") List<FeatureMean> featureMeans,
            @SerializedName("censored_percent") Double censoredPercent,
            @SerializedName("vst_default_percent") Double vstDefaultPercent,
            @SerializedName("vst_default_warning") boolean vstDefaultWarning) {}

    /** Rata-rata fitur pada satu cluster, mis. vst_demand_minutes = 1820. */
    public record FeatureMean(String feature, Double value) {}

    public record Recommendation(
            EnumValue label,
            @SerializedName("need_hours") Double needHours,
            @SerializedName("capacity_hours_per_mechanic") Double capacityHoursPerMechanic,
            @SerializedName("mechanics_per_day") Integer mechanicsPerDay,
            @SerializedName("mechanics_per_shift") Integer mechanicsPerShift,
            @SerializedName("contract_mechanics_per_shift") Integer contractMechanicsPerShift,
            @SerializedName("gap_vs_contract") Integer gapVsContract,
            @SerializedName("gap_text") String gapText,
            @SerializedName("gap_color") String gapColor) {}
}

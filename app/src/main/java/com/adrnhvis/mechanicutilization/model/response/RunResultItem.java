package com.adrnhvis.mechanicutilization.model.response;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * Satu titik hasil run per hari (FEAT-11 bagian c, endpoint results).
 * Belum ditampilkan (PRD §4.4); disiapkan untuk grafik scatter (§10).
 * feature_values sejajar dengan used_features pada run.
 */
public record RunResultItem(
        int id,
        @SerializedName("period_key") String periodKey,
        @SerializedName("period_start") String periodStart,
        @SerializedName("period_end") String periodEnd,
        EnumValue label,
        @SerializedName("feature_values") List<Double> featureValues,
        @SerializedName("silhouette_sample") Double silhouetteSample,
        @SerializedName("distance_to_centroid") Double distanceToCentroid,
        @SerializedName("is_censored") boolean censored,
        @SerializedName("is_outlier") boolean outlier) {
}

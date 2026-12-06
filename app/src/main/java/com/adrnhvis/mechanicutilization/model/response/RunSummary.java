package com.adrnhvis.mechanicutilization.model.response;

import com.google.gson.annotations.SerializedName;

public record RunSummary(
        int id,
        EnumValue status,
        EnumValue unit,
        @SerializedName("date_from") String dateFrom,
        @SerializedName("date_to") String dateTo,
        @SerializedName("n_points") Integer nPoints,
        @SerializedName("selected_k") Integer selectedK,
        Double silhouette,
        @SerializedName("quality_flag") String qualityFlag,
        RunError error) {

    public record RunError(String code, String message) {}
}

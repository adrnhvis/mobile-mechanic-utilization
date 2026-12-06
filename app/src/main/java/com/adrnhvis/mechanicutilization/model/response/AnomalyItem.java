package com.adrnhvis.mechanicutilization.model.response;

import com.google.gson.annotations.SerializedName;

public record AnomalyItem(
        int id,
        EnumValue code,
        EnumValue severity,
        @SerializedName("sheet_name") String sheetName,
        @SerializedName("excel_row") Integer excelRow,
        @SerializedName("work_date") String workDate,
        String message) {}

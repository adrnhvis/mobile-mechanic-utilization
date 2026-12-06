package com.adrnhvis.mechanicutilization.model.response;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** Balasan berhalaman: {"data": [...], "links": {...}, "meta": {...}}. */
public record Paged<T>(List<T> data, Meta meta) {

    public record Meta(
            @SerializedName("current_page") int currentPage,
            @SerializedName("last_page") int lastPage,
            int total) {}
}

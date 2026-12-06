package com.adrnhvis.mechanicutilization.model.request;

import com.google.gson.annotations.SerializedName;

public record LoginRequest(
        String email,
        String password,
        @SerializedName("device_name") String deviceName) {}

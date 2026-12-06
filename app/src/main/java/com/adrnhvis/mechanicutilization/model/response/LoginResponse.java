package com.adrnhvis.mechanicutilization.model.response;

import com.google.gson.annotations.SerializedName;

public record LoginResponse(
        String token,
        @SerializedName("token_type") String tokenType,
        @SerializedName("expires_at") String expiresAt,
        UserInfo user) {}

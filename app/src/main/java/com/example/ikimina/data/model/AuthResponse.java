package com.example.ikimina.data.model;

import com.google.gson.annotations.SerializedName;

public class AuthResponse {
    @SerializedName("token")
    private String token;

    @SerializedName("access_token")
    private String accessToken;

    @SerializedName("refresh_token")
    private String refreshToken;

    @SerializedName("must_change_password")
    private Boolean mustChangePassword;

    @SerializedName("user")
    private UserDto user;

    public String getToken() {
        return accessToken != null ? accessToken : token;
    }

    public String getAccessToken() {
        return getToken();
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public UserDto getUser() {
        return user;
    }

    public boolean isMustChangePassword() {
        if (mustChangePassword != null) {
            return mustChangePassword;
        }
        return user != null && user.isMustChangePassword();
    }
}

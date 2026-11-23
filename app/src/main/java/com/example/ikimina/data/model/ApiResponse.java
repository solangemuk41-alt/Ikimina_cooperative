package com.example.ikimina.data.model;

import com.google.gson.annotations.SerializedName;

public class ApiResponse<T> {
    @SerializedName("success")
    private boolean success;

    @SerializedName("message")
    private String message;

    @SerializedName("data")
    private T data;

    @SerializedName("status")
    private String status;

    @SerializedName("has_active_period")
    private Boolean hasActivePeriod;

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Boolean getHasActivePeriod() {
        return hasActivePeriod;
    }

    public boolean hasActivePeriod() {
        return Boolean.TRUE.equals(hasActivePeriod);
    }

    public void setHasActivePeriod(Boolean hasActivePeriod) {
        this.hasActivePeriod = hasActivePeriod;
    }
}

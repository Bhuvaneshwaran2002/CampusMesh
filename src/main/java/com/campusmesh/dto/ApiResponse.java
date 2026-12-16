package com.campusmesh.dto;

public class ApiResponse {

    private final boolean success;
    private int status;
    private String message;
    private Object data;

    public ApiResponse(int status, String message) {
        this(status >= 200 && status < 300, status, message, null);
    }

    public ApiResponse(boolean success, int status, String message, Object data) {
        this.success = success;
        this.status = status;
        this.message = message;
        this.data = data;
    }

    public boolean isSuccess() {
        return success;
    }

    public int getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }

    public Object getData() {
        return data;
    }
}

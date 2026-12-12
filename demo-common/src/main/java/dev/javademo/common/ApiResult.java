package dev.javademo.common;

public record ApiResult<T>(String code, String message, T data) {
    public static <T> ApiResult<T> success(T data) {
        return new ApiResult<>("OK", "success", data);
    }

    public static ApiResult<Void> error(String code, String message) {
        return new ApiResult<>(code, message, null);
    }
}

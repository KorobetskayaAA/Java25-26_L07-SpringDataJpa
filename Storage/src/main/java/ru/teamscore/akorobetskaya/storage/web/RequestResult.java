package ru.teamscore.akorobetskaya.storage.web;

import lombok.Data;

@Data
public class RequestResult<T> {
    String status;
    String message;
    T data;

    private RequestResult(String status, String message, T data) {
        this.status = status;
        this.message = message;
        this.data = data;
    }

    public static <T> RequestResult<T> success(T data) {
        return new RequestResult<T>("success", "", data);
    }

    public static <T> RequestResult<T> fail(String error, T data) {
        return new RequestResult<T>("error", error, data);
    }
}

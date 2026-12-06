package com.adrnhvis.mechanicutilization.util;

/**
 * Hasil operasi jaringan untuk ViewModel: Loading, Success, atau Error.
 */
public abstract class Result<T> {

    private Result() {}

    public static final class Loading<T> extends Result<T> {}

    public static final class Success<T> extends Result<T> {
        private final T data;

        public Success(T data) {
            this.data = data;
        }

        public T getData() {
            return data;
        }
    }

    public static final class Error<T> extends Result<T> {
        private final int httpCode;
        private final String message;

        public Error(int httpCode, String message) {
            this.httpCode = httpCode;
            this.message = message;
        }

        /** 0 bila gagal di tingkat jaringan (tanpa balasan HTTP). */
        public int getHttpCode() {
            return httpCode;
        }

        public String getMessage() {
            return message;
        }
    }
}

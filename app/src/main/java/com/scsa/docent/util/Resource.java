package com.scsa.docent.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** ViewModel → 화면으로 전달하는 상태 래퍼 (LiveData<Resource<T>>) */
public final class Resource<T> {

    public enum Status { LOADING, SUCCESS, ERROR }

    @NonNull public final Status status;
    @Nullable public final T data;
    @Nullable public final Exception error;

    private Resource(@NonNull Status status, @Nullable T data, @Nullable Exception error) {
        this.status = status;
        this.data = data;
        this.error = error;
    }

    public static <T> Resource<T> loading() {
        return new Resource<>(Status.LOADING, null, null);
    }

    public static <T> Resource<T> success(@Nullable T data) {
        return new Resource<>(Status.SUCCESS, data, null);
    }

    public static <T> Resource<T> error(@NonNull Exception e) {
        return new Resource<>(Status.ERROR, null, e);
    }

    public boolean isLoading() { return status == Status.LOADING; }
    public boolean isSuccess() { return status == Status.SUCCESS; }
    public boolean isError() { return status == Status.ERROR; }
}

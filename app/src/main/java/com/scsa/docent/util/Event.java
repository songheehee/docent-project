package com.scsa.docent.util;

import androidx.annotation.Nullable;

/**
 * 한 번만 처리해야 하는 결과 (토스트, 화면 이동).
 * 화면을 돌려 LiveData 가 다시 전달돼도 getIfNotHandled() 는 처음 한 번만 값을 준다.
 */
public class Event<T> {

    private final T content;
    private boolean handled;

    public Event(T content) {
        this.content = content;
    }

    @Nullable
    public T getIfNotHandled() {
        if (handled) return null;
        handled = true;
        return content;
    }

    public T peek() {
        return content;
    }
}

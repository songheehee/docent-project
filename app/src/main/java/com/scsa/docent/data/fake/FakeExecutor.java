package com.scsa.docent.data.fake;

import android.os.Handler;
import android.os.Looper;

import com.scsa.docent.data.repository.ResultCallback;

import java.util.function.Supplier;

/** 네트워크처럼 조금 늦게, 메인 스레드에서 결과를 돌려준다. */
final class FakeExecutor {
    private static final long DELAY_MS = 250;

    private final Handler handler = new Handler(Looper.getMainLooper());

    <T> void run(Supplier<T> work, ResultCallback<T> callback) {
        handler.postDelayed(() -> {
            T result;
            try {
                result = work.get();
            } catch (IllegalStateException e) {
                callback.onError(e);
                return;
            }
            callback.onSuccess(result);
        }, DELAY_MS);
    }

    void runVoid(Runnable work, ResultCallback<Void> callback) {
        run(() -> {
            work.run();
            return null;
        }, callback);
    }
}

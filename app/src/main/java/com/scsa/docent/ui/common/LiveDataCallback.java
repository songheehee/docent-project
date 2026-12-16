package com.scsa.docent.ui.common;

import androidx.lifecycle.MutableLiveData;

import com.scsa.docent.data.repository.ResultCallback;

/** Repository 결과를 성공이면 target 에, 실패면 error 에 담는다. */
public class LiveDataCallback<T> implements ResultCallback<T> {
    private final MutableLiveData<T> target;
    private final MutableLiveData<String> error;

    public LiveDataCallback(MutableLiveData<T> target, MutableLiveData<String> error) {
        this.target = target;
        this.error = error;
    }

    @Override
    public void onSuccess(T data) {
        target.setValue(data);
    }

    @Override
    public void onError(Exception e) {
        error.setValue(e.getMessage());
    }
}

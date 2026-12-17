package com.scsa.docent.ui.record;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.scsa.docent.R;
import com.scsa.docent.audio.Recording;
import com.scsa.docent.audio.VoiceRecorder;
import com.scsa.docent.util.Event;

import java.io.IOException;

/** 화면을 돌려도 녹음이 이어지도록 녹음기를 여기서 갖는다. */
public class RecordViewModel extends AndroidViewModel {
    final HallNickname nickname = new HallNickname();
    final VoiceRecorder recorder;
    private final MutableLiveData<Event<Recording>> ready = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();

    public RecordViewModel(@NonNull Application app) {
        super(app);
        recorder = new VoiceRecorder(app);
    }

    /** 확인 화면으로 넘길 오디오. */
    LiveData<Event<Recording>> getReady() {
        return ready;
    }

    LiveData<String> getError() {
        return error;
    }

    void showError(@StringRes int message) {
        error.setValue(getApplication().getString(message));
    }

    /** 마이크 권한을 받은 뒤에 부른다. */
    void start() {
        error.setValue(null);
        try {
            recorder.start();
        } catch (IOException e) {
            showError(R.string.record_failed);
        }
    }

    void finish() {
        Recording recording = recorder.finish();
        if (recording == null) showError(R.string.record_too_short);
        else ready.setValue(new Event<>(recording));
    }

    @Override
    protected void onCleared() {
        recorder.discard();
    }
}

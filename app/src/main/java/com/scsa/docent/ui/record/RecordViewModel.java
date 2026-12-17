package com.scsa.docent.ui.record;

import android.app.Application;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.scsa.docent.R;
import com.scsa.docent.audio.AudioFiles;
import com.scsa.docent.audio.Recording;
import com.scsa.docent.audio.VoiceRecorder;
import com.scsa.docent.util.Event;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 화면을 돌려도 녹음이 이어지도록 녹음기를 여기서 갖는다. */
public class RecordViewModel extends AndroidViewModel {
    final HallNickname nickname = new HallNickname();
    final VoiceRecorder recorder;
    final MutableLiveData<Boolean> importTab = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> importing = new MutableLiveData<>(false);
    private final MutableLiveData<Event<Recording>> ready = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public RecordViewModel(@NonNull Application app) {
        super(app);
        recorder = new VoiceRecorder(app);
    }

    LiveData<Boolean> getImporting() {
        return importing;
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

    void importFile(Uri uri) {
        error.setValue(null);
        importing.setValue(true);
        executor.execute(() -> {
            try {
                ready.postValue(new Event<>(AudioFiles.importFrom(getApplication(), uri)));
            } catch (IOException e) {
                error.postValue(getApplication().getString(R.string.record_import_failed));
            }
            importing.postValue(false);
        });
    }

    @Override
    protected void onCleared() {
        executor.shutdown();
        recorder.discard();
    }
}

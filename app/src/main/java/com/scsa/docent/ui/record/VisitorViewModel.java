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
import com.scsa.docent.data.repository.ResultCallback;
import com.scsa.docent.di.ServiceLocator;
import com.scsa.docent.util.UiUtil;

import java.io.IOException;

public class VisitorViewModel extends AndroidViewModel {
    /** UNSENT 는 녹음을 마쳤지만 전달하지 못해 다시 보낼 수 있는 상태. */
    enum Step { RECORD, SENDING, UNSENT, DONE }

    final VoiceRecorder recorder;
    private final MutableLiveData<Step> step = new MutableLiveData<>(Step.RECORD);
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private Recording recording;

    public VisitorViewModel(@NonNull Application app) {
        super(app);
        recorder = new VoiceRecorder(app);
    }

    LiveData<Step> getStep() {
        return step;
    }

    LiveData<String> getError() {
        return error;
    }

    /** 전달하려고 마친 녹음의 길이. 아직 없으면 0. */
    long getRecordedMs() {
        return recording == null ? 0 : recording.durationMs;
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

    /** 녹음을 마치고 전달한다. 전달하지 못한 녹음이 있으면 그것을 다시 보낸다. */
    void send(String exhibitId, String visitorName) {
        if (recording == null) recording = recorder.finish();
        if (recording == null) {
            showError(R.string.record_too_short);
            return;
        }
        error.setValue(null);
        step.setValue(Step.SENDING);
        ServiceLocator.memoryRepository().addVisitorMemory(exhibitId, recording.file,
                recording.durationMs, visitorName, new ResultCallback<>() {
                    @Override
                    public void onSuccess(Void result) {
                        deleteRecording();
                        step.setValue(Step.DONE);
                    }

                    @Override
                    public void onError(Exception e) {
                        error.setValue(UiUtil.message(getApplication(), e));
                        step.setValue(Step.UNSENT);
                    }
                });
    }

    /** 녹음을 버리고 처음부터 다시 한다. */
    void redo() {
        recorder.discard();
        deleteRecording();
        error.setValue(null);
        step.setValue(Step.RECORD);
    }

    private void deleteRecording() {
        if (recording != null) recording.file.delete();
        recording = null;
    }

    @Override
    protected void onCleared() {
        recorder.discard();
        deleteRecording();
    }
}

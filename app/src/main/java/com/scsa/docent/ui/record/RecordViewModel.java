package com.scsa.docent.ui.record;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.scsa.docent.R;
import com.scsa.docent.audio.AudioPlayer;
import com.scsa.docent.audio.Recording;
import com.scsa.docent.audio.VoiceRecorder;
import com.scsa.docent.data.model.Memory;
import com.scsa.docent.data.repository.ResultCallback;
import com.scsa.docent.di.ServiceLocator;

import java.io.IOException;

/**
 * 녹음 → 미리 듣기 → 제목 쓰고 등록까지 한 화면에서 한다.
 * 화면을 돌려도 녹음과 미리 듣기가 이어지도록 녹음기와 플레이어를 여기서 갖는다.
 */
public class RecordViewModel extends AndroidViewModel {
    final HallNickname nickname = new HallNickname();
    final VoiceRecorder recorder;
    final AudioPlayer player;
    /** 녹음을 마친 소리. null 이면 녹음하는 중 */
    private final MutableLiveData<Recording> recording = new MutableLiveData<>();
    private final MutableLiveData<Boolean> saving = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> saved = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private String exhibitId;

    public RecordViewModel(@NonNull Application app) {
        super(app);
        recorder = new VoiceRecorder(app);
        player = new AudioPlayer(app, () -> error.setValue(app.getString(R.string.player_failed)));
    }

    void setExhibit(String exhibitId) {
        this.exhibitId = exhibitId;
    }

    LiveData<Recording> getRecording() {
        return recording;
    }

    LiveData<Boolean> getSaving() {
        return saving;
    }

    LiveData<Boolean> getSaved() {
        return saved;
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

    /** 녹음을 마치고 미리 듣기로 넘어간다. */
    void finish() {
        Recording done = recorder.finish();
        if (done == null) {
            showError(R.string.record_too_short);
            return;
        }
        error.setValue(null);
        player.open(done.file, false);
        recording.setValue(done);
    }

    /** 녹음한 것을 버리고 처음부터 다시 녹음한다. */
    void redo() {
        player.release();
        deleteRecording();
        recorder.discard();
        error.setValue(null);
    }

    void save(String title) {
        Recording done = recording.getValue();
        if (done == null || Boolean.TRUE.equals(saving.getValue())) return;
        if (title.isEmpty()) {
            showError(R.string.register_need_title);
            return;
        }
        player.pause();
        error.setValue(null);
        saving.setValue(true);
        ServiceLocator.memoryRepository().addMemory(exhibitId, done.file, done.durationMs,
                title, new ResultCallback<>() {
                    @Override
                    public void onSuccess(Memory memory) {
                        saved.setValue(true);
                    }

                    @Override
                    public void onError(Exception e) {
                        saving.setValue(false);
                        error.setValue(e.getMessage());
                    }
                });
    }

    private void deleteRecording() {
        Recording done = recording.getValue();
        if (done != null) done.file.delete();
        recording.setValue(null);
    }

    /** 등록했거나 나갔으므로 폰에 남은 녹음은 지운다. */
    @Override
    protected void onCleared() {
        player.release();
        recorder.discard();
        Recording done = recording.getValue();
        if (done != null) done.file.delete();
    }
}

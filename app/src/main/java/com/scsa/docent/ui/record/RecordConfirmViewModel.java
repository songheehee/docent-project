package com.scsa.docent.ui.record;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.scsa.docent.R;
import com.scsa.docent.audio.AudioPlayer;
import com.scsa.docent.audio.Recording;
import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.data.model.Memory;
import com.scsa.docent.data.repository.ResultCallback;
import com.scsa.docent.di.ServiceLocator;
import com.scsa.docent.ui.common.LiveDataCallback;

public class RecordConfirmViewModel extends AndroidViewModel {
    final HallNickname nickname = new HallNickname();
    final AudioPlayer player;
    final MutableLiveData<Boolean> isSound = new MutableLiveData<>(false);
    private final MutableLiveData<Exhibit> exhibit = new MutableLiveData<>();
    private final MutableLiveData<Boolean> saving = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> saved = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private String exhibitId;
    private Recording recording;

    public RecordConfirmViewModel(@NonNull Application app) {
        super(app);
        player = new AudioPlayer(app, () -> error.setValue(app.getString(R.string.player_failed)));
    }

    LiveData<Exhibit> getExhibit() {
        return exhibit;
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

    void load(String exhibitId, Recording recording) {
        if (this.recording != null) return;
        this.exhibitId = exhibitId;
        this.recording = recording;
        player.open(recording.file, false);
        nickname.load(exhibitId);
        ServiceLocator.exhibitRepository().getExhibit(
                exhibitId, new LiveDataCallback<>(exhibit, error));
    }

    void save(String title) {
        if (Boolean.TRUE.equals(saving.getValue())) return;
        player.pause();
        error.setValue(null);
        saving.setValue(true);
        String type = recording.imported ? Memory.TYPE_IMPORTED
                : Boolean.TRUE.equals(isSound.getValue()) ? Memory.TYPE_SOUND : Memory.TYPE_VOICE;
        ServiceLocator.memoryRepository().addMemory(exhibitId, recording.file, recording.durationMs,
                type, title.isEmpty() ? null : title, new ResultCallback<>() {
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

    /** 등록했거나 다시 녹음하러 갔으므로 폰에 남은 녹음은 지운다. */
    @Override
    protected void onCleared() {
        player.release();
        if (recording != null) recording.file.delete();
    }
}

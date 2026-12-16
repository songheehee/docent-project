package com.scsa.docent.ui.player;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.scsa.docent.R;
import com.scsa.docent.audio.AudioPlayer;
import com.scsa.docent.di.ServiceLocator;
import com.scsa.docent.ui.common.LiveDataCallback;
import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.data.model.Memory;
import com.scsa.docent.data.repository.ResultCallback;

import java.io.File;
import java.util.List;

/** 한 전시품의 추억을 하나씩 재생한다. 화면을 돌려도 재생이 이어지도록 여기서 플레이어를 갖는다. */
public class PlayerViewModel extends AndroidViewModel {
    private final MutableLiveData<Exhibit> exhibit = new MutableLiveData<>();
    private final MutableLiveData<Integer> index = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();

    private final AudioPlayer player;
    private List<Memory> memories;
    private boolean cleared;

    public PlayerViewModel(@NonNull Application app) {
        super(app);
        player = new AudioPlayer(app, () -> error.setValue(app.getString(R.string.player_failed)));
    }

    LiveData<Exhibit> getExhibit() {
        return exhibit;
    }

    /** index 가 정해진 뒤에는 늘 값이 있다. */
    List<Memory> getMemories() {
        return memories;
    }

    LiveData<Integer> getIndex() {
        return index;
    }

    LiveData<Boolean> getPlaying() {
        return player.getPlaying();
    }

    LiveData<String> getError() {
        return error;
    }

    /** 목록에서 고른 추억부터 재생한다. */
    void open(String exhibitId, String memoryId) {
        if (memories != null) return;
        ServiceLocator.exhibitRepository().getExhibit(
                exhibitId, new LiveDataCallback<>(exhibit, error));
        ServiceLocator.memoryRepository().getMemories(exhibitId, new ResultCallback<>() {
            @Override
            public void onSuccess(List<Memory> data) {
                if (cleared) return;
                memories = data;
                for (int i = 0; i < data.size(); i++) {
                    if (data.get(i).getId().equals(memoryId)) {
                        select(i);
                        return;
                    }
                }
                fail(getApplication().getString(R.string.player_failed));
            }

            @Override
            public void onError(Exception e) {
                fail(e.getMessage());
            }
        });
    }

    void move(int step) {
        if (index.getValue() != null) select(index.getValue() + step);
    }

    private void select(int newIndex) {
        if (newIndex < 0 || newIndex >= memories.size()) return;
        player.release();
        error.setValue(null);
        index.setValue(newIndex);
        Memory memory = memories.get(newIndex);
        ServiceLocator.memoryRepository().downloadAudio(
                memory, getApplication().getCacheDir(), new ResultCallback<>() {
            @Override
            public void onSuccess(File file) {
                if (isWaitingFor(memory)) player.open(file, true);
            }

            @Override
            public void onError(Exception e) {
                if (isWaitingFor(memory)) fail(e.getMessage());
            }
        });
    }

    /** 소리를 받아오는 사이에 다른 추억으로 넘어갔거나 화면을 닫았으면 무시한다. */
    private boolean isWaitingFor(Memory memory) {
        return !cleared && !player.isOpen()
                && memories.get(index.getValue()) == memory;
    }

    void toggle() {
        if (player.isOpen()) player.toggle();
        else if (index.getValue() != null) select(index.getValue());
    }

    void pause() {
        player.pause();
    }

    void seekTo(float fraction) {
        player.seekTo(fraction);
    }

    int getPosition() {
        return player.getPosition();
    }

    /** 파일을 열기 전에는 목록에 있던 길이를 쓴다. */
    long getDuration() {
        if (player.getDuration() > 0) return player.getDuration();
        return index.getValue() == null ? 0 : memories.get(index.getValue()).getDurationMs();
    }

    private void fail(String message) {
        player.release();
        error.setValue(message);
    }

    @Override
    protected void onCleared() {
        cleared = true;
        player.release();
    }
}

package com.scsa.docent.ui.player;

import android.app.Application;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.scsa.docent.R;
import com.scsa.docent.di.ServiceLocator;
import com.scsa.docent.ui.common.LiveDataCallback;
import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.data.model.Memory;
import com.scsa.docent.data.repository.ResultCallback;

import java.io.File;
import java.io.IOException;
import java.util.List;

/** 한 전시품의 추억을 하나씩 재생한다. 화면을 돌려도 재생이 이어지도록 여기서 MediaPlayer 를 갖는다. */
public class PlayerViewModel extends AndroidViewModel {
    private static final AudioAttributes SPEECH = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build();

    private final MutableLiveData<Exhibit> exhibit = new MutableLiveData<>();
    private final MutableLiveData<Integer> index = new MutableLiveData<>();
    private final MutableLiveData<Boolean> playing = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>();

    private final AudioManager audioManager;
    private final AudioFocusRequest focusRequest;
    private List<Memory> memories;
    private MediaPlayer player;
    private boolean prepared;
    private boolean cleared;

    public PlayerViewModel(@NonNull Application app) {
        super(app);
        audioManager = (AudioManager) app.getSystemService(Context.AUDIO_SERVICE);
        focusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(SPEECH)
                .setOnAudioFocusChangeListener(change -> {
                    if (change < 0) pause();
                })
                .build();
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
        return playing;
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
        release();
        error.setValue(null);
        index.setValue(newIndex);
        Memory memory = memories.get(newIndex);
        ServiceLocator.memoryRepository().downloadAudio(
                memory, getApplication().getCacheDir(), new ResultCallback<>() {
            @Override
            public void onSuccess(File file) {
                if (isWaitingFor(memory)) prepare(file);
            }

            @Override
            public void onError(Exception e) {
                if (isWaitingFor(memory)) fail(e.getMessage());
            }
        });
    }

    /** 소리를 받아오는 사이에 다른 추억으로 넘어갔거나 화면을 닫았으면 무시한다. */
    private boolean isWaitingFor(Memory memory) {
        return !cleared && player == null
                && memories.get(index.getValue()) == memory;
    }

    private void prepare(File file) {
        player = new MediaPlayer();
        player.setAudioAttributes(SPEECH);
        player.setOnPreparedListener(p -> {
            prepared = true;
            play();
        });
        // 다음 추억으로 저절로 넘어가지 않는다
        player.setOnCompletionListener(p -> stopped());
        player.setOnErrorListener((p, what, extra) -> {
            fail(getApplication().getString(R.string.player_failed));
            return true;
        });
        try {
            player.setDataSource(file.getAbsolutePath());
            player.prepareAsync();
        } catch (IOException e) {
            fail(getApplication().getString(R.string.player_failed));
        }
    }

    void toggle() {
        if (Boolean.TRUE.equals(playing.getValue())) pause();
        else if (prepared) play();
        else if (player == null && index.getValue() != null) select(index.getValue());
    }

    private void play() {
        int focus = audioManager.requestAudioFocus(focusRequest);
        if (focus != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return;
        player.start();
        playing.setValue(true);
    }

    void pause() {
        if (!Boolean.TRUE.equals(playing.getValue())) return;
        player.pause();
        stopped();
    }

    private void stopped() {
        playing.setValue(false);
        audioManager.abandonAudioFocusRequest(focusRequest);
    }

    void seekTo(float fraction) {
        if (prepared) player.seekTo(Math.round(fraction * player.getDuration()));
    }

    int getPosition() {
        return prepared ? player.getCurrentPosition() : 0;
    }

    /** 파일을 열기 전에는 목록에 있던 길이를 쓴다. */
    long getDuration() {
        if (prepared) return player.getDuration();
        if (index.getValue() == null) return 0;
        return memories.get(index.getValue()).getDurationMs();
    }

    private void fail(String message) {
        release();
        error.setValue(message);
    }

    private void release() {
        prepared = false;
        if (player != null) player.release();
        player = null;
        stopped();
    }

    @Override
    protected void onCleared() {
        cleared = true;
        release();
    }
}

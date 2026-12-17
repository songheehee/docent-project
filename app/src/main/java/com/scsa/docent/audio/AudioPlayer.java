package com.scsa.docent.audio;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.io.File;
import java.io.IOException;

/** 추억 한 개를 재생한다. 메인 스레드에서만 쓴다. */
public class AudioPlayer {
    private static final AudioAttributes SPEECH = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build();

    private final AudioManager audioManager;
    private final AudioFocusRequest focusRequest;
    private final Runnable onError;
    private final MutableLiveData<Boolean> playing = new MutableLiveData<>(false);
    private MediaPlayer player;
    private boolean prepared;

    /** @param onError 열거나 재생하지 못했을 때. 플레이어는 이미 정리된 상태다. */
    public AudioPlayer(Context context, Runnable onError) {
        this.onError = onError;
        audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        focusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(SPEECH)
                .setOnAudioFocusChangeListener(change -> {
                    if (change < 0) pause();
                })
                .build();
    }

    public LiveData<Boolean> getPlaying() {
        return playing;
    }

    public boolean isOpen() {
        return player != null;
    }

    public void open(File file, boolean playWhenReady) {
        release();
        if (playWhenReady) Playback.get().pause(); // 듣던 추억과 겹치지 않게
        player = new MediaPlayer();
        player.setAudioAttributes(SPEECH);
        player.setOnPreparedListener(p -> {
            prepared = true;
            if (playWhenReady) play();
        });
        player.setOnCompletionListener(p -> stopped());
        player.setOnErrorListener((p, what, extra) -> {
            fail();
            return true;
        });
        try {
            player.setDataSource(file.getAbsolutePath());
            player.prepareAsync();
        } catch (IOException e) {
            fail();
        }
    }

    public void toggle() {
        if (Boolean.TRUE.equals(playing.getValue())) pause();
        else if (prepared) play();
    }

    private void play() {
        int focus = audioManager.requestAudioFocus(focusRequest);
        if (focus != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return;
        player.start();
        playing.setValue(true);
    }

    public void pause() {
        if (!Boolean.TRUE.equals(playing.getValue())) return;
        player.pause();
        stopped();
    }

    private void stopped() {
        playing.setValue(false);
        audioManager.abandonAudioFocusRequest(focusRequest);
    }

    /** @param fraction 0~1 */
    public void seekTo(float fraction) {
        if (prepared) player.seekTo(Math.round(fraction * player.getDuration()));
    }

    public int getPosition() {
        return prepared ? player.getCurrentPosition() : 0;
    }

    /** 아직 열리지 않았으면 0. */
    public int getDuration() {
        return prepared ? player.getDuration() : 0;
    }

    private void fail() {
        release();
        onError.run();
    }

    public void release() {
        prepared = false;
        if (player != null) player.release();
        player = null;
        stopped();
    }
}

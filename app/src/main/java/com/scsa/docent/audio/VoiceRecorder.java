package com.scsa.docent.audio;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.scsa.docent.data.model.Memory;

import java.io.File;
import java.io.IOException;

/**
 * 추억 녹음 (AAC, .m4a). 메인 스레드에서만 쓴다.
 * 마이크 권한은 start 를 부르기 전에 화면에서 받아 둔다.
 */
public class VoiceRecorder {
    public enum State { IDLE, RECORDING, PAUSED }

    private static final long MIN_DURATION_MS = 1000;
    private static final long TICK_MS = 100;

    private final Context context;
    private final AudioManager audioManager;
    private final AudioFocusRequest focusRequest;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::tick;
    private final MutableLiveData<State> state = new MutableLiveData<>(State.IDLE);
    private final MutableLiveData<Long> elapsed = new MutableLiveData<>(0L);

    private MediaRecorder recorder;
    private File file;
    private long recordedMs; // 지금 구간 이전까지 녹음한 길이
    private long startedAt;

    public VoiceRecorder(Context context) {
        this.context = context.getApplicationContext();
        audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        // 녹음하는 동안 다른 앱의 음악을 멈추고, 전화가 오면 녹음을 멈춘다
        focusRequest = new AudioFocusRequest.Builder(
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build())
                .setOnAudioFocusChangeListener(change -> {
                    if (change < 0) pause();
                })
                .build();
    }

    public LiveData<State> getState() {
        return state;
    }

    public LiveData<Long> getElapsed() {
        return elapsed;
    }

    /** 최대 길이를 채워서 더 녹음할 수 없는지. */
    public boolean isFull() {
        return elapsed.getValue() >= Memory.MAX_DURATION_MS;
    }

    /** @throws IOException 다른 앱이 마이크를 쓰고 있는 등 녹음을 시작할 수 없을 때 */
    public void start() throws IOException {
        if (state.getValue() != State.IDLE) return;
        Playback.get().pause(); // 듣던 추억이 녹음에 들어가지 않게
        file = AudioFiles.newFile(context);
        recorder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                ? new MediaRecorder(context) : new MediaRecorder();
        try {
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            recorder.setAudioChannels(1);
            recorder.setAudioSamplingRate(44_100);
            recorder.setAudioEncodingBitRate(96_000);
            recorder.setOutputFile(file.getAbsolutePath());
            recorder.prepare();
            audioManager.requestAudioFocus(focusRequest);
            recorder.start();
        } catch (IOException | RuntimeException e) {
            discard();
            throw new IOException("Cannot start recording", e);
        }
        recordedMs = 0;
        run();
    }

    public void pause() {
        if (state.getValue() != State.RECORDING) return;
        recorder.pause();
        recordedMs = currentMs();
        stopClock();
        state.setValue(State.PAUSED);
    }

    public void resume() {
        if (state.getValue() != State.PAUSED || isFull()) return;
        audioManager.requestAudioFocus(focusRequest);
        recorder.resume();
        run();
    }

    /** 녹음을 마치고 처음 상태로 돌아간다. 너무 짧거나 저장하지 못했으면 null. */
    @Nullable
    public Recording finish() {
        if (state.getValue() == State.IDLE) return null;
        pause();
        Recording result = null;
        if (recordedMs >= MIN_DURATION_MS) {
            try {
                recorder.stop();
                result = new Recording(file, recordedMs);
                file = null; // 이제 확인 화면이 맡는다
            } catch (RuntimeException ignored) {
                // 저장된 소리가 없다. 파일은 discard 가 지운다
            }
        }
        discard();
        return result;
    }

    /** 녹음하던 것을 버리고 처음 상태로 돌아간다. */
    public void discard() {
        if (recorder != null) recorder.release();
        recorder = null;
        if (file != null) file.delete();
        file = null;
        recordedMs = 0;
        stopClock();
        audioManager.abandonAudioFocusRequest(focusRequest);
        state.setValue(State.IDLE);
    }

    private void run() {
        startedAt = SystemClock.elapsedRealtime();
        state.setValue(State.RECORDING);
        handler.postDelayed(tick, TICK_MS);
    }

    /** 직전 측정 이후의 최대 입력값. 녹음 중에만 읽는다. */
    public int peak() {
        if (recorder == null || state.getValue() != State.RECORDING) return 0;
        try {
            return Math.max(0, recorder.getMaxAmplitude());
        } catch (IllegalStateException ignored) {
            return 0;
        }
    }

    private void tick() {
        elapsed.setValue(currentMs());
        if (isFull()) pause();
        else handler.postDelayed(tick, TICK_MS);
    }

    private void stopClock() {
        handler.removeCallbacks(tick);
        elapsed.setValue(recordedMs);
    }

    private long currentMs() {
        return Math.min(Memory.MAX_DURATION_MS,
                recordedMs + SystemClock.elapsedRealtime() - startedAt);
    }
}

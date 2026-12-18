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
import com.scsa.docent.data.model.ExhibitRequests.Visit;
import com.scsa.docent.data.model.Memory;
import com.scsa.docent.data.repository.ResultCallback;
import com.scsa.docent.di.ServiceLocator;
import com.scsa.docent.util.Event;
import com.scsa.docent.util.UiUtil;

import java.io.File;
import java.io.IOException;

public class VisitorViewModel extends AndroidViewModel {
    /**
     * REVIEW 는 녹음을 마치고 들어 본 뒤 보낼지 다시 할지 고르는 상태.
     * UNSENT 는 보내지 못해 다시 보낼 수 있는 상태.
     */
    enum Step { RECORD, REVIEW, SENDING, UNSENT, DONE }

    /** 보내기 전에 들어 보는 내 녹음. 내가 남긴 추억 목록의 id 와 겹치지 않는다 */
    static final String DRAFT_ID = "draft";

    final VoiceRecorder recorder;
    private final MutableLiveData<Step> step = new MutableLiveData<>(Step.RECORD);
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private final MutableLiveData<Visit> visit = new MutableLiveData<>();
    private final MutableLiveData<String> playingId = new MutableLiveData<>();
    private final MutableLiveData<Event<String>> message = new MutableLiveData<>();
    final AudioPlayer player;
    private Recording recording;
    private boolean cleared;

    public VisitorViewModel(@NonNull Application app) {
        super(app);
        recorder = new VoiceRecorder(app);
        player = new AudioPlayer(app, () -> showMessage(app.getString(R.string.player_failed)));
    }

    /** 사진, 추억 개수, 내가 남긴 추억 */
    LiveData<Visit> getVisit() {
        return visit;
    }

    /** 듣고 있거나 듣다가 멈춘 추억. 재생 중인지는 player 가 안다. */
    LiveData<String> getPlayingId() {
        return playingId;
    }

    /** 잠깐 보여줄 안내 */
    LiveData<Event<String>> getMessage() {
        return message;
    }

    private void showMessage(String text) {
        message.setValue(new Event<>(text));
    }

    void loadVisit(String exhibitId) {
        ServiceLocator.memoryRepository().getVisit(exhibitId, new ResultCallback<>() {
            @Override
            public void onSuccess(Visit result) {
                visit.setValue(result);
            }

            @Override
            public void onError(Exception e) {
                showMessage(UiUtil.message(getApplication(), e));
            }
        });
    }

    /** 내가 남긴 추억을 듣거나 멈춘다. */
    void play(Memory memory) {
        recorder.pause();
        if (memory.getId().equals(playingId.getValue()) && player.isOpen()) {
            player.toggle();
            return;
        }
        player.release();
        playingId.setValue(memory.getId());
        ServiceLocator.memoryRepository().downloadAudio(
                memory, getApplication().getCacheDir(), new ResultCallback<>() {
            @Override
            public void onSuccess(File file) {
                if (isWaitingFor(memory)) player.open(file, true);
            }

            @Override
            public void onError(Exception e) {
                if (isWaitingFor(memory)) showMessage(UiUtil.message(getApplication(), e));
            }
        });
    }

    /** 소리를 받는 사이에 다른 추억을 눌렀거나 녹음을 시작했거나 화면을 닫았으면 무시한다. */
    private boolean isWaitingFor(Memory memory) {
        return !cleared && !player.isOpen() && memory.getId().equals(playingId.getValue());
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
        player.release();
        playingId.setValue(null);
        error.setValue(null);
        try {
            recorder.start();
        } catch (IOException e) {
            showError(R.string.record_failed);
        }
    }

    /** 녹음을 마치고 보내기 전에 확인하는 단계로 넘어간다. */
    void finishRecording() {
        recording = recorder.finish();
        if (recording == null) {
            showError(R.string.record_too_short);
            return;
        }
        error.setValue(null);
        step.setValue(Step.REVIEW);
    }

    /** 보내기 전에 방금 녹음한 것을 듣거나 멈춘다. */
    void playDraft() {
        if (recording == null) return;
        if (DRAFT_ID.equals(playingId.getValue()) && player.isOpen()) {
            player.toggle();
            return;
        }
        playingId.setValue(DRAFT_ID);
        player.open(recording.file, true);
    }

    /** 확인한 녹음을 전달한다. 전달하지 못한 녹음이 있으면 그것을 다시 보낸다. */
    void send(String exhibitId, String visitorName, String title) {
        if (recording == null || (step.getValue() != Step.REVIEW && step.getValue() != Step.UNSENT)) return;
        player.release();
        playingId.setValue(null);
        error.setValue(null);
        step.setValue(Step.SENDING);
        ServiceLocator.memoryRepository().addVisitorMemory(exhibitId, recording.file,
                recording.durationMs, visitorName, title, new ResultCallback<>() {
                    @Override
                    public void onSuccess(Void result) {
                        deleteRecording();
                        step.setValue(Step.DONE);
                        // 서버에 정말 들어갔는지 다시 받아서 보여준다
                        loadVisit(exhibitId);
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
        if (DRAFT_ID.equals(playingId.getValue())) {
            player.release();
            playingId.setValue(null);
        }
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
        cleared = true;
        player.release();
        recorder.discard();
        deleteRecording();
    }
}

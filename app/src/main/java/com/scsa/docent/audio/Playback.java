package com.scsa.docent.audio;

import android.content.ComponentName;
import android.content.Context;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.common.ForwardingPlayer;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.session.MediaController;
import androidx.media3.session.SessionToken;

import com.google.common.util.concurrent.ListenableFuture;
import com.scsa.docent.App;
import com.scsa.docent.R;
import com.scsa.docent.data.model.Memory;
import com.scsa.docent.data.repository.ResultCallback;
import com.scsa.docent.di.ServiceLocator;
import com.scsa.docent.util.Event;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 앱 전체에서 하나뿐인 추억 재생기. 목록에서 고른 추억부터 차례로 이어 듣는다.
 * 화면을 옮기거나 앱을 내려도 PlaybackService 가 알림창·잠금 화면에 조절 버튼을 띄운다.
 * 메인 스레드에서만 부른다.
 */
public final class Playback {

    /** 지금 재생 중인(또는 멈춘) 추억과 재생 여부. memory 가 null 이면 아무것도 고르지 않았다. */
    public static final class State {
        @Nullable public final Memory memory;
        public final boolean playing;

        State(@Nullable Memory memory, boolean playing) {
            this.memory = memory;
            this.playing = playing;
        }

        public boolean isPlaying(Memory m) {
            return playing && isCurrent(m);
        }

        public boolean isCurrent(Memory m) {
            return memory != null && m != null && memory.getId().equals(m.getId());
        }
    }

    private static Playback instance;

    private final Context context;
    private final ExoPlayer exo;
    private final Player sessionPlayer;
    private final MutableLiveData<State> state = new MutableLiveData<>(new State(null, false));
    private final MutableLiveData<Event<String>> error = new MutableLiveData<>();

    private List<Memory> queue = Collections.emptyList();
    private int index = -1;
    /** 소리 파일을 받는 중 (받는 사이에도 재생 중으로 보여준다) */
    private boolean loading;
    private ListenableFuture<MediaController> controller;

    public static synchronized Playback get() {
        if (instance == null) instance = new Playback(App.getInstance());
        return instance;
    }

    private Playback(Context app) {
        context = app;
        exo = new ExoPlayer.Builder(app)
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                        .build(), true)          // 다른 앱이 소리를 내면 잠시 멈춘다
                .setHandleAudioBecomingNoisy(true) // 이어폰을 빼면 멈춘다
                .build();
        exo.addListener(new Player.Listener() {
            @Override
            public void onPlaybackStateChanged(int playbackState) {
                if (playbackState == Player.STATE_ENDED && hasNext()) {
                    playAt(index + 1);
                    return;
                }
                publish();
            }

            @Override
            public void onPlayWhenReadyChanged(boolean playWhenReady, int reason) {
                publish();
            }

            @Override
            public void onPlayerError(@NonNull androidx.media3.common.PlaybackException e) {
                fail(context.getString(R.string.player_failed));
            }
        });
        sessionPlayer = new QueuePlayer(exo);
    }

    public LiveData<State> getState() {
        return state;
    }

    public LiveData<Event<String>> getError() {
        return error;
    }

    /** 알림창·잠금 화면에 넘기는 플레이어. 이전/다음을 이 목록 안에서 옮긴다. */
    Player getSessionPlayer() {
        return sessionPlayer;
    }

    /**
     * 목록의 추억을 누르면 부른다. 지금 추억이면 멈춤/재생을 바꾸고, 다른 추억이면 거기서부터 목록을 이어 듣는다.
     * 아직 열리지 않은 타임캡슐의 추억(소리 주소가 없음)은 건너뛴다.
     */
    public void play(List<Memory> list, Memory start) {
        State now = state.getValue();
        if (now != null && now.isCurrent(start)) {
            toggle();
            return;
        }
        List<Memory> playable = new ArrayList<>();
        for (Memory m : list) {
            if (m.getAudioUrl() != null || m.getId().equals(start.getId())) playable.add(m);
        }
        queue = playable;
        int at = 0;
        for (int i = 0; i < playable.size(); i++) {
            if (playable.get(i).getId().equals(start.getId())) at = i;
        }
        connectService();
        playAt(at);
    }

    public void toggle() {
        if (index < 0) return;
        if (loading) {
            loading = false;
            exo.pause();
            publish();
            return;
        }
        if (exo.getMediaItemCount() == 0) {
            playAt(index);
        } else if (exo.getPlayWhenReady() && exo.getPlaybackState() != Player.STATE_ENDED) {
            exo.pause();
        } else {
            if (exo.getPlaybackState() == Player.STATE_ENDED) exo.seekTo(0);
            if (exo.getPlaybackState() == Player.STATE_IDLE) exo.prepare();
            exo.play();
        }
    }

    /** 녹음을 시작하거나 다른 소리를 미리 들을 때 */
    public void pause() {
        loading = false;
        exo.pause();
        publish();
    }

    public void next() {
        if (hasNext()) playAt(index + 1);
    }

    /** 3초 넘게 들었으면 처음으로, 아니면 앞 추억으로 */
    public void previous() {
        if (index > 0 && exo.getCurrentPosition() < 3000) playAt(index - 1);
        else if (index >= 0) exo.seekTo(0);
    }

    public boolean hasNext() {
        return index >= 0 && index + 1 < queue.size();
    }

    public boolean hasPrevious() {
        return index > 0;
    }

    public void removeMemory(String id) {
        for (int i = 0; i < queue.size(); i++) {
            if (!id.equals(queue.get(i).getId())) continue;
            if (i == index) {
                stop();
            } else {
                queue.remove(i);
                if (i < index) index--;
                publish();
            }
            return;
        }
    }

    /** 로그아웃할 때 앞사람의 추억이 남지 않게 다 비운다. */
    public void stop() {
        queue = Collections.emptyList();
        index = -1;
        loading = false;
        exo.stop();
        exo.clearMediaItems();
        publish();
    }

    public long getPosition() {
        return exo.getCurrentPosition();
    }

    /** 파일을 열기 전에는 목록에 있던 길이를 쓴다. */
    public long getDuration() {
        long d = exo.getDuration();
        if (d != C.TIME_UNSET && d > 0) return d;
        return index < 0 ? 0 : queue.get(index).getDurationMs();
    }

    private void playAt(int newIndex) {
        if (newIndex < 0 || newIndex >= queue.size()) return;
        index = newIndex;
        Memory memory = queue.get(newIndex);
        exo.stop();
        exo.clearMediaItems();
        loading = true;
        publish();
        ServiceLocator.memoryRepository().downloadAudio(memory, context.getCacheDir(),
                new ResultCallback<>() {
                    @Override
                    public void onSuccess(File file) {
                        if (!isWaitingFor(memory)) return;
                        loading = false;
                        exo.setMediaItem(mediaItem(memory, file));
                        exo.prepare();
                        exo.play();
                    }

                    @Override
                    public void onError(Exception e) {
                        if (isWaitingFor(memory)) fail(e.getMessage());
                    }
                });
    }

    /** 받는 사이에 다른 추억으로 넘어갔거나 멈췄으면 무시한다. */
    private boolean isWaitingFor(Memory memory) {
        return loading && index >= 0 && queue.get(index) == memory;
    }

    private MediaItem mediaItem(Memory m, File file) {
        String title = m.getTitle() == null || m.getTitle().isEmpty()
                ? context.getString(R.string.memory_untitled) : m.getTitle();
        String artist = m.getExhibitTitle() == null
                ? m.getAuthorNickname() : m.getAuthorNickname() + " · " + m.getExhibitTitle();
        return new MediaItem.Builder()
                .setMediaId(m.getId())
                .setUri(Uri.fromFile(file))
                .setMediaMetadata(new MediaMetadata.Builder()
                        .setTitle(title)
                        .setArtist(artist)
                        .build())
                .build();
    }

    private void fail(String message) {
        loading = false;
        exo.stop();
        exo.clearMediaItems();
        publish();
        error.setValue(new Event<>(message));
    }

    private void publish() {
        Memory memory = index < 0 ? null : queue.get(index);
        boolean playing = loading
                || (exo.getPlayWhenReady() && exo.getPlaybackState() != Player.STATE_ENDED
                && exo.getMediaItemCount() > 0);
        state.setValue(new State(memory, playing));
    }

    /** 서비스에 붙어 있어야 앱을 내려도 재생이 이어지고 알림창에 조절 버튼이 뜬다. */
    private void connectService() {
        if (controller != null) return;
        SessionToken token = new SessionToken(context,
                new ComponentName(context, PlaybackService.class));
        controller = new MediaController.Builder(context, token).buildAsync();
    }

    /** 플레이어에는 늘 추억 하나만 넣으므로 이전/다음 버튼을 직접 열어 준다. */
    @androidx.annotation.OptIn(markerClass = androidx.media3.common.util.UnstableApi.class)
    private final class QueuePlayer extends ForwardingPlayer {
        QueuePlayer(Player player) {
            super(player);
        }

        @NonNull
        @Override
        public Commands getAvailableCommands() {
            return super.getAvailableCommands().buildUpon()
                    .add(COMMAND_SEEK_TO_NEXT)
                    .add(COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                    .add(COMMAND_SEEK_TO_PREVIOUS)
                    .add(COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                    .build();
        }

        @Override
        public boolean isCommandAvailable(int command) {
            return getAvailableCommands().contains(command);
        }

        @Override
        public void play() {
            if (exo.getMediaItemCount() == 0 && !loading) {
                if (index >= 0) playAt(index);
                return;
            }
            super.play();
        }

        @Override
        public void seekToNext() {
            next();
        }

        @Override
        public void seekToNextMediaItem() {
            next();
        }

        @Override
        public void seekToPrevious() {
            previous();
        }

        @Override
        public void seekToPreviousMediaItem() {
            previous();
        }
    }
}

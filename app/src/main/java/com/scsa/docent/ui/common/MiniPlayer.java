package com.scsa.docent.ui.common;

import android.content.Context;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import com.scsa.docent.R;
import com.scsa.docent.util.ImageUtil;
import com.scsa.docent.audio.Playback;
import com.scsa.docent.data.model.Memory;
import com.scsa.docent.databinding.ViewMiniPlayerBinding;

import java.util.function.Consumer;

/**
 * 작은 재생 바의 내용과 버튼. 아래 탭 위와 전시품 화면에서 함께 쓴다.
 * 언제 보일지는 화면마다 달라서 부르는 쪽이 정한다.
 */
public final class MiniPlayer {
    private final ViewMiniPlayerBinding b;
    private final MeViewModel me;
    private final Consumer<Boolean> onChange;
    @Nullable private Playback.State state;

    /** 재생 중에는 진행 막대를 0.5초마다 옮긴다 */
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            showProgress();
            if (state != null && state.playing) b.getRoot().postDelayed(this, 500);
        }
    };

    /** @param onChange 재생 상태가 바뀔 때마다 들을 추억이 있는지를 받는다. 여기서 재생 바를 보일지 정한다 */
    public static MiniPlayer attach(ViewMiniPlayerBinding binding, LifecycleOwner owner, MeViewModel me,
                                    Consumer<Boolean> onChange) {
        return new MiniPlayer(binding, owner, me, onChange);
    }

    private MiniPlayer(ViewMiniPlayerBinding binding, LifecycleOwner owner, MeViewModel me, Consumer<Boolean> onChange) {
        this.b = binding;
        this.me = me;
        this.onChange = onChange;
        Playback playback = Playback.get();
        b.miniPlay.setOnClickListener(v -> playback.toggle());
        b.miniNext.setOnClickListener(v -> playback.next());
        // 앞 추억이 없어도 누르면 지금 추억을 처음부터 듣는다 (3초 넘게 들었을 때도 처음으로)
        b.miniPrevious.setOnClickListener(v -> playback.previous());
        b.miniClose.setOnClickListener(v -> playback.stop());
        playback.getState().observe(owner, this::show);
        me.getMe().observe(owner, user -> showAvatar());
        me.photosReady().observe(owner, hall -> showAvatar());
        owner.getLifecycle().addObserver(new DefaultLifecycleObserver() {
            @Override
            public void onDestroy(@NonNull LifecycleOwner o) {
                b.getRoot().removeCallbacks(tick);
            }
        });
    }

    /** 들을 추억이 있는지. 없으면 재생 바를 숨긴다 */
    public boolean hasMemory() {
        return state != null && state.memory != null;
    }

    private void showAvatar() {
        if (!hasMemory()) return;
        Memory m = state.memory;
        ImageUtil.loadAvatar(b.profileAvatar, m.isVisitor() ? null
                : me.photoFor(m.getHallId(), m.getAuthorId(), m.isMine()));
    }

    private void show(Playback.State s) {
        state = s;
        Memory m = s.memory;
        if (m != null) {
            Context context = b.getRoot().getContext();
            CharSequence name = Formats.nickname(context, m.getAuthorNickname(), m.isMine());
            if (m.isMine()) me.loadIfNeeded();
            showAvatar();
            b.miniTitle.setText(m.getTitle() == null || m.getTitle().isEmpty()
                    ? context.getString(R.string.memory_untitled) : m.getTitle());
            b.miniSub.setText(m.getExhibitTitle() == null
                    ? name : TextUtils.concat(name, " · ", m.getExhibitTitle()));
            b.miniPlay.setImageResource(s.playing ? R.drawable.ic_pause : R.drawable.ic_play);
            b.miniPlay.setContentDescription(
                    context.getString(s.playing ? R.string.mini_pause : R.string.mini_play));
            boolean hasNext = Playback.get().hasNext();
            b.miniNext.setEnabled(hasNext);
            b.miniNext.setAlpha(hasNext ? 1f : 0.35f);
            b.miniPrevious.setAlpha(Playback.get().hasPrevious() ? 1f : 0.35f);
        }
        onChange.accept(hasMemory());
        b.getRoot().removeCallbacks(tick);
        tick.run();
    }

    private void showProgress() {
        long duration = Playback.get().getDuration();
        long position = Playback.get().getPosition();
        b.miniProgress.setProgress(duration <= 0 ? 0
                : (int) Math.min(1000, position * 1000 / duration));
    }
}

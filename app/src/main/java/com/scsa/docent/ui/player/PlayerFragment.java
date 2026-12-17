package com.scsa.docent.ui.player;

import android.content.res.Configuration;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.scsa.docent.R;
import com.scsa.docent.data.model.Memory;
import com.scsa.docent.databinding.FragmentPlayerBinding;
import com.scsa.docent.ui.common.Formats;
import com.scsa.docent.ui.common.Photos;
import com.scsa.docent.ui.common.Screens;

import java.util.List;

/** 14. 재생 모드. */
public class PlayerFragment extends Fragment {
    private static final long TICK_MS = 200;

    /** 뷰의 postDelayed 는 뷰가 떼어진 뒤에 취소할 수 없어 따로 둔다. */
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::tick;
    private FragmentPlayerBinding binding;
    private PlayerViewModel viewModel;

    public PlayerFragment() {
        super(R.layout.fragment_player);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        binding = FragmentPlayerBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(PlayerViewModel.class);
        NavController nav = NavHostFragment.findNavController(this);

        boolean landscape = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        if (landscape) splitSideways();
        Screens.onBars(view, bars -> {
            int side = dp(12);
            binding.topBar.setPadding(bars.left + side, bars.top + dp(10),
                    landscape ? side : bars.right + side, dp(32));
            side = getResources().getDimensionPixelSize(R.dimen.screen_padding);
            binding.panel.setPadding(landscape ? side : bars.left + side,
                    landscape ? bars.top : dp(20), bars.right + side, bars.bottom);
        });
        binding.closeButton.setOnClickListener(v -> nav.popBackStack());
        binding.previousButton.setOnClickListener(v -> viewModel.move(-1));
        binding.nextButton.setOnClickListener(v -> viewModel.move(1));
        binding.nextText.setOnClickListener(v -> viewModel.move(1));
        binding.playButton.setOnClickListener(v -> viewModel.toggle());
        binding.waveform.setOnSeek(fraction -> {
            viewModel.seekTo(fraction);
            showTime();
        });

        viewModel.getExhibit().observe(getViewLifecycleOwner(), exhibit -> {
            Photos.show(binding.photoImage, exhibit.getPhotoUrl(), R.drawable.ic_picture);
            binding.titleText.setText(exhibit.getTitle());
        });
        viewModel.getIndex().observe(getViewLifecycleOwner(), this::showMemory);
        viewModel.getPlaying().observe(getViewLifecycleOwner(), this::showPlaying);
        viewModel.getError().observe(getViewLifecycleOwner(), message -> {
            binding.errorText.setText(message);
            binding.errorText.setVisibility(message == null ? View.GONE : View.VISIBLE);
        });
        viewModel.open(requireArguments().getString("exhibitId"),
                requireArguments().getString("memoryId"));
    }

    /** 화면을 돌리는 중이면 이어서 재생하고, 앱을 벗어나면 멈춘다. */
    @Override
    public void onStop() {
        if (!requireActivity().isChangingConfigurations()) viewModel.pause();
        super.onStop();
    }

    @Override
    public void onDestroyView() {
        handler.removeCallbacks(tick);
        binding = null;
        super.onDestroyView();
    }

    /** 가로 화면은 낮아서 사진을 왼쪽 절반에 둔다. */
    private void splitSideways() {
        binding.getRoot().setOrientation(LinearLayout.HORIZONTAL);
        for (View half : new View[]{binding.photoArea, binding.panelScroll}) {
            half.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1));
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void showMemory(int index) {
        List<Memory> memories = viewModel.getMemories();
        Memory memory = memories.get(index);
        boolean hasNext = index < memories.size() - 1;

        binding.positionText.setText(
                getString(R.string.player_position, index + 1, memories.size()));
        binding.nameText.setText(nameOf(memory));
        binding.waveform.setSeed(memory.getId().hashCode());
        setEnabled(binding.previousButton, index > 0);
        setEnabled(binding.nextButton, hasNext);
        binding.nextText.setVisibility(hasNext ? View.VISIBLE : View.INVISIBLE);
        if (hasNext) {
            binding.nextText.setText(getString(
                    R.string.player_next_name, nameOf(memories.get(index + 1))));
        }
        showTime();
    }

    private String nameOf(Memory m) {
        return Formats.nickname(requireContext(), m.getAuthorNickname(), m.isMine());
    }

    private void showPlaying(boolean playing) {
        binding.playButton.setImageResource(playing ? R.drawable.ic_pause : R.drawable.ic_play);
        binding.playButton.setContentDescription(
                getString(playing ? R.string.player_pause : R.string.player_play));
        binding.getRoot().setKeepScreenOn(playing);
        handler.removeCallbacks(tick);
        if (playing) tick();
        else showTime();
    }

    private void tick() {
        // 파형을 끄는 동안에는 손가락 위치를 그대로 둔다
        if (!binding.waveform.isSeeking()) showTime();
        handler.postDelayed(tick, TICK_MS);
    }

    private void showTime() {
        long duration = viewModel.getDuration();
        int position = viewModel.getPosition();
        binding.elapsedText.setText(Formats.duration(position));
        binding.durationText.setText(Formats.duration(duration));
        binding.waveform.setProgress(duration == 0 ? 0 : position / (float) duration);
    }

    private static void setEnabled(ImageButton button, boolean enabled) {
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : 0.35f);
    }
}

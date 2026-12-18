package com.scsa.docent.ui.record;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.scsa.docent.R;
import com.scsa.docent.audio.Recording;
import com.scsa.docent.audio.VoiceRecorder;
import com.scsa.docent.data.model.User;
import com.scsa.docent.databinding.FragmentRecordBinding;
import com.scsa.docent.ui.common.Formats;
import com.scsa.docent.util.ImageUtil;
import com.scsa.docent.ui.common.MeViewModel;
import com.scsa.docent.util.UiUtil;

/** 16. 추억 남기기 (구성원). 녹음 → 미리 듣기 → 제목 붙여 등록을 한 화면에서 한다. */
public class RecordFragment extends Fragment {
    private static final long TICK_MS = 100;

    private final MicPermission mic = new MicPermission(this, () -> viewModel().start(),
            () -> viewModel().showError(R.string.record_need_permission));

    /** 녹음한 것이 있으면 뒤로 가기 전에 물어보고, 올리는 도중에는 막는다. */
    private final OnBackPressedCallback confirmBack = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            if (Boolean.TRUE.equals(viewModel.getSaving().getValue())) return;
            confirmDiscard(() -> nav.popBackStack());
        }
    };

    /** 뷰의 postDelayed 는 뷰가 떼어진 뒤에 취소할 수 없어 따로 둔다. */
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::tick;

    private FragmentRecordBinding binding;
    private RecordViewModel viewModel;
    private NavController nav;

    public RecordFragment() {
        super(R.layout.fragment_record);
    }

    /** 권한 요청 결과는 화면이 만들어지기 전에 올 수도 있다. */
    private RecordViewModel viewModel() {
        if (viewModel == null) viewModel = new ViewModelProvider(this).get(RecordViewModel.class);
        return viewModel;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        binding = FragmentRecordBinding.bind(view);
        nav = NavHostFragment.findNavController(this);
        String exhibitId = requireArguments().getString("exhibitId");
        viewModel().setExhibit(exhibitId);
        VoiceRecorder recorder = viewModel.recorder;

        requireActivity().getOnBackPressedDispatcher()
                .addCallback(getViewLifecycleOwner(), confirmBack);
        binding.backButton.setOnClickListener(v ->
                requireActivity().getOnBackPressedDispatcher().onBackPressed());
        binding.mainButton.setOnClickListener(v -> toggleRecording());
        binding.pauseButton.setOnClickListener(v -> toggleRecording());
        binding.redoButton.setOnClickListener(v -> confirmDiscard(recorder::discard));
        binding.doneButton.setOnClickListener(v -> viewModel.finish());

        binding.playButton.setOnClickListener(v -> viewModel.player.toggle());
        binding.waveform.setRestColor(ContextCompat.getColor(requireContext(), R.color.line));
        binding.waveform.setOnSeek(fraction -> {
            viewModel.player.seekTo(fraction);
            showTime();
        });
        binding.rerecordButton.setOnClickListener(v -> confirmDiscard(viewModel::redo));
        binding.saveButton.setOnClickListener(v -> {
            UiUtil.hideKeyboard(v);
            viewModel.save(UiUtil.text(binding.titleInput));
        });

        MeViewModel me = new ViewModelProvider(requireActivity()).get(MeViewModel.class);
        me.getMe().observe(getViewLifecycleOwner(), user -> {
            if (user == null) return;
            ImageUtil.loadAvatar(binding.profileAvatar, user.getPhotoUrl());
            showNickname(user);
        });
        me.loadIfNeeded();
        viewModel.nickname.get().observe(getViewLifecycleOwner(), own -> showNickname(me.getMe().getValue()));
        viewModel.nickname.load(exhibitId);

        recorder.getState().observe(getViewLifecycleOwner(), state -> showState());
        binding.liveWave.resetLevels();
        recorder.getElapsed().observe(getViewLifecycleOwner(), elapsed -> {
            binding.timeText.setText(Formats.duration(elapsed));
            if (recorder.getState().getValue() == VoiceRecorder.State.RECORDING) {
                binding.liveWave.pushLevel(recorder.peak());
            }
        });
        viewModel.getRecording().observe(getViewLifecycleOwner(), this::showRecording);
        viewModel.player.getPlaying().observe(getViewLifecycleOwner(), this::showPlaying);
        viewModel.getSaving().observe(getViewLifecycleOwner(), this::showSaving);
        viewModel.getError().observe(getViewLifecycleOwner(), message -> {
            binding.errorText.setText(message);
            binding.errorText.setVisibility(message == null ? View.GONE : View.VISIBLE);
        });
        viewModel.getSaved().observe(getViewLifecycleOwner(), saved -> {
            Toast.makeText(requireContext(), R.string.confirm_saved, Toast.LENGTH_SHORT).show();
            nav.popBackStack();
        });
    }

    private void showNickname(User user) {
        String own = viewModel.nickname.get().getValue();
        // 옆에 "본인 녹음" 표시가 있어서 이름만 보여준다
        if (own != null) binding.nameText.setText(own);
        else if (user != null) binding.nameText.setText(user.getNickname());
    }

    /** 화면을 벗어나면 마이크를 쓸 수 없으므로 잠시 멈춘다. */
    @Override
    public void onStop() {
        if (!requireActivity().isChangingConfigurations()) {
            viewModel.recorder.pause();
            viewModel.player.pause();
        }
        super.onStop();
    }

    @Override
    public void onDestroyView() {
        handler.removeCallbacks(tick);
        binding = null;
        super.onDestroyView();
    }

    // ---- 녹음 ----

    private void toggleRecording() {
        switch (viewModel.recorder.getState().getValue()) {
            case RECORDING -> viewModel.recorder.pause();
            case PAUSED -> viewModel.recorder.resume();
            case IDLE -> mic.request();
        }
    }

    private void confirmDiscard(Runnable onDiscard) {
        viewModel.recorder.pause();
        viewModel.player.pause();
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.record_discard_title)
                .setMessage(R.string.record_discard_body)
                .setNegativeButton(R.string.record_keep, null)
                .setPositiveButton(R.string.record_discard, (dialog, which) -> onDiscard.run())
                .show();
    }

    // ---- 표시 ----

    /** 녹음을 마쳤으면 같은 자리에 미리 듣기와 제목 입력을 보여준다. */
    private void showRecording(@Nullable Recording recording) {
        boolean done = recording != null;
        binding.recordPanel.setVisibility(done ? View.GONE : View.VISIBLE);
        binding.saveActions.setVisibility(done ? View.VISIBLE : View.GONE);
        binding.confirmPanel.setVisibility(done ? View.VISIBLE : View.GONE);
        if (done) binding.waveform.setSeed(recording.file.getName().hashCode());
        else binding.titleInput.setText(null);
        showBackGuard();
        showTime();
    }

    private void showState() {
        VoiceRecorder.State state = viewModel.recorder.getState().getValue();
        boolean full = viewModel.recorder.isFull();
        boolean idle = state == VoiceRecorder.State.IDLE;
        boolean recording = state == VoiceRecorder.State.RECORDING;
        boolean paused = state == VoiceRecorder.State.PAUSED;

        showBackGuard();
        if (state == VoiceRecorder.State.IDLE) binding.liveWave.resetLevels();
        binding.liveWave.setRestColor(ContextCompat.getColor(requireContext(),
                recording ? R.color.daechu : R.color.avatar_icon));
        binding.getRoot().setKeepScreenOn(recording);
        setEnabled(binding.redoButton, !idle);
        setEnabled(binding.pauseButton, !idle && !full);
        setEnabled(binding.doneButton, !idle);

        int hint;
        int action;
        if (recording) {
            hint = R.string.record_hint_recording;
            action = R.string.record_pause;
        } else if (idle) {
            hint = R.string.record_hint_idle;
            action = R.string.record_start;
        } else {
            hint = full ? R.string.record_hint_full : R.string.record_hint_paused;
            action = R.string.record_resume;
        }
        binding.hintText.setText(hint);
        binding.mainButton.setContentDescription(getString(action));
        binding.mainButton.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(
                requireContext(), recording ? R.color.daechu_light : R.color.daechu)));
        binding.mainButton.setEnabled(!full);

        int pauseLabel = paused ? R.string.record_resume : R.string.record_pause;
        binding.pauseButton.setImageResource(paused ? R.drawable.ic_mic : R.drawable.ic_pause);
        binding.pauseButton.setContentDescription(getString(pauseLabel));
        binding.pauseLabel.setText(pauseLabel);
    }

    private void showBackGuard() {
        boolean recorded = viewModel.recorder.getState().getValue() != VoiceRecorder.State.IDLE
                || viewModel.getRecording().getValue() != null;
        confirmBack.setEnabled(recorded);
    }

    private void showSaving(boolean saving) {
        binding.backButton.setEnabled(!saving);
        binding.rerecordButton.setEnabled(!saving);
        binding.saveButton.setEnabled(!saving);
        binding.saveButton.setAlpha(saving ? 0.6f : 1f);
        binding.saveButton.setText(saving ? R.string.register_saving : R.string.confirm_save);
    }

    private void showPlaying(boolean playing) {
        binding.playButton.setImageResource(playing ? R.drawable.ic_pause : R.drawable.ic_play);
        binding.playButton.setContentDescription(
                getString(playing ? R.string.mini_pause : R.string.confirm_preview));
        handler.removeCallbacks(tick);
        if (playing) tick();
        else showTime();
    }

    private void tick() {
        if (!binding.waveform.isSeeking()) showTime();
        handler.postDelayed(tick, TICK_MS);
    }

    /** 듣기 전에는 전체 길이를, 듣는 동안에는 지금 위치를 보여준다. */
    private void showTime() {
        Recording recording = viewModel.getRecording().getValue();
        if (recording == null) return;
        int position = viewModel.player.getPosition();
        int duration = viewModel.player.getDuration();
        boolean middle = position > 0 && position < duration;
        binding.previewTime.setText(Formats.duration(middle ? position : recording.durationMs));
        binding.waveform.setProgress(middle ? position / (float) duration : 0);
    }

    private static void setEnabled(View view, boolean enabled) {
        view.setEnabled(enabled);
        view.setAlpha(enabled ? 1f : 0.4f);
    }
}

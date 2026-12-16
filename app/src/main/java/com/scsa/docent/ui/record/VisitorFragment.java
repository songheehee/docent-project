package com.scsa.docent.ui.record;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;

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
import com.scsa.docent.audio.VoiceRecorder;
import com.scsa.docent.databinding.FragmentVisitorBinding;
import com.scsa.docent.ui.common.Formats;
import com.scsa.docent.util.UiUtil;

/**
 * 18. 추억 남기기 (방문자). 이름을 적고 녹음해서 전달하기만 한다.
 * 사진과 다른 추억은 보여주지 않고, 남긴 추억도 다시 들을 수 없다.
 */
public class VisitorFragment extends Fragment {
    private final MicPermission mic = new MicPermission(this, () -> viewModel().start(),
            () -> viewModel().showError(R.string.record_need_permission));

    /** 녹음한 것이 있으면 나가기 전에 물어보고, 전달하는 중에는 나가지 않는다. */
    private final OnBackPressedCallback confirmBack = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            if (viewModel.getStep().getValue() != VisitorViewModel.Step.SENDING) {
                confirmDiscard(() -> nav.popBackStack());
            }
        }
    };

    private FragmentVisitorBinding binding;
    private VisitorViewModel viewModel;
    private NavController nav;

    public VisitorFragment() {
        super(R.layout.fragment_visitor);
    }

    /** 권한 결과는 화면이 만들어지기 전에 올 수도 있다. */
    private VisitorViewModel viewModel() {
        if (viewModel == null) viewModel = new ViewModelProvider(this).get(VisitorViewModel.class);
        return viewModel;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        binding = FragmentVisitorBinding.bind(view);
        nav = NavHostFragment.findNavController(this);
        VoiceRecorder recorder = viewModel().recorder;

        requireActivity().getOnBackPressedDispatcher()
                .addCallback(getViewLifecycleOwner(), confirmBack);
        binding.titleText.setText(requireArguments().getString("title"));
        binding.mainButton.setOnClickListener(v -> onMainButton());
        binding.redoButton.setOnClickListener(v -> confirmDiscard(viewModel::redo));
        binding.homeButton.setOnClickListener(v -> nav.popBackStack());

        viewModel.getStep().observe(getViewLifecycleOwner(), step -> showState());
        recorder.getState().observe(getViewLifecycleOwner(), state -> showState());
        recorder.getElapsed().observe(getViewLifecycleOwner(), elapsed -> showTime());
        viewModel.getError().observe(getViewLifecycleOwner(), message -> {
            binding.errorText.setText(message);
            binding.errorText.setVisibility(message == null ? View.GONE : View.VISIBLE);
        });
    }

    /** 화면을 벗어나면 마이크를 쓸 수 없으므로 잠시 멈춘다. */
    @Override
    public void onStop() {
        if (!requireActivity().isChangingConfigurations()) viewModel.recorder.pause();
        super.onStop();
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    /** 처음 누르면 녹음을 시작하고, 다시 누르면 마치고 바로 전달한다. */
    private void onMainButton() {
        UiUtil.hideKeyboard(binding.nameInput);
        String name = UiUtil.text(binding.nameInput);
        if (name.isEmpty()) {
            viewModel.recorder.pause();
            viewModel.showError(R.string.visitor_need_name);
            binding.nameInput.requestFocus();
            return;
        }
        boolean nothingRecorded = viewModel.getStep().getValue() == VisitorViewModel.Step.RECORD
                && viewModel.recorder.getState().getValue() == VoiceRecorder.State.IDLE;
        if (nothingRecorded) mic.request();
        else viewModel.send(requireArguments().getString("exhibitId"), name);
    }

    private void confirmDiscard(Runnable onDiscard) {
        viewModel.recorder.pause();
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.record_discard_title)
                .setMessage(R.string.record_discard_body)
                .setNegativeButton(R.string.record_keep, null)
                .setPositiveButton(R.string.record_discard, (dialog, which) -> onDiscard.run())
                .show();
    }

    /** 녹음을 마치면 녹음기는 0으로 돌아가므로, 전달하는 동안에는 마친 길이를 보여준다. */
    private void showTime() {
        boolean recordStep = viewModel.getStep().getValue() == VisitorViewModel.Step.RECORD;
        binding.timeText.setText(Formats.duration(recordStep
                ? viewModel.recorder.getElapsed().getValue() : viewModel.getRecordedMs()));
    }

    private void showState() {
        VisitorViewModel.Step step = viewModel.getStep().getValue();
        VoiceRecorder.State state = viewModel.recorder.getState().getValue();
        boolean done = step == VisitorViewModel.Step.DONE;
        boolean sending = step == VisitorViewModel.Step.SENDING;
        boolean unsent = step == VisitorViewModel.Step.UNSENT;
        boolean recording = state == VoiceRecorder.State.RECORDING;
        boolean paused = state == VoiceRecorder.State.PAUSED;

        confirmBack.setEnabled(recording || paused || sending || unsent);
        binding.getRoot().setKeepScreenOn(recording);
        binding.form.setVisibility(done ? View.GONE : View.VISIBLE);
        binding.done.setVisibility(done ? View.VISIBLE : View.GONE);

        int hint = sending ? R.string.visitor_hint_sending
                : unsent ? R.string.visitor_hint_unsent
                : recording ? R.string.visitor_hint_recording
                : paused ? R.string.visitor_hint_paused : R.string.record_hint_idle;
        int action = recording || paused || unsent ? R.string.visitor_send : R.string.record_start;
        showTime();
        binding.hintText.setText(hint);
        binding.mainButton.setContentDescription(getString(action));
        binding.mainButton.setImageResource(recording ? R.drawable.ic_pause_large
                : paused || unsent || sending
                ? R.drawable.ic_check_large : R.drawable.ic_mic_large);
        binding.mainButton.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(
                requireContext(), recording ? R.color.daechu_light : R.color.daechu)));
        binding.mainButton.setEnabled(!sending);
        binding.nameInput.setEnabled(!sending);
        binding.sendProgress.setVisibility(sending ? View.VISIBLE : View.GONE);
        binding.redoButton.setVisibility(paused || unsent ? View.VISIBLE : View.INVISIBLE);
    }
}

package com.scsa.docent.ui.record;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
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
import com.scsa.docent.databinding.FragmentRecordBinding;
import com.scsa.docent.ui.common.Formats;
import com.scsa.docent.ui.common.MeViewModel;

/** 16. 추억 남기기 (구성원). 직접 녹음하거나 오디오 파일을 가져온다. */
public class RecordFragment extends Fragment {
    private final ActivityResultLauncher<String> permission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), this::onPermission);
    private final ActivityResultLauncher<String> filePicker = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) viewModel().importFile(uri);
            });

    /** 녹음한 것이 있으면 뒤로 가기 전에 물어본다. */
    private final OnBackPressedCallback confirmBack = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            confirmDiscard(() -> nav.popBackStack());
        }
    };

    private FragmentRecordBinding binding;
    private RecordViewModel viewModel;
    private NavController nav;

    public RecordFragment() {
        super(R.layout.fragment_record);
    }

    /** 파일 선택 결과는 화면이 만들어지기 전에 올 수도 있다. */
    private RecordViewModel viewModel() {
        if (viewModel == null) viewModel = new ViewModelProvider(this).get(RecordViewModel.class);
        return viewModel;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        binding = FragmentRecordBinding.bind(view);
        nav = NavHostFragment.findNavController(this);
        VoiceRecorder recorder = viewModel().recorder;

        requireActivity().getOnBackPressedDispatcher()
                .addCallback(getViewLifecycleOwner(), confirmBack);
        binding.backButton.setOnClickListener(v ->
                requireActivity().getOnBackPressedDispatcher().onBackPressed());
        binding.recordTab.setOnClickListener(v -> viewModel.importTab.setValue(false));
        binding.importTab.setOnClickListener(v -> viewModel.importTab.setValue(true));
        binding.mainButton.setOnClickListener(v -> {
            if (Boolean.TRUE.equals(viewModel.importTab.getValue())) pickFile();
            else toggleRecording();
        });
        binding.pauseButton.setOnClickListener(v -> toggleRecording());
        binding.redoButton.setOnClickListener(v -> confirmDiscard(recorder::discard));
        binding.doneButton.setOnClickListener(v -> viewModel.finish());

        MeViewModel me = new ViewModelProvider(requireActivity()).get(MeViewModel.class);
        me.getMe().observe(getViewLifecycleOwner(), user -> {
            if (user == null) return;
            binding.initialText.setText(Formats.initial(Formats.displayName(user)));
            binding.nameText.setText(user.getNickname());
        });
        me.loadIfNeeded();

        viewModel.importTab.observe(getViewLifecycleOwner(), tab -> showState());
        viewModel.getImporting().observe(getViewLifecycleOwner(), importing -> showState());
        recorder.getState().observe(getViewLifecycleOwner(), state -> showState());
        recorder.getElapsed().observe(getViewLifecycleOwner(), elapsed ->
                binding.timeText.setText(Formats.duration(elapsed)));
        viewModel.getError().observe(getViewLifecycleOwner(), message -> {
            binding.errorText.setText(message);
            binding.errorText.setVisibility(message == null ? View.GONE : View.VISIBLE);
        });
        viewModel.getReady().observe(getViewLifecycleOwner(), event -> {
            Recording recording = event.getIfNotHandled();
            if (recording != null) openConfirm(recording);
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

    // ---- 녹음 ----

    private void toggleRecording() {
        switch (viewModel.recorder.getState().getValue()) {
            case RECORDING -> viewModel.recorder.pause();
            case PAUSED -> viewModel.recorder.resume();
            case IDLE -> {
                boolean granted = ContextCompat.checkSelfPermission(requireContext(),
                        Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
                if (granted) viewModel.start();
                else permission.launch(Manifest.permission.RECORD_AUDIO);
            }
        }
    }

    private void onPermission(boolean granted) {
        if (granted) {
            viewModel().start();
        } else if (shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO)) {
            viewModel().showError(R.string.record_need_permission);
        } else {
            // 다시 묻지 않도록 거절한 상태라 설정에서만 켤 수 있다
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.record_need_permission)
                    .setMessage(R.string.record_permission_settings)
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.record_open_settings, (dialog, which) -> openSettings())
                    .show();
        }
    }

    private void openSettings() {
        Uri app = Uri.fromParts("package", requireContext().getPackageName(), null);
        startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, app));
    }

    private void pickFile() {
        try {
            filePicker.launch("audio/*");
        } catch (ActivityNotFoundException e) {
            viewModel.showError(R.string.record_no_file_app);
        }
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

    // ---- 표시 ----

    private void showState() {
        VoiceRecorder.State state = viewModel.recorder.getState().getValue();
        boolean importTab = Boolean.TRUE.equals(viewModel.importTab.getValue());
        boolean importing = Boolean.TRUE.equals(viewModel.getImporting().getValue());
        boolean full = viewModel.recorder.isFull();
        boolean idle = state == VoiceRecorder.State.IDLE;
        boolean recording = state == VoiceRecorder.State.RECORDING;
        boolean paused = state == VoiceRecorder.State.PAUSED;

        confirmBack.setEnabled(!idle);
        binding.getRoot().setKeepScreenOn(recording);
        binding.recordTab.setSelected(!importTab);
        binding.importTab.setSelected(importTab);
        // 녹음한 것이 있는 동안에는 탭을 바꾸지 않는다
        setEnabled(binding.importTab, idle);
        setEnabled(binding.recordTab, !importing);
        setEnabled(binding.redoButton, !idle);
        setEnabled(binding.pauseButton, !idle && !full);
        setEnabled(binding.doneButton, !idle);

        int hint;
        int action;
        if (importTab) {
            hint = importing ? R.string.record_importing : R.string.record_import_hint;
            action = R.string.record_import;
        } else if (recording) {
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
        binding.mainButton.setImageResource(
                importTab ? R.drawable.ic_upload_large : R.drawable.ic_mic_large);
        binding.mainButton.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(
                requireContext(), recording ? R.color.daechu_light : R.color.daechu)));
        binding.mainButton.setEnabled(!importing && !full);
        binding.importProgress.setVisibility(importing ? View.VISIBLE : View.GONE);
        binding.timeText.setVisibility(importTab ? View.INVISIBLE : View.VISIBLE);
        binding.controls.setVisibility(importTab ? View.INVISIBLE : View.VISIBLE);

        int pauseLabel = paused ? R.string.record_resume : R.string.record_pause;
        binding.pauseButton.setImageResource(paused ? R.drawable.ic_mic : R.drawable.ic_pause);
        binding.pauseButton.setContentDescription(getString(pauseLabel));
        binding.pauseLabel.setText(pauseLabel);
    }

    private static void setEnabled(View view, boolean enabled) {
        view.setEnabled(enabled);
        view.setAlpha(enabled ? 1f : 0.4f);
    }

    private void openConfirm(Recording recording) {
        Bundle args = new Bundle();
        args.putString("exhibitId", requireArguments().getString("exhibitId"));
        args.putString("audioPath", recording.file.getAbsolutePath());
        args.putLong("durationMs", recording.durationMs);
        args.putBoolean("imported", recording.imported);
        nav.navigate(R.id.recordConfirmFragment, args);
    }
}

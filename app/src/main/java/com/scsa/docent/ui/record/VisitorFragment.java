package com.scsa.docent.ui.record;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;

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
import com.scsa.docent.data.model.ExhibitRequests.Visit;
import com.scsa.docent.data.model.Memory;
import com.scsa.docent.databinding.FragmentVisitorBinding;
import com.scsa.docent.databinding.ItemVisitorSentBinding;
import com.scsa.docent.ui.common.Formats;
import com.scsa.docent.ui.common.Photos;
import com.scsa.docent.util.UiUtil;

/**
 * 18. 추억 남기기 (방문자). 사진을 보고, 이름을 적고 녹음해서 전달한다.
 * 다른 사람의 추억은 개수만 보여주고, 내가 남긴 추억은 잘 도착했는지 확인하고 다시 들을 수 있다.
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
        binding.previewButton.setOnClickListener(v -> viewModel.playDraft());
        // 큰 체크 버튼과 같은 일을 한다. 체크만 보고는 보낸다는 걸 알기 어려워 글자로도 둔다
        binding.sendButton.setOnClickListener(v -> onMainButton());
        binding.homeButton.setOnClickListener(v -> nav.popBackStack());

        viewModel.getVisit().observe(getViewLifecycleOwner(), this::showVisit);
        viewModel.getPlayingId().observe(getViewLifecycleOwner(), id -> showPlaying());
        viewModel.player.getPlaying().observe(getViewLifecycleOwner(), playing -> showPlaying());
        viewModel.getMessage().observe(getViewLifecycleOwner(), event -> {
            String message = event.getIfNotHandled();
            if (message != null) UiUtil.toast(requireContext(), message);
        });
        if (viewModel.getVisit().getValue() == null) {
            viewModel.loadVisit(requireArguments().getString("exhibitId"));
        }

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
        if (!requireActivity().isChangingConfigurations()) {
            viewModel.recorder.pause();
            viewModel.player.pause();
        }
        super.onStop();
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    private void showVisit(Visit visit) {
        binding.titleText.setText(visit.getTitle());
        boolean hasPhoto = visit.getPhotoUrl() != null;
        binding.photoImage.setVisibility(hasPhoto ? View.VISIBLE : View.GONE);
        if (hasPhoto) Photos.show(binding.photoImage, visit.getPhotoUrl(), R.drawable.ic_picture);

        binding.myMemories.removeAllViews();
        binding.mySection.setVisibility(visit.getMemories().isEmpty() ? View.GONE : View.VISIBLE);
        for (Memory m : visit.getMemories()) {
            ItemVisitorSentBinding item = ItemVisitorSentBinding.inflate(
                    getLayoutInflater(), binding.myMemories, true);
            item.getRoot().setTag(m.getId());
            // 제목을 적었으면 제목, 없으면 남긴 이름
            String title = m.getTitle();
            item.nameText.setText(title == null || title.isEmpty() ? m.getAuthorNickname() : title);
            item.infoText.setText(Formats.shortDate(m.getCreatedAt()));
            item.durationText.setText(Formats.duration(m.getDurationMs()));
            item.getRoot().setOnClickListener(v -> viewModel.play(m));
        }
        showPlaying();
    }

    private void showPlaying() {
        boolean playing = Boolean.TRUE.equals(viewModel.player.getPlaying().getValue());
        boolean draft = playing && VisitorViewModel.DRAFT_ID.equals(viewModel.getPlayingId().getValue());
        binding.previewButton.setText(draft ? R.string.visitor_preview_pause : R.string.visitor_preview);
        binding.previewButton.setIconResource(draft ? R.drawable.ic_pause : R.drawable.ic_play);
        for (int i = 0; i < binding.myMemories.getChildCount(); i++) {
            View row = binding.myMemories.getChildAt(i);
            boolean on = playing && row.getTag().equals(viewModel.getPlayingId().getValue());
            ((ImageView) row.findViewById(R.id.playIcon))
                    .setImageResource(on ? R.drawable.ic_pause : R.drawable.ic_play);
        }
    }

    /**
     * 처음 누르면 녹음을 시작하고, 녹음 중에 누르면 마친다.
     * 마친 뒤에는 들어 보거나 다시 녹음할 수 있고, 한 번 더 눌러야 보낸다.
     */
    private void onMainButton() {
        UiUtil.hideKeyboard(binding.nameInput);
        UiUtil.hideKeyboard(binding.titleInput);
        VisitorViewModel.Step step = viewModel.getStep().getValue();
        VoiceRecorder.State state = viewModel.recorder.getState().getValue();
        if (step == VisitorViewModel.Step.RECORD && state != VoiceRecorder.State.IDLE) {
            viewModel.finishRecording();
            return;
        }
        String name = UiUtil.text(binding.nameInput);
        if (name.isEmpty()) {
            viewModel.showError(R.string.visitor_need_name);
            binding.nameInput.requestFocus();
            return;
        }
        if (step == VisitorViewModel.Step.RECORD) {
            mic.request();
            return;
        }
        // 제목은 녹음하면서 떠올리기도 하니 보낼 때 확인한다
        String title = UiUtil.text(binding.titleInput);
        if (title.isEmpty()) {
            viewModel.showError(R.string.register_need_title);
            binding.titleInput.requestFocus();
            return;
        }
        viewModel.send(requireArguments().getString("exhibitId"), name, title);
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
        boolean review = step == VisitorViewModel.Step.REVIEW;
        boolean recording = state == VoiceRecorder.State.RECORDING;
        boolean paused = state == VoiceRecorder.State.PAUSED;
        boolean recorded = review || unsent;

        confirmBack.setEnabled(recording || paused || recorded || sending);
        binding.getRoot().setKeepScreenOn(recording);
        binding.form.setVisibility(done ? View.GONE : View.VISIBLE);
        binding.done.setVisibility(done ? View.VISIBLE : View.GONE);

        int hint = sending ? R.string.visitor_hint_sending
                : unsent ? R.string.visitor_hint_unsent
                : review ? R.string.visitor_hint_review
                : recording ? R.string.visitor_hint_recording
                : paused ? R.string.visitor_hint_paused : R.string.record_hint_idle;
        int action = recorded ? R.string.visitor_send
                : recording || paused ? R.string.visitor_finish : R.string.record_start;
        showTime();
        binding.hintText.setText(hint);
        binding.mainButton.setContentDescription(getString(action));
        binding.mainButton.setImageResource(recording || paused ? R.drawable.ic_stop_large
                : recorded || sending ? R.drawable.ic_check_large : R.drawable.ic_mic_large);
        binding.mainButton.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(
                requireContext(), recording ? R.color.daechu_light : R.color.daechu)));
        binding.mainButton.setEnabled(!sending);
        binding.nameInput.setEnabled(!sending);
        binding.titleInput.setEnabled(!sending);
        binding.sendProgress.setVisibility(sending ? View.VISIBLE : View.GONE);
        binding.reviewActions.setVisibility(recorded ? View.VISIBLE : View.INVISIBLE);
    }
}

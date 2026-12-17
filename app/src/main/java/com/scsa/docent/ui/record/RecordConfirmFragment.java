package com.scsa.docent.ui.record;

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

import com.scsa.docent.R;
import com.scsa.docent.audio.Recording;
import com.scsa.docent.data.model.User;
import com.scsa.docent.databinding.FragmentRecordConfirmBinding;
import com.scsa.docent.ui.common.Formats;
import com.scsa.docent.ui.common.MeViewModel;
import com.scsa.docent.ui.common.Photos;
import com.scsa.docent.util.UiUtil;

import java.io.File;

/** 17. 추억 확인 · 등록. */
public class RecordConfirmFragment extends Fragment {
    private static final long TICK_MS = 100;

    /** 뷰의 postDelayed 는 뷰가 떼어진 뒤에 취소할 수 없어 따로 둔다. */
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::tick;
    /** 올리는 도중에는 화면을 닫지 않는다. */
    private final OnBackPressedCallback blockBack = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
        }
    };

    private FragmentRecordConfirmBinding binding;
    private RecordConfirmViewModel viewModel;
    private long durationMs;

    public RecordConfirmFragment() {
        super(R.layout.fragment_record_confirm);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        binding = FragmentRecordConfirmBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(RecordConfirmViewModel.class);
        NavController nav = NavHostFragment.findNavController(this);
        Bundle args = requireArguments();
        File file = new File(args.getString("audioPath"));
        durationMs = args.getLong("durationMs");
        boolean imported = args.getBoolean("imported");
        viewModel.load(args.getString("exhibitId"), new Recording(file, durationMs, imported));

        requireActivity().getOnBackPressedDispatcher()
                .addCallback(getViewLifecycleOwner(), blockBack);
        binding.backButton.setOnClickListener(v -> nav.popBackStack());
        binding.redoButton.setOnClickListener(v -> nav.popBackStack());
        binding.playButton.setOnClickListener(v -> viewModel.player.toggle());
        binding.waveform.setRestColor(ContextCompat.getColor(requireContext(), R.color.line));
        binding.waveform.setSeed(file.getName().hashCode());
        binding.waveform.setOnSeek(fraction -> {
            viewModel.player.seekTo(fraction);
            showTime();
        });
        // 가져온 파일은 종류가 이미 정해져 있다
        binding.kindGroup.setVisibility(imported ? View.GONE : View.VISIBLE);
        binding.kindVoice.setOnClickListener(v -> viewModel.isSound.setValue(false));
        binding.kindSound.setOnClickListener(v -> viewModel.isSound.setValue(true));
        binding.saveButton.setOnClickListener(v -> {
            UiUtil.hideKeyboard(v);
            viewModel.save(UiUtil.text(binding.titleInput));
        });

        MeViewModel me = new ViewModelProvider(requireActivity()).get(MeViewModel.class);
        me.getMe().observe(getViewLifecycleOwner(), user -> {
            showAuthor(user);
        });
        me.loadIfNeeded();
        viewModel.nickname.get().observe(getViewLifecycleOwner(), own -> showAuthor(me.getMe().getValue()));

        viewModel.getExhibit().observe(getViewLifecycleOwner(), exhibit -> {
            Photos.show(binding.photoImage, exhibit.getPhotoUrl(), R.drawable.ic_picture_small);
            binding.exhibitText.setText(exhibit.getTitle());
        });
        viewModel.isSound.observe(getViewLifecycleOwner(), sound -> {
            binding.kindVoice.setSelected(!sound);
            binding.kindSound.setSelected(sound);
        });
        viewModel.player.getPlaying().observe(getViewLifecycleOwner(), this::showPlaying);
        viewModel.getSaving().observe(getViewLifecycleOwner(), this::showSaving);
        viewModel.getError().observe(getViewLifecycleOwner(), message -> {
            binding.errorText.setText(message);
            binding.errorText.setVisibility(message == null ? View.GONE : View.VISIBLE);
        });
        viewModel.getSaved().observe(getViewLifecycleOwner(), saved -> {
            Toast.makeText(requireContext(), R.string.confirm_saved, Toast.LENGTH_SHORT).show();
            nav.popBackStack(R.id.recordFragment, true);
        });
    }

    private void showAuthor(User user) {
        String own = viewModel.nickname.get().getValue();
        if (own == null && user == null) return;
        binding.authorText.setText(getString(
                R.string.confirm_author,
                getString(R.string.nickname_me, own != null ? own : user.getNickname())));
    }

    @Override
    public void onStop() {
        if (!requireActivity().isChangingConfigurations()) viewModel.player.pause();
        super.onStop();
    }

    @Override
    public void onDestroyView() {
        handler.removeCallbacks(tick);
        binding = null;
        super.onDestroyView();
    }

    private void showSaving(boolean saving) {
        blockBack.setEnabled(saving);
        binding.backButton.setEnabled(!saving);
        binding.redoButton.setEnabled(!saving);
        binding.saveButton.setEnabled(!saving);
        binding.saveButton.setAlpha(saving ? 0.6f : 1f);
        binding.saveButton.setText(saving ? R.string.register_saving : R.string.confirm_save);
    }

    private void showPlaying(boolean playing) {
        binding.playButton.setImageResource(playing ? R.drawable.ic_pause : R.drawable.ic_play);
        binding.playButton.setContentDescription(
                getString(playing ? R.string.player_pause : R.string.confirm_preview));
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
        int position = viewModel.player.getPosition();
        int duration = viewModel.player.getDuration();
        boolean middle = position > 0 && position < duration;
        binding.timeText.setText(Formats.duration(middle ? position : durationMs));
        binding.waveform.setProgress(middle ? position / (float) duration : 0);
    }
}

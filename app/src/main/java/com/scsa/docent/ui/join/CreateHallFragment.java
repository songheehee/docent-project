package com.scsa.docent.ui.join;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.scsa.docent.R;
import com.scsa.docent.ui.common.DraftExit;
import com.scsa.docent.databinding.FragmentCreateHallBinding;
import com.scsa.docent.ui.common.HallColors;
import com.scsa.docent.ui.common.MeViewModel;
import com.scsa.docent.util.UiUtil;

/** 4. 새 전시관 열기. 사진 대신 표지 색을 고른다. */
public class CreateHallFragment extends Fragment {
    private FragmentCreateHallBinding binding;
    private CreateHallViewModel viewModel;

    public CreateHallFragment() {
        super(R.layout.fragment_create_hall);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        binding = FragmentCreateHallBinding.bind(view);
        NavController nav = NavHostFragment.findNavController(this);
        viewModel = new ViewModelProvider(this).get(CreateHallViewModel.class);
        MeViewModel me = new ViewModelProvider(requireActivity()).get(MeViewModel.class);

        UiUtil.nextInput(binding.nameInput, binding.nicknameInput);
        DraftExit.bind(this, binding.backButton, () -> Boolean.TRUE.equals(viewModel.getSaving().getValue()));
        binding.saveButton.setOnClickListener(v -> {
            UiUtil.hideKeyboard(v);
            viewModel.save(UiUtil.text(binding.nameInput),
                    me.hallNickname(UiUtil.text(binding.nicknameInput)));
        });
        binding.nameInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                showCover();
            }
        });
        me.getMe().observe(getViewLifecycleOwner(), user -> {
            if (user != null && binding.nicknameInput.length() == 0) {
                binding.nicknameInput.setText(user.getNickname());
            }
        });
        me.loadIfNeeded();

        binding.palette.setOnPick(viewModel.color::setValue);
        viewModel.color.observe(getViewLifecycleOwner(), color -> {
            showCover();
            binding.palette.select(color);
        });
        viewModel.getSaving().observe(getViewLifecycleOwner(), this::showSaving);
        viewModel.getError().observe(getViewLifecycleOwner(), message -> {
            binding.errorText.setText(message);
            binding.errorText.setVisibility(message == null ? View.GONE : View.VISIBLE);
        });
        viewModel.getCreated().observe(getViewLifecycleOwner(),
                hall -> openHall(nav, hall.getId(), R.id.createHallFragment));
    }

    /** 입력을 마친 화면으로 되돌아오지 않도록 그 화면을 지우고 전시관을 연다. */
    static void openHall(NavController nav, String hallId, int finishedScreen) {
        Bundle args = new Bundle();
        args.putString("hallId", hallId);
        args.putBoolean("showInviteOnCreate", finishedScreen == R.id.createHallFragment);
        nav.navigate(R.id.hallFragment, args,
                new NavOptions.Builder().setPopUpTo(finishedScreen, true).build());
    }

    private void showCover() {
        String name = UiUtil.text(binding.nameInput);
        HallColors.showCover(binding.coverText, viewModel.color.getValue(),
                name.isEmpty() ? getString(R.string.cover_preview_initial) : name);
    }

    private void showSaving(boolean saving) {
        binding.saveButton.setEnabled(!saving);
        binding.saveButton.setAlpha(saving ? 0.6f : 1f);
        binding.saveButton.setText(saving ? R.string.create_saving : R.string.create_save);
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}

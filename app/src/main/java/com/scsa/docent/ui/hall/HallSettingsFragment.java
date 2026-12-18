package com.scsa.docent.ui.hall;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.scsa.docent.R;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.databinding.DialogHallColorBinding;
import com.scsa.docent.databinding.DialogHallNicknameBinding;
import com.scsa.docent.databinding.FragmentHallSettingsBinding;
import com.scsa.docent.ui.common.HallColors;
import com.scsa.docent.util.UiUtil;

public class HallSettingsFragment extends Fragment {
    private FragmentHallSettingsBinding binding;
    private HallSettingsViewModel viewModel;
    private NavController nav;

    public HallSettingsFragment() {
        super(R.layout.fragment_hall_settings);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        binding = FragmentHallSettingsBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(HallSettingsViewModel.class);
        nav = NavHostFragment.findNavController(this);

        binding.backButton.setOnClickListener(v -> nav.popBackStack());
        binding.infoRow.setOnClickListener(v -> HallNameDialog.show(
                requireContext(), viewModel.getHall().getValue(), viewModel::updateName));
        binding.nicknameRow.setOnClickListener(v -> editNickname());
        binding.colorRow.setOnClickListener(v -> chooseColor());
        binding.leaveButton.setOnClickListener(v -> {
            Hall hall = viewModel.getHall().getValue();
            if (hall == null) return;
            if (!hall.isAdmin()) confirmLeave();
            else if (hall.getMemberCount() == 1) confirmDelete();
            else UiUtil.toast(requireContext(), R.string.transfer_before_leave);
        });

        viewModel.getHall().observe(getViewLifecycleOwner(), this::showHall);
        viewModel.getBusy().observe(getViewLifecycleOwner(), busy ->
                binding.progress.setVisibility(busy ? View.VISIBLE : View.INVISIBLE));
        viewModel.getLeft().observe(getViewLifecycleOwner(), left -> {
            UiUtil.toast(requireContext(), R.string.settings_left);
            nav.popBackStack(R.id.homeFragment, false);
        });
        viewModel.getDeleted().observe(getViewLifecycleOwner(), deleted -> {
            UiUtil.toast(requireContext(), R.string.settings_deleted);
            nav.popBackStack(R.id.homeFragment, false);
        });
        viewModel.getError().observe(getViewLifecycleOwner(), message -> {
            if (message == null) return;
            UiUtil.toast(requireContext(), message);
            viewModel.errorShown();
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        viewModel.load(requireArguments().getString("hallId"), false);
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    private void showHall(Hall hall) {
        binding.infoRow.setVisibility(hall.isAdmin() ? View.VISIBLE : View.GONE);
        binding.nicknameRow.setVisibility(View.VISIBLE);
        binding.colorRow.setVisibility(View.VISIBLE);
        binding.nicknameValue.setText(hall.getMyNickname() == null
                ? getString(R.string.nickname_base_used) : hall.getMyNickname());
        binding.colorValue.setText(HallColors.name(HallColors.selected(requireContext(), hall)));
        binding.leaveButton.setText(hall.isAdmin() && hall.getMemberCount() == 1
                ? R.string.settings_delete : R.string.settings_leave);
        binding.leaveButton.setVisibility(View.VISIBLE);
    }

    private void editNickname() {
        Hall hall = viewModel.getHall().getValue();
        if (hall == null) return;
        DialogHallNicknameBinding input = DialogHallNicknameBinding.inflate(getLayoutInflater());
        input.nicknameInput.setText(hall.getMyNickname());
        input.nicknameInput.setSelection(input.nicknameInput.length());
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.create_nickname)
                .setView(input.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.action_save, (dialog, which) -> {
                    String name = UiUtil.text(input.nicknameInput);
                    viewModel.updateNickname(name.isEmpty() ? null : name);
                }).show();
    }

    private void chooseColor() {
        Hall hall = viewModel.getHall().getValue();
        if (hall == null) return;
        DialogHallColorBinding input = DialogHallColorBinding.inflate(getLayoutInflater());
        String[] choice = {HallColors.overrideColor(requireContext(), hall)};
        java.util.function.Consumer<String> preview = key -> {
            choice[0] = key;
            String displayed = key == null ? hall.getColor() : key;
            HallColors.showCover(input.preview, displayed, hall.getName());
            input.palette.select(displayed);
            input.resetColor.setEnabled(key != null);
        };
        input.palette.setOnPick(preview);
        input.resetColor.setOnClickListener(v -> preview.accept(null));
        preview.accept(choice[0]);
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.personal_color)
                .setView(input.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.action_save, (dialog, which) -> {
                    HallColors.select(requireContext(), hall, choice[0]);
                    showHall(hall);
                    UiUtil.toast(requireContext(), R.string.color_saved);
                }).show();
    }

    private void confirmDelete() {
        Hall hall = viewModel.getHall().getValue();
        if (hall == null) return;
        confirm(R.string.settings_delete_title, getString(R.string.settings_delete_body, hall.getName()),
                R.string.settings_delete, viewModel::deleteHall);
    }

    /** 내 추억을 남길지 지울지 고르고 나간다. */
    private void confirmLeave() {
        String[] options = {getString(R.string.settings_leave_keep), getString(R.string.settings_leave_delete)};
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings_leave_title)
                .setItems(options, (dialog, which) -> confirm(R.string.settings_leave_title,
                        getString(R.string.settings_leave_body),
                        which == 0 ? R.string.settings_leave : R.string.settings_leave_delete,
                        () -> viewModel.leave(which == 1)))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void confirm(@StringRes int title, String body, @StringRes int action, Runnable onConfirm) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(title)
                .setMessage(body)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(action, (dialog, which) -> onConfirm.run())
                .show();
    }
}

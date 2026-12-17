package com.scsa.docent.ui.exhibit;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.PopupMenu;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.scsa.docent.R;
import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.databinding.FragmentCapsuleBinding;
import com.scsa.docent.ui.common.Formats;
import com.scsa.docent.ui.common.Photos;
import com.scsa.docent.util.UiUtil;

/** 15. 타임캡슐 잠금. 공개일까지 남은 날과 흐린 사진만 보여준다. */
public class CapsuleFragment extends Fragment {
    private FragmentCapsuleBinding binding;
    private ExhibitViewModel viewModel;
    private NavController nav;
    private String exhibitId;

    public CapsuleFragment() {
        super(R.layout.fragment_capsule);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        binding = FragmentCapsuleBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(ExhibitViewModel.class);
        nav = NavHostFragment.findNavController(this);
        exhibitId = requireArguments().getString("exhibitId");

        binding.backButton.setOnClickListener(v -> nav.popBackStack());
        binding.moreButton.setOnClickListener(v -> showMenu());
        binding.recordButton.setOnClickListener(v -> open(R.id.recordFragment, null));

        viewModel.getExhibit().observe(getViewLifecycleOwner(), this::show);
        viewModel.getDeleted().observe(getViewLifecycleOwner(), done -> nav.popBackStack());
        viewModel.getError().observe(getViewLifecycleOwner(), message ->
                UiUtil.toast(requireContext(), message));
    }

    /** 추억을 남기고 돌아왔거나 그 사이 날이 바뀌어 열렸을 수 있다. */
    @Override
    public void onStart() {
        super.onStart();
        viewModel.load(exhibitId);
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    private void show(Exhibit e) {
        if (!e.isLocked()) {
            open(R.id.exhibitFragment, new NavOptions.Builder()
                    .setPopUpTo(R.id.capsuleFragment, true).build());
            return;
        }
        Photos.show(binding.photoImage, e.getBlurPhotoUrl(), R.drawable.ic_picture);
        binding.titleText.setText(e.getTitle());
        binding.countText.setText(e.getMemoryCount() == 0 ? getString(R.string.exhibit_peek_empty)
                : getString(R.string.capsule_count, e.getMemoryCount()));
        binding.daysText.setText(getString(R.string.capsule_days, e.getDaysLeft()));
        binding.dateText.setText(getString(R.string.capsule_date, Formats.longDate(e.getOpenDate())));
        binding.content.setVisibility(View.VISIBLE);
        binding.moreButton.setVisibility(View.VISIBLE);
    }

    private void showMenu() {
        PopupMenu menu = new PopupMenu(requireContext(), binding.moreButton);
        menu.inflate(R.menu.menu_exhibit);
        menu.getMenu().findItem(R.id.edit).setVisible(viewModel.canEdit());
        menu.getMenu().findItem(R.id.delete).setVisible(viewModel.canDelete());
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.edit) {
                nav.navigate(R.id.exhibitRegisterFragment, viewModel.editArgs());
            } else if (item.getItemId() == R.id.linkTag) open(R.id.nfcWriteFragment, null);
            else confirmDelete();
            return true;
        });
        menu.show();
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.exhibit_delete_title)
                .setMessage(getString(R.string.exhibit_delete_body, binding.titleText.getText()))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) -> viewModel.delete())
                .show();
    }

    private void open(int destination, @Nullable NavOptions options) {
        Bundle args = new Bundle();
        args.putString("exhibitId", exhibitId);
        nav.navigate(destination, args, options);
    }
}

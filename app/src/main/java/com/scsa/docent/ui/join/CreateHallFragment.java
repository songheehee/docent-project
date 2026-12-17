package com.scsa.docent.ui.join;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.scsa.docent.R;
import com.scsa.docent.databinding.FragmentCreateHallBinding;
import com.scsa.docent.ui.common.MeViewModel;
import com.scsa.docent.ui.common.Photos;
import com.scsa.docent.util.UiUtil;

/** 4. 새 전시관 열기. */
public class CreateHallFragment extends Fragment {
    private final ActivityResultLauncher<PickVisualMediaRequest> gallery =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) viewModel().useCover(uri);
            });

    private FragmentCreateHallBinding binding;
    private CreateHallViewModel viewModel;

    public CreateHallFragment() {
        super(R.layout.fragment_create_hall);
    }

    /** 사진 선택 결과는 화면이 만들어지기 전에 올 수도 있다. */
    private CreateHallViewModel viewModel() {
        if (viewModel == null) viewModel = new ViewModelProvider(this).get(CreateHallViewModel.class);
        return viewModel;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        binding = FragmentCreateHallBinding.bind(view);
        NavController nav = NavHostFragment.findNavController(this);
        CreateHallViewModel vm = viewModel();
        MeViewModel me = new ViewModelProvider(requireActivity()).get(MeViewModel.class);

        binding.backButton.setOnClickListener(v -> nav.popBackStack());
        binding.coverBox.setOnClickListener(v -> gallery.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build()));
        addCategoryChips();
        binding.saveButton.setOnClickListener(v -> {
            UiUtil.hideKeyboard(v);
            vm.save(UiUtil.text(binding.nameInput), UiUtil.text(binding.categoryInput),
                    me.hallNickname(UiUtil.text(binding.nicknameInput)));
        });
        me.getMe().observe(getViewLifecycleOwner(), user -> {
            if (user != null && binding.nicknameInput.length() == 0) {
                binding.nicknameInput.setText(user.getNickname());
            }
        });
        me.loadIfNeeded();

        vm.category.observe(getViewLifecycleOwner(), this::showCategory);
        vm.getCoverPath().observe(getViewLifecycleOwner(), path -> {
            Photos.show(binding.coverImage, path, R.drawable.ic_picture);
            binding.coverImage.setVisibility(View.VISIBLE);
            binding.coverHint.setVisibility(View.GONE);
        });
        vm.getCoverLoading().observe(getViewLifecycleOwner(), loading -> {
            binding.coverProgress.setVisibility(loading ? View.VISIBLE : View.GONE);
            updateButton();
        });
        vm.getSaving().observe(getViewLifecycleOwner(), saving -> updateButton());
        vm.getError().observe(getViewLifecycleOwner(), message -> {
            binding.errorText.setText(message);
            binding.errorText.setVisibility(message == null ? View.GONE : View.VISIBLE);
        });
        vm.getCreated().observe(getViewLifecycleOwner(),
                hall -> openHall(nav, hall.getId(), R.id.createHallFragment));
    }

    /** 입력을 마친 화면으로 되돌아오지 않도록 그 화면을 지우고 전시관을 연다. */
    static void openHall(NavController nav, String hallId, int finishedScreen) {
        Bundle args = new Bundle();
        args.putString("hallId", hallId);
        nav.navigate(R.id.hallFragment, args,
                new NavOptions.Builder().setPopUpTo(finishedScreen, true).build());
    }

    /** 미리 정한 성격을 "직접 입력" 앞에 넣는다. */
    private void addCategoryChips() {
        for (String name : getResources().getStringArray(R.array.hall_categories)) {
            TextView chip = (TextView) getLayoutInflater()
                    .inflate(R.layout.item_category, binding.categories, false);
            chip.setText(name);
            chip.setTag(name);
            chip.setOnClickListener(v -> viewModel.category.setValue(name));
            binding.categories.addView(chip, binding.categories.getChildCount() - 1);
        }
        binding.customChip.setTag("");
        binding.customChip.setOnClickListener(v -> {
            viewModel.category.setValue("");
            binding.categoryInput.requestFocus();
        });
    }

    private void showCategory(String category) {
        for (int i = 0; i < binding.categories.getChildCount(); i++) {
            View chip = binding.categories.getChildAt(i);
            chip.setSelected(category.equals(chip.getTag()));
        }
        binding.categoryInput.setVisibility(category.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void updateButton() {
        boolean saving = Boolean.TRUE.equals(viewModel.getSaving().getValue());
        boolean busy = saving || Boolean.TRUE.equals(viewModel.getCoverLoading().getValue());
        binding.saveButton.setEnabled(!busy);
        binding.saveButton.setAlpha(busy ? 0.6f : 1f);
        binding.saveButton.setText(saving ? R.string.create_saving : R.string.create_save);
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}

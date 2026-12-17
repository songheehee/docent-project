package com.scsa.docent.ui.register;

import android.content.ActivityNotFoundException;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.scsa.docent.R;
import com.scsa.docent.databinding.SheetPhotoSourceBinding;
import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.databinding.FragmentExhibitRegisterBinding;
import com.scsa.docent.ui.common.CoachMarks;
import com.scsa.docent.ui.common.Dates;
import com.scsa.docent.ui.common.HallColors;
import com.scsa.docent.ui.common.Formats;
import com.scsa.docent.ui.common.Photos;
import com.scsa.docent.util.UiUtil;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

/** 10. 전시품 등록. exhibitId 를 받으면 그 전시품을 수정한다. 사진은 수정할 때 바꿀 수 없다. */
public class ExhibitRegisterFragment extends Fragment {
    private final ActivityResultLauncher<PickVisualMediaRequest> gallery =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) viewModel().onGalleryResult(uri);
            });
    private final ActivityResultLauncher<Uri> camera =
            registerForActivityResult(new ActivityResultContracts.TakePicture(),
                    taken -> viewModel().onCameraResult(taken));

    private FragmentExhibitRegisterBinding binding;
    private BottomSheetDialog photoSheet;
    private ExhibitRegisterViewModel viewModel;
    private String hallId;
    /** 새로 등록하는 중이면 null */
    private String exhibitId;

    public ExhibitRegisterFragment() {
        super(R.layout.fragment_exhibit_register);
    }

    /** 카메라 결과는 화면이 만들어지기 전에 올 수도 있다. */
    private ExhibitRegisterViewModel viewModel() {
        if (viewModel == null) {
            viewModel = new ViewModelProvider(this).get(ExhibitRegisterViewModel.class);
        }
        return viewModel;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        binding = FragmentExhibitRegisterBinding.bind(view);
        hallId = requireArguments().getString("hallId");
        exhibitId = requireArguments().getString("exhibitId");
        NavController nav = NavHostFragment.findNavController(this);
        ExhibitRegisterViewModel vm = viewModel();

        binding.closeButton.setOnClickListener(v -> nav.popBackStack());
        if (exhibitId == null) {
            binding.photoBox.setOnClickListener(v -> showPhotoSheet());
            binding.photoBox.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            binding.photoImage.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            binding.addPhoto.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            binding.changePhoto.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        updatePhotoActions();
        binding.privateRow.setOnClickListener(v -> binding.privateSwitch.performClick());
        binding.capsuleRow.setOnClickListener(v -> binding.capsuleSwitch.performClick());
        binding.privateSwitch.setOnCheckedChangeListener((v, on) -> vm.isPrivate.setValue(on));
        binding.capsuleSwitch.setOnCheckedChangeListener((v, on) -> vm.isCapsule.setValue(on));
        binding.openDateButton.setOnClickListener(v -> Dates.pick(requireContext(),
                HallColors.selected(requireContext(), hallId, requireArguments().getString("hallColor")),
                vm.openDate.getValue(), LocalDate.now().plusDays(1), vm::pickOpenDate));
        binding.testOpenButton.setOnClickListener(v -> vm.pickTestOpen());
        binding.nextButton.setOnClickListener(v -> save());
        if (exhibitId != null) binding.titleText.setText(R.string.title_exhibit_edit);

        observe(vm, nav);
        vm.loadMembers(hallId);
        if (exhibitId != null) vm.loadOriginal(exhibitId);
        else CoachMarks.showOnce(this, CoachMarks.REGISTER, guide());
    }

    /** 처음 등록하는 사람에게 밝혀서 알려 줄 곳들 */
    private List<CoachMarks.Step> guide() {
        return Arrays.asList(
                new CoachMarks.Step(() -> binding.photoBox,
                        R.string.guide_register_photo_title, R.string.guide_register_photo_body),
                new CoachMarks.Step(() -> (View) binding.privateSwitch.getParent(),
                        R.string.guide_register_private_title, R.string.guide_register_private_body),
                new CoachMarks.Step(() -> (View) binding.capsuleSwitch.getParent(),
                        R.string.guide_register_capsule_title, R.string.guide_register_capsule_body),
                new CoachMarks.Step(() -> binding.nextButton,
                        R.string.guide_register_next_title, R.string.guide_register_next_body));
    }

    private void showPhotoSheet() {
        if (photoSheet != null) return;
        BottomSheetDialog sheet = new BottomSheetDialog(requireContext());
        SheetPhotoSourceBinding options = SheetPhotoSourceBinding.inflate(getLayoutInflater());
        sheet.setContentView(options.getRoot());
        options.galleryButton.setOnClickListener(v -> {
            sheet.dismiss();
            gallery.launch(new PickVisualMediaRequest.Builder()
                    .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                    .build());
        });
        options.cameraButton.setOnClickListener(v -> {
            sheet.dismiss();
            openCamera();
        });
        photoSheet = sheet;
        sheet.setOnDismissListener(dialog -> photoSheet = null);
        sheet.show();
    }

    private void updatePhotoActions() {
        boolean hasPhoto = viewModel.photoPath.getValue() != null;
        boolean available = exhibitId == null
                && !Boolean.TRUE.equals(viewModel.getPhotoLoading().getValue())
                && !Boolean.TRUE.equals(viewModel.getSaving().getValue());
        binding.photoBox.setEnabled(available);
        binding.addPhoto.setVisibility(available && !hasPhoto ? View.VISIBLE : View.GONE);
        binding.changePhoto.setVisibility(available && hasPhoto ? View.VISIBLE : View.GONE);
        binding.photoBox.setContentDescription(available ? getString(hasPhoto
                ? R.string.register_change_photo : R.string.register_add_photo) : null);
    }

    private void save() {
        String title = UiUtil.text(binding.titleInput);
        String description = UiUtil.text(binding.descriptionInput);
        if (exhibitId == null) viewModel.save(hallId, title, description);
        else viewModel.update(exhibitId, title, description);
    }

    private void showOriginal(Exhibit e) {
        if (e == null) return;
        binding.titleInput.setText(e.getTitle());
        binding.descriptionInput.setText(e.getDescription());
        if (e.isLocked()) binding.descriptionInput.setHint(R.string.edit_locked_description_hint);
        viewModel.originalShown();
    }

    private void observe(ExhibitRegisterViewModel vm, NavController nav) {
        vm.photoPath.observe(getViewLifecycleOwner(), path -> {
            binding.photoImage.setVisibility(path == null ? View.GONE : View.VISIBLE);
            if (path != null) Photos.show(binding.photoImage, path, R.drawable.ic_picture);
            updatePhotoActions();
        });
        vm.getPhotoLoading().observe(getViewLifecycleOwner(), loading -> {
            binding.photoProgress.setVisibility(loading ? View.VISIBLE : View.GONE);
            updatePhotoActions();
            updateNextButton();
        });
        vm.isPrivate.observe(getViewLifecycleOwner(), on -> binding.privateSwitch.setChecked(on));
        vm.isCapsule.observe(getViewLifecycleOwner(), on -> {
            binding.capsuleSwitch.setChecked(on);
            binding.capsuleOptions.setVisibility(on ? View.VISIBLE : View.GONE);
        });
        vm.openDate.observe(getViewLifecycleOwner(), date -> showOpenDate());
        vm.testOpen.observe(getViewLifecycleOwner(), on -> showOpenDate());
        vm.getMembers().observe(getViewLifecycleOwner(), members -> updateNextButton());
        vm.getFilled().observe(getViewLifecycleOwner(), filled -> updateNextButton());
        vm.getOriginal().observe(getViewLifecycleOwner(), this::showOriginal);
        vm.getUpdated().observe(getViewLifecycleOwner(), exhibit -> {
            UiUtil.toast(requireContext(), R.string.edit_saved);
            nav.popBackStack();
        });
        vm.getSaving().observe(getViewLifecycleOwner(), saving -> {
            updatePhotoActions();
            updateNextButton();
        });
        vm.getError().observe(getViewLifecycleOwner(), message -> {
            binding.errorText.setText(message);
            binding.errorText.setVisibility(message == null ? View.GONE : View.VISIBLE);
        });
        vm.getCreated().observe(getViewLifecycleOwner(), exhibit -> openNfcWrite(nav, exhibit));
    }

    private void showOpenDate() {
        String date = viewModel.openDate.getValue();
        boolean test = Boolean.TRUE.equals(viewModel.testOpen.getValue());
        binding.openDateButton.setText(date == null || test
                ? getString(R.string.register_open_date) : Formats.date(date));
        binding.testOpenButton.setSelected(test);
        binding.testOpenButton.setText(test ? R.string.register_test_on : R.string.register_test_open);
    }

    private void updateNextButton() {
        boolean saving = Boolean.TRUE.equals(viewModel.getSaving().getValue());
        boolean loading = Boolean.TRUE.equals(viewModel.getPhotoLoading().getValue());
        // 원래 값과 구성원 목록을 받기 전에 저장하면 비어 있는 값으로 덮어쓴다
        if (exhibitId != null) {
            loading = !Boolean.TRUE.equals(viewModel.getFilled().getValue())
                    || viewModel.getMembers().getValue() == null;
        }
        binding.nextButton.setEnabled(!saving && !loading);
        binding.nextButton.setAlpha(saving || loading ? 0.6f : 1f);
        if (exhibitId == null) {
            binding.nextButton.setText(saving ? R.string.register_saving : R.string.register_next);
        } else {
            binding.nextButton.setText(saving ? R.string.edit_saving : R.string.action_save);
        }
    }

    private void openCamera() {
        try {
            File file = viewModel.newCameraFile();
            camera.launch(FileProvider.getUriForFile(requireContext(),
                    requireContext().getPackageName() + ".files", file));
        } catch (ActivityNotFoundException | IOException e) {
            viewModel.showError(R.string.register_no_camera);
        }
    }

    /** 등록을 마친 화면으로 되돌아오지 않도록 이 화면을 지우고 넘어간다. */
    private static void openNfcWrite(NavController nav, Exhibit exhibit) {
        Bundle args = new Bundle();
        args.putString("exhibitId", exhibit.getId());
        nav.navigate(R.id.nfcWriteFragment, args, new NavOptions.Builder()
                .setPopUpTo(R.id.exhibitRegisterFragment, true)
                .build());
    }

    @Override
    public void onDestroyView() {
        if (photoSheet != null) photoSheet.dismiss();
        binding = null;
        super.onDestroyView();
    }
}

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

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.scsa.docent.R;
import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.databinding.FragmentExhibitRegisterBinding;
import com.scsa.docent.ui.common.Dates;
import com.scsa.docent.ui.common.Formats;
import com.scsa.docent.ui.common.Photos;
import com.scsa.docent.util.UiUtil;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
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
        binding.galleryButton.setOnClickListener(v -> gallery.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));
        binding.cameraButton.setOnClickListener(v -> openCamera());
        binding.kindPhoto.setOnClickListener(v -> vm.kind.setValue(Exhibit.KIND_PHOTO));
        binding.kindFrame.setOnClickListener(v -> vm.kind.setValue(Exhibit.KIND_FRAME));
        binding.subjectsRow.setOnClickListener(v -> pickSubjects());
        binding.privateSwitch.setOnCheckedChangeListener((v, on) -> vm.isPrivate.setValue(on));
        binding.capsuleSwitch.setOnCheckedChangeListener((v, on) -> vm.isCapsule.setValue(on));
        binding.openDateButton.setOnClickListener(v -> Dates.pick(requireContext(),
                vm.openDate.getValue(), LocalDate.now().plusDays(1), vm.openDate::setValue));
        binding.recipientButton.setOnClickListener(v -> pickRecipient());
        binding.nextButton.setOnClickListener(v -> save());
        if (exhibitId != null) binding.titleText.setText(R.string.title_exhibit_edit);

        observe(vm, nav);
        vm.loadPeople(hallId);
        if (exhibitId != null) vm.loadOriginal(exhibitId);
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
            // 사진을 고르면 크게 보여주고 바꾸기 버튼은 아래로 내린다
            float density = getResources().getDisplayMetrics().density;
            binding.photoBox.getLayoutParams().height = (int) ((path == null ? 104 : 220) * density);
            binding.photoBox.requestLayout();
            binding.photoButtons.setTranslationY(path == null ? 0 : 76 * density);
        });
        vm.getPhotoLoading().observe(getViewLifecycleOwner(), loading -> {
            binding.photoProgress.setVisibility(loading ? View.VISIBLE : View.GONE);
            binding.photoButtons.setVisibility(
                    loading || exhibitId != null ? View.INVISIBLE : View.VISIBLE);
            updateNextButton();
        });
        vm.kind.observe(getViewLifecycleOwner(), kind -> {
            binding.kindPhoto.setSelected(Exhibit.KIND_PHOTO.equals(kind));
            binding.kindFrame.setSelected(Exhibit.KIND_FRAME.equals(kind));
        });
        vm.isPrivate.observe(getViewLifecycleOwner(), on -> {
            binding.privateSwitch.setChecked(on);
            binding.recipientButton.setVisibility(on ? View.GONE : View.VISIBLE);
        });
        vm.isCapsule.observe(getViewLifecycleOwner(), on -> {
            binding.capsuleSwitch.setChecked(on);
            binding.capsuleOptions.setVisibility(on ? View.VISIBLE : View.GONE);
        });
        vm.openDate.observe(getViewLifecycleOwner(), date -> binding.openDateButton.setText(
                date == null ? getString(R.string.register_open_date) : Formats.date(date)));
        vm.recipientId.observe(getViewLifecycleOwner(), id -> showPeople());
        vm.subjectKeys.observe(getViewLifecycleOwner(), keys -> showPeople());
        vm.getPeople().observe(getViewLifecycleOwner(), people -> {
            showPeople();
            updateNextButton();
        });
        vm.getFilled().observe(getViewLifecycleOwner(), filled -> updateNextButton());
        vm.getOriginal().observe(getViewLifecycleOwner(), this::showOriginal);
        vm.getUpdated().observe(getViewLifecycleOwner(), exhibit -> {
            UiUtil.toast(requireContext(), R.string.edit_saved);
            nav.popBackStack();
        });
        vm.getSaving().observe(getViewLifecycleOwner(), saving -> updateNextButton());
        vm.getError().observe(getViewLifecycleOwner(), message -> {
            binding.errorText.setText(message);
            binding.errorText.setVisibility(message == null ? View.GONE : View.VISIBLE);
        });
        vm.getCreated().observe(getViewLifecycleOwner(), exhibit -> openNfcWrite(nav, exhibit));
    }

    private void updateNextButton() {
        boolean saving = Boolean.TRUE.equals(viewModel.getSaving().getValue());
        boolean loading = Boolean.TRUE.equals(viewModel.getPhotoLoading().getValue());
        // 원래 값과 주인공 목록을 받기 전에 저장하면 비어 있는 값으로 덮어쓴다
        if (exhibitId != null) {
            loading = !Boolean.TRUE.equals(viewModel.getFilled().getValue())
                    || viewModel.getPeople().getValue() == null;
        }
        binding.nextButton.setEnabled(!saving && !loading);
        binding.nextButton.setAlpha(saving || loading ? 0.6f : 1f);
        if (exhibitId == null) {
            binding.nextButton.setText(saving ? R.string.register_saving : R.string.register_next);
        } else {
            binding.nextButton.setText(saving ? R.string.edit_saving : R.string.action_save);
        }
    }

    private void showPeople() {
        List<String> names = new ArrayList<>();
        for (Person p : viewModel.selectedPeople()) names.add(p.name);
        binding.subjectsText.setText(names.isEmpty()
                ? getString(R.string.register_subjects_none) : String.join(", ", names));

        Person recipient = viewModel.recipient();
        binding.recipientButton.setText(getString(R.string.register_recipient,
                recipient == null ? getString(R.string.register_everyone) : recipient.name));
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

    private void pickSubjects() {
        List<Person> all = viewModel.getPeople().getValue();
        if (all == null) return;
        ArrayList<String> keys = new ArrayList<>(viewModel.subjectKeys.getValue());
        String[] names = new String[all.size()];
        boolean[] checked = new boolean[all.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = all.get(i).name;
            checked[i] = keys.contains(all.get(i).id);
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.register_subjects)
                .setMultiChoiceItems(names, checked, (dialog, which, on) -> {
                    String key = all.get(which).id;
                    if (on) keys.add(key);
                    else keys.remove(key);
                })
                .setPositiveButton(R.string.confirm,
                        (dialog, which) -> viewModel.subjectKeys.setValue(keys))
                .setNegativeButton(R.string.cancel, null)
                .setNeutralButton(R.string.subject_add, (dialog, which) -> {
                    viewModel.subjectKeys.setValue(keys);
                    SubjectDialog.show(requireContext(), (name, start, end) ->
                            viewModel.addSubject(hallId, name, start, end));
                })
                .show();
    }

    /** 받는 사람은 앱을 쓰는 구성원만 고를 수 있다. */
    private void pickRecipient() {
        List<Person> members = members();
        String[] names = new String[members.size() + 1];
        names[0] = getString(R.string.register_everyone);
        int selected = 0;
        for (int i = 0; i < members.size(); i++) {
            names[i + 1] = members.get(i).name;
            if (members.get(i).id.equals(viewModel.recipientId.getValue())) selected = i + 1;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setSingleChoiceItems(names, selected, (dialog, which) -> {
                    viewModel.recipientId.setValue(
                            which == 0 ? null : members.get(which - 1).id);
                    dialog.dismiss();
                })
                .show();
    }

    private List<Person> members() {
        List<Person> result = new ArrayList<>();
        List<Person> all = viewModel.getPeople().getValue();
        if (all == null) return result;
        for (Person p : all) {
            if (p.isMember) result.add(p);
        }
        return result;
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
        binding = null;
        super.onDestroyView();
    }
}

package com.scsa.docent.ui.my;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.scsa.docent.R;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.data.model.User;
import com.scsa.docent.databinding.DialogHallNicknameBinding;
import com.scsa.docent.databinding.FragmentNicknameBinding;
import com.scsa.docent.databinding.ItemNicknamePreviewBinding;
import com.scsa.docent.ui.common.MeViewModel;
import com.scsa.docent.util.ImageUtil;
import com.scsa.docent.util.Resource;
import com.scsa.docent.util.UiUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * 9 내 호칭: 기본 호칭, 이름, 사진.
 * 아래에서 전시관마다 다른 호칭을 정할 수 있고, 정하지 않은 전시관에는 기본 호칭이 보인다.
 */
public class NicknameFragment extends Fragment {

    private FragmentNicknameBinding binding;
    private NicknameViewModel viewModel;
    private MeViewModel meViewModel;
    private final List<ItemNicknamePreviewBinding> previews = new ArrayList<>();
    private boolean filled;

    /** 시스템 사진 선택기 (권한 필요 없음) */
    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhoto =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) viewModel.uploadPhoto(uri);
            });

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentNicknameBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(NicknameViewModel.class);
        meViewModel = new ViewModelProvider(requireActivity()).get(MeViewModel.class);
        filled = savedInstanceState != null;   // 화면을 돌렸으면 입력 중인 글자를 그대로 둔다

        binding.buttonBack.setOnClickListener(v -> NavHostFragment.findNavController(this).navigateUp());
        binding.buttonPhotoChange.setOnClickListener(v -> pickPhoto.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build()));
        binding.buttonPhotoDelete.setOnClickListener(v -> viewModel.deletePhoto());
        binding.buttonSave.setOnClickListener(v -> save());

        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) { updatePreviews(); }
        };
        binding.editNickname.addTextChangedListener(watcher);
        binding.editName.addTextChangedListener(watcher);

        meViewModel.getMe().observe(getViewLifecycleOwner(), me -> {
            if (me == null) return;
            if (!filled) {
                filled = true;
                binding.editNickname.setText(me.getNickname());
                binding.editName.setText(me.getName());
            }
            ImageUtil.loadAvatar(binding.imageAvatar, me.getPhotoUrl());
            binding.buttonPhotoDelete.setVisibility(me.getPhotoUrl() != null ? View.VISIBLE : View.GONE);
            updatePreviews();
        });
        meViewModel.loadIfNeeded();

        viewModel.getHalls().observe(getViewLifecycleOwner(), this::showHalls);
        if (viewModel.getHalls().getValue() == null) viewModel.loadHalls();
        viewModel.getHallMessage().observe(getViewLifecycleOwner(), event -> {
            String message = event.getIfNotHandled();
            if (message != null) UiUtil.toast(requireContext(), message);
        });

        viewModel.getSaveResult().observe(getViewLifecycleOwner(), event -> {
            Resource<User> r = event.peek();
            showLoading(r.isLoading());
            if (r.isLoading()) return;
            if (event.getIfNotHandled() == null) return;
            if (r.isSuccess()) {
                showError(null);
                meViewModel.setMe(r.data);   // 홈·마이 화면에도 바로 반영
                Integer msg = viewModel.getSuccessMessage().getValue();
                if (msg != null) UiUtil.toast(requireContext(), msg);
            } else {
                showError(UiUtil.message(requireContext(), r.error));
            }
        });
    }

    private void save() {
        String nickname = UiUtil.text(binding.editNickname);
        String name = UiUtil.text(binding.editName);
        binding.layoutNickname.setError(null);
        binding.layoutName.setError(null);
        if (nickname.isEmpty()) {
            binding.layoutNickname.setError(getString(R.string.error_required));
            return;
        }
        if (name.isEmpty()) {
            binding.layoutName.setError(getString(R.string.error_required));
            return;
        }
        UiUtil.hideKeyboard(binding.getRoot());
        viewModel.saveProfile(nickname, name);
    }

    /** 참여한 전시관마다 카드 하나. 전시관이 없으면 안내 문구 */
    private void showHalls(List<Hall> halls) {
        binding.containerPreview.removeAllViews();
        previews.clear();
        binding.textPreviewEmpty.setVisibility(halls.isEmpty() ? View.VISIBLE : View.GONE);
        LayoutInflater inflater = getLayoutInflater();
        for (Hall hall : halls) {
            ItemNicknamePreviewBinding item =
                    ItemNicknamePreviewBinding.inflate(inflater, binding.containerPreview, true);
            item.textHall.setText(hall.getName());
            item.getRoot().setTag(hall);
            item.getRoot().setOnClickListener(v -> editHallNickname(hall));
            previews.add(item);
        }
        updatePreviews();
    }

    /** 전시관 호칭은 아래 저장 버튼과 상관없이 바로 저장된다. */
    private void editHallNickname(Hall hall) {
        DialogHallNicknameBinding content = DialogHallNicknameBinding.inflate(getLayoutInflater());
        User me = meViewModel.getMe().getValue();
        content.nicknameInput.setText(hall.getMyNickname() != null ? hall.getMyNickname()
                : me == null ? "" : me.getNickname());
        content.nicknameInput.setSelection(content.nicknameInput.length());
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(getString(R.string.hall_nickname_title, hall.getName()))
                .setView(content.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.action_save, (dialog, which) -> viewModel.saveHallNickname(
                        hall.getId(), meViewModel.hallNickname(UiUtil.text(content.nicknameInput))))
                .show();
    }

    /** 입력 중인 기본 호칭·이름을 바로 보여 준다 (사진은 저장된 사진) */
    private void updatePreviews() {
        if (binding == null) return;
        String nickname = UiUtil.text(binding.editNickname);
        String name = UiUtil.text(binding.editName);
        User me = meViewModel.getMe().getValue();
        for (ItemNicknamePreviewBinding item : previews) {
            String own = ((Hall) item.getRoot().getTag()).getMyNickname();
            item.textNickname.setText(own != null ? own : nickname);
            item.textName.setText(own != null ? name : getString(R.string.nickname_base_used));
            ImageUtil.loadAvatar(item.imageAvatar, me == null ? null : me.getPhotoUrl());
        }
    }

    private void showLoading(boolean loading) {
        binding.progressSave.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.buttonSave.setText(loading ? "" : getString(R.string.action_save));
        binding.buttonSave.setEnabled(!loading);
        binding.buttonPhotoChange.setEnabled(!loading);
        binding.buttonPhotoDelete.setEnabled(!loading);
    }

    private void showError(@Nullable String message) {
        binding.textError.setText(message);
        binding.textError.setVisibility(message == null ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        previews.clear();
        binding = null;
    }
}

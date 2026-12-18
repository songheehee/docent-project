package com.scsa.docent.ui.join;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.scsa.docent.R;
import com.scsa.docent.ui.common.DraftExit;
import com.scsa.docent.data.model.HallRequests.InvitePreview;
import com.scsa.docent.databinding.FragmentJoinHallBinding;
import com.scsa.docent.ui.common.Formats;
import com.scsa.docent.util.ImageUtil;
import com.scsa.docent.ui.common.MeViewModel;
import com.scsa.docent.util.UiUtil;

/** 5. 초대 코드로 참여. */
public class JoinHallFragment extends Fragment {
    private FragmentJoinHallBinding binding;
    private JoinHallViewModel viewModel;

    public JoinHallFragment() {
        super(R.layout.fragment_join_hall);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        binding = FragmentJoinHallBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(JoinHallViewModel.class);
        NavController nav = NavHostFragment.findNavController(this);

        binding.codeInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                showCode(s.toString());
                viewModel.setCode(s.toString());
            }
        });
        showCode(binding.codeInput.getText().toString());

        MeViewModel me = new ViewModelProvider(requireActivity()).get(MeViewModel.class);
        UiUtil.nextInput(binding.codeInput, binding.nicknameInput);
        DraftExit.bind(this, binding.backButton, () -> Boolean.TRUE.equals(viewModel.getJoining().getValue()));
        binding.joinButton.setOnClickListener(v ->
                viewModel.join(me.hallNickname(UiUtil.text(binding.nicknameInput))));
        me.getMe().observe(getViewLifecycleOwner(), user -> {
            if (user == null) return;
            String name = Formats.displayName(user);
            ImageUtil.loadAvatar(binding.profileAvatar, user.getPhotoUrl());
            if (binding.nicknameInput.length() == 0) binding.nicknameInput.setText(user.getNickname());
        });
        me.loadIfNeeded();

        com.scsa.docent.ui.common.LoadFeedback.observe(this, viewModel.getLookupError(), viewModel::retryLookup);
        viewModel.getPreview().observe(getViewLifecycleOwner(), this::showPreview);
        viewModel.getJoining().observe(getViewLifecycleOwner(), joining -> updateButton());
        viewModel.getError().observe(getViewLifecycleOwner(), message -> {
            binding.errorText.setText(message);
            binding.errorText.setVisibility(message == null ? View.GONE : View.VISIBLE);
        });
        viewModel.getJoinedHallId().observe(getViewLifecycleOwner(),
                id -> CreateHallFragment.openHall(nav, id, R.id.joinHallFragment));
    }

    /** 글자는 투명한 입력칸 뒤의 여섯 칸에 보여준다. */
    private void showCode(String code) {
        for (int i = 0; i < binding.codeCells.getChildCount(); i++) {
            TextView cell = (TextView) binding.codeCells.getChildAt(i);
            cell.setText(i < code.length() ? code.substring(i, i + 1) : "");
            cell.setSelected(i == code.length());
        }
    }

    private void showPreview(@Nullable InvitePreview preview) {
        binding.hallRow.setVisibility(preview == null ? View.GONE : View.VISIBLE);
        if (preview != null) {
            if (binding.codeInput.hasFocus() && preview.isAlreadyMember()) UiUtil.hideKeyboard(binding.codeInput);
            binding.hallNameText.setText(preview.getHallName());
            binding.hallInfoText.setText(getString(R.string.hall_tag, preview.getMemberCount()));
        }
        updateButton();
    }

    private void updateButton() {
        InvitePreview preview = viewModel.getPreview().getValue();
        boolean joining = Boolean.TRUE.equals(viewModel.getJoining().getValue());
        boolean enabled = preview != null && !joining;
        boolean member = preview != null && preview.isAlreadyMember();
        binding.codeInput.setEnabled(!joining);
        binding.joinButton.setEnabled(enabled);
        binding.joinButton.setAlpha(enabled ? 1f : 0.5f);
        // 이미 참여한 전시관의 호칭은 내 호칭 화면에서 바꾼다
        binding.nicknameInput.setEnabled(!joining && !member);
        binding.joinButton.setText(joining ? R.string.join_saving
                : member ? R.string.join_open : R.string.join_save);
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}

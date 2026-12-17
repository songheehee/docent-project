package com.scsa.docent.ui.hall;

import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.scsa.docent.R;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.data.model.Member;
import com.scsa.docent.databinding.FragmentHallMembersBinding;
import com.scsa.docent.databinding.ItemMemberBinding;
import com.scsa.docent.ui.common.Formats;
import com.scsa.docent.util.UiUtil;
import com.scsa.docent.util.ImageUtil;

import java.util.List;

public class HallMembersFragment extends Fragment {
    private FragmentHallMembersBinding binding;
    private HallSettingsViewModel viewModel;
    private NavController nav;

    public HallMembersFragment() {
        super(R.layout.fragment_hall_members);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        binding = FragmentHallMembersBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(HallSettingsViewModel.class);
        nav = NavHostFragment.findNavController(this);

        binding.backButton.setOnClickListener(v -> nav.popBackStack());
        HallInviteCard.bind(binding.inviteCard, getViewLifecycleOwner(), viewModel);
        viewModel.getHall().observe(getViewLifecycleOwner(), hall -> showMembers());
        viewModel.getMembers().observe(getViewLifecycleOwner(), members -> showMembers());
        viewModel.getBusy().observe(getViewLifecycleOwner(), busy ->
                binding.progress.setVisibility(busy ? View.VISIBLE : View.INVISIBLE));
        viewModel.getError().observe(getViewLifecycleOwner(), message -> {
            if (message == null) return;
            UiUtil.toast(requireContext(), message);
            viewModel.errorShown();
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        viewModel.load(requireArguments().getString("hallId"), true);
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    private boolean isAdmin() {
        Hall hall = viewModel.getHall().getValue();
        return hall != null && hall.isAdmin();
    }


    /** 큐레이터인지 알아야 버튼을 정할 수 있어 전시관과 멤버가 모두 도착해야 그린다. */
    private void showMembers() {
        List<Member> members = viewModel.getMembers().getValue();
        if (members == null || viewModel.getHall().getValue() == null) return;

        binding.memberCount.setText(getString(R.string.settings_members, members.size()));
        binding.members.removeAllViews();
        for (Member m : members) {
            bindMember(ItemMemberBinding.inflate(getLayoutInflater(), binding.members, true), m);
        }
    }

    private void bindMember(ItemMemberBinding item, Member m) {
        Context context = requireContext();
        item.initialText.setText(Formats.initial(m.getNickname()));
        item.initialText.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(
                context, m.isMe() ? R.color.ssuk_bg : R.color.photo)));
        item.initialText.setTextColor(ContextCompat.getColor(
                context, m.isMe() ? R.color.ssuk_text : R.color.avatar_text));
        boolean photo = m.getPhotoUrl() != null && !m.getPhotoUrl().isEmpty();
        item.initialText.setVisibility(photo ? View.GONE : View.VISIBLE);
        item.avatar.setVisibility(photo ? View.VISIBLE : View.GONE);
        if (photo) ImageUtil.loadAvatar(item.avatar, m.getPhotoUrl());
        item.nameText.setText(Formats.nickname(context, m.getNickname(), m.isMe()));
        item.adminTag.setVisibility(m.isAdmin() ? View.VISIBLE : View.GONE);

        boolean canManage = isAdmin() && !m.isMe();
        item.moreButton.setVisibility(canManage ? View.VISIBLE : View.GONE);
        item.moreButton.setContentDescription(getString(R.string.settings_member_more, m.getNickname()));
        item.moreButton.setOnClickListener(v -> showMemberMenu(v, m));
    }

    private void showMemberMenu(View anchor, Member m) {
        PopupMenu menu = new PopupMenu(requireContext(), anchor);
        menu.getMenu().add(R.string.settings_transfer).setOnMenuItemClickListener(item -> {
            confirmTransfer(m);
            return true;
        });
        menu.getMenu().add(R.string.settings_remove).setOnMenuItemClickListener(item -> {
            confirm(R.string.settings_remove_title, getString(R.string.settings_remove_body, m.getNickname()),
                    R.string.settings_remove, () -> viewModel.remove(m));
            return true;
        });
        menu.show();
    }

    /** 큐레이터는 한 명만. 넘기면 나는 일반 멤버이 된다 */
    private void confirmTransfer(Member m) {
        confirm(R.string.settings_transfer_title, getString(R.string.settings_transfer_body, m.getNickname()),
                R.string.settings_transfer_confirm, () -> viewModel.transferAdmin(m));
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

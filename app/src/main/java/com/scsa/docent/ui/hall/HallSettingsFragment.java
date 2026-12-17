package com.scsa.docent.ui.hall;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Build;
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
import com.scsa.docent.audio.Playback;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.data.model.Member;
import com.scsa.docent.data.model.Memory;
import com.scsa.docent.databinding.FragmentHallSettingsBinding;
import com.scsa.docent.databinding.ItemMemberBinding;
import com.scsa.docent.databinding.ItemVisitorMemoryBinding;
import com.scsa.docent.ui.common.Formats;
import com.scsa.docent.util.UiUtil;

import java.util.Collections;
import java.util.List;

/** 8. 전시관 설정. 일반 구성원에게는 구성원 목록과 나가기만 보인다. */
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
        binding.copyButton.setOnClickListener(v -> copyCode());
        binding.redoButton.setOnClickListener(v -> confirm(R.string.settings_redo_title,
                getString(R.string.settings_redo_body), R.string.settings_redo, viewModel::regenerateCode));
        binding.visitorRow.setOnClickListener(v -> {
            viewModel.visitorsExpanded = !viewModel.visitorsExpanded;
            showVisitorMemories();
        });
        binding.infoRow.setOnClickListener(v -> HallNameDialog.show(
                requireContext(), viewModel.getHall().getValue(), viewModel::updateName));
        binding.leaveButton.setOnClickListener(v -> {
            if (canDelete()) confirmDelete();
            else confirmLeave();
        });

        viewModel.getHall().observe(getViewLifecycleOwner(), this::showHall);
        viewModel.getMembers().observe(getViewLifecycleOwner(), members -> showMembers());
        viewModel.getVisitorMemories().observe(getViewLifecycleOwner(), memories -> showVisitorMemories());
        Playback.get().getState().observe(getViewLifecycleOwner(), state -> showVisitorMemories());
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
        viewModel.load(requireArguments().getString("hallId"));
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

    /** 관리자 혼자 남았을 때만 전시관을 삭제할 수 있다 */
    private boolean canDelete() {
        List<Member> members = viewModel.getMembers().getValue();
        return isAdmin() && members != null && members.size() == 1;
    }

    private void confirmDelete() {
        Hall hall = viewModel.getHall().getValue();
        if (hall == null) return;
        confirm(R.string.settings_delete_title, getString(R.string.settings_delete_body, hall.getName()),
                R.string.settings_delete, viewModel::deleteHall);
    }

    private void showHall(Hall hall) {
        int adminOnly = hall.isAdmin() ? View.VISIBLE : View.GONE;
        binding.codeCard.setVisibility(adminOnly);
        binding.infoRow.setVisibility(adminOnly);
        binding.leaveButton.setVisibility(View.VISIBLE);
        String code = hall.getInviteCode();
        binding.codeText.setText(code == null ? null : code.substring(0, 3) + " " + code.substring(3));
        showMembers();
        showVisitorMemories();
    }

    // ---- 초대 코드 ----

    private void copyCode() {
        Hall hall = viewModel.getHall().getValue();
        if (hall == null || hall.getInviteCode() == null) return;
        ClipboardManager clipboard = (ClipboardManager)
                requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(ClipData.newPlainText(
                getString(R.string.settings_code), hall.getInviteCode()));
        // 안드로이드 13부터는 복사했다는 안내를 시스템이 보여준다
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            UiUtil.toast(requireContext(), R.string.settings_copied);
        }
    }

    // ---- 구성원 ----

    /** 관리자인지 알아야 버튼을 정할 수 있어 전시관과 구성원이 모두 도착해야 그린다. */
    private void showMembers() {
        List<Member> members = viewModel.getMembers().getValue();
        if (members == null || viewModel.getHall().getValue() == null) return;

        binding.memberCount.setText(getString(R.string.settings_members, members.size()));
        // 관리자 혼자 남으면 나가기 대신 전시관 삭제
        binding.leaveButton.setText(canDelete() ? R.string.settings_delete : R.string.settings_leave);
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

    /** 관리자는 한 명만. 넘기면 나는 일반 구성원이 된다 */
    private void confirmTransfer(Member m) {
        confirm(R.string.settings_transfer_title, getString(R.string.settings_transfer_body, m.getNickname()),
                R.string.settings_transfer_confirm, () -> viewModel.transferAdmin(m));
    }

    // ---- 방문자 추억 ----

    private void showVisitorMemories() {
        binding.visitorRow.setVisibility(isAdmin() ? View.VISIBLE : View.GONE);
        List<Memory> memories = viewModel.getVisitorMemories().getValue();
        if (memories == null) memories = Collections.emptyList();
        boolean expanded = isAdmin() && viewModel.visitorsExpanded;

        binding.visitorCount.setText(getString(R.string.settings_visitor_count, memories.size()));
        binding.visitorArrow.setRotation(expanded ? 90 : 0);
        binding.visitorMemories.setVisibility(expanded ? View.VISIBLE : View.GONE);
        binding.visitorEmpty.setVisibility(expanded && memories.isEmpty() ? View.VISIBLE : View.GONE);
        binding.visitorMemories.removeAllViews();
        if (!expanded) return;
        Playback.State now = Playback.get().getState().getValue();
        List<Memory> queue = memories;
        for (Memory m : memories) {
            ItemVisitorMemoryBinding item = ItemVisitorMemoryBinding.inflate(
                    getLayoutInflater(), binding.visitorMemories, true);
            item.nameText.setText(m.getAuthorNickname());
            item.infoText.setText(getString(R.string.settings_visitor_info, m.getExhibitTitle(),
                    Formats.date(m.getCreatedAt()), Formats.duration(m.getDurationMs())));
            item.playIcon.setImageResource(now != null && now.isPlaying(m)
                    ? R.drawable.ic_pause : R.drawable.ic_play);
            item.playArea.setOnClickListener(v -> Playback.get().play(queue, m));
            item.deleteButton.setContentDescription(
                    getString(R.string.settings_visitor_delete, m.getAuthorNickname()));
            item.deleteButton.setOnClickListener(v -> confirm(R.string.settings_visitor_delete_title,
                    getString(R.string.settings_visitor_delete_body, m.getAuthorNickname()),
                    R.string.delete, () -> viewModel.deleteMemory(m)));
        }
    }

    /** 내 추억을 남길지 지울지 고르고 나간다. */
    private void confirmLeave() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings_leave_title)
                .setMessage(R.string.settings_leave_body)
                .setPositiveButton(R.string.settings_leave_keep, (dialog, which) -> viewModel.leave(false))
                .setNegativeButton(R.string.settings_leave_delete, (dialog, which) -> viewModel.leave(true))
                .setNeutralButton(R.string.cancel, null)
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

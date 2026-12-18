package com.scsa.docent.ui.hall;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import androidx.core.graphics.ColorUtils;
import com.scsa.docent.ui.common.HallColors;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.scsa.docent.R;
import com.scsa.docent.ui.common.LoadFeedback;
import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.data.model.Member;
import com.scsa.docent.databinding.FragmentHallBinding;
import com.scsa.docent.ui.common.CoachMarks;
import com.scsa.docent.ui.common.MeViewModel;
import com.scsa.docent.ui.common.GuideSample;
import com.scsa.docent.util.ImageUtil;

import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

/** 전시관의 전시품 목록 */
public class HallFragment extends Fragment {
    private FragmentHallBinding binding;
    private HallViewModel viewModel;
    private NavController nav;
    private ExhibitAdapter exhibitAdapter;
    private String hallId;
    private MeViewModel me;

    public HallFragment() {
        super(R.layout.fragment_hall);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        binding = FragmentHallBinding.bind(view);
        nav = NavHostFragment.findNavController(this);
        viewModel = new ViewModelProvider(this).get(HallViewModel.class);
        hallId = requireArguments().getString("hallId");

        exhibitAdapter = new ExhibitAdapter(this::openExhibit, this::linkTag);
        binding.exhibitList.setAdapter(exhibitAdapter);
        binding.refreshLayout.setColorSchemeResources(R.color.muk);
        binding.refreshLayout.setProgressBackgroundColorSchemeResource(R.color.hanji_light);
        binding.refreshLayout.setEnabled(!GuideSample.is(hallId));
        binding.refreshLayout.setOnRefreshListener(() -> viewModel.load(hallId));
        viewModel.getLoading().observe(getViewLifecycleOwner(), loading -> {
            if (!loading) binding.refreshLayout.setRefreshing(false);
        });

        binding.backButton.setOnClickListener(v -> nav.popBackStack());
        binding.settingsButton.setOnClickListener(v -> openWithHall(R.id.hallSettingsFragment));
        binding.memberRow.setOnClickListener(v -> openWithHall(R.id.hallMembersFragment));
        binding.inviteButton.setOnClickListener(v -> showInvite(false));
        me = new ViewModelProvider(requireActivity()).get(MeViewModel.class);
        me.getMe().observe(getViewLifecycleOwner(), user -> showMembers(viewModel.getMembers().getValue()));
        if (!GuideSample.is(hallId)) me.loadIfNeeded();
        viewModel.getMembers().observe(getViewLifecycleOwner(), this::showMembers);
        binding.addButton.setOnClickListener(v -> openWithHall(R.id.exhibitRegisterFragment));

        viewModel.getHall().observe(getViewLifecycleOwner(), this::showHall);
        viewModel.getExhibits().observe(getViewLifecycleOwner(), exhibits -> {
            exhibitAdapter.submit(exhibits);
            showMessage(exhibits.isEmpty() ? getString(R.string.hall_exhibits_empty) : null);
        });
        LoadFeedback.observe(this, viewModel.getError(), () -> viewModel.load(hallId));
        if (GuideSample.is(hallId)) {
            CoachMarks.continueTour(this, CoachMarks.Screen.HALL, guideTargets());
        }
    }

    /** 전시품이나 추억을 남기고 돌아왔을 수 있어 다시 불러온다. */
    @Override
    public void onStart() {
        super.onStart();
        viewModel.load(hallId);
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    /** 사용 가이드에서 차례로 밝힐 버튼들 */
    private List<Supplier<View>> guideTargets() {
        return Arrays.asList(
                () -> binding.exhibitList.getChildAt(0),
                () -> binding.memberRow,
                () -> binding.settingsButton,
                () -> binding.addButton);
    }

    private void showHall(Hall hall) {
        int color = requireContext().getColor(HallColors.color(HallColors.selected(requireContext(), hall)));
        float density = getResources().getDisplayMetrics().density;
        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setSize(Math.round(10 * density), Math.round(10 * density));
        dot.setColor(color);
        binding.nameText.setCompoundDrawablesRelativeWithIntrinsicBounds(dot, null, null, null);
        GradientDrawable badge = new GradientDrawable();
        badge.setCornerRadius(20 * density);
        badge.setColor(ColorUtils.blendARGB(requireContext().getColor(R.color.hanji_light), color, 0.38f));
        binding.tagText.setBackground(badge);
        binding.tagText.setText(getString(R.string.hall_tag, hall.getMemberCount()));
        binding.memberRow.setContentDescription(getString(R.string.members_title) + ", " + binding.tagText.getText());
        binding.nameText.setText(hall.getName());
        binding.settingsButton.setVisibility(View.VISIBLE);
        boolean canInvite = !GuideSample.is(hallId) && hall.isAdmin()
                && hall.getInviteCode() != null && !hall.getInviteCode().isEmpty();
        binding.inviteButton.setVisibility(canInvite ? View.VISIBLE : View.GONE);
        if (canInvite && !getChildFragmentManager().isStateSaved() && viewModel.takeInviteRequest()) {
            showInvite(true);
        }
    }

    private void showInvite(boolean created) {
        if (getChildFragmentManager().isStateSaved()
                || getChildFragmentManager().findFragmentByTag("hallInvite") != null) return;
        HallInviteSheet.create(created).show(getChildFragmentManager(), "hallInvite");
    }

    private void showMembers(List<Member> members) {
        if (members == null) return;
        LinearLayout stack = binding.avatars;
        stack.removeAllViews();
        float density = getResources().getDisplayMetrics().density;
        int size = Math.round(32 * density);
        int shown = Math.min(3, members.size());
        for (int i = 0; i < shown; i++) {
            Member member = members.get(i);
            ImageView avatar = new ImageView(requireContext());
            ImageUtil.loadAvatar(avatar, me.memberPhoto(member));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
            if (i > 0) params.setMarginStart(-Math.round(7 * density));
            stack.addView(avatar, params);
        }
    }

    private void showMessage(@Nullable String message) {
        binding.loading.setVisibility(View.GONE);
        boolean empty = binding.getRoot().getContext().getString(R.string.hall_exhibits_empty).equals(message);
        binding.messageText.setCompoundDrawablesWithIntrinsicBounds(
                0, empty ? R.drawable.ic_empty_frame : 0, 0, 0);
        binding.messageText.setText(message);
        binding.messageText.setVisibility(message == null ? View.GONE : View.VISIBLE);
    }

    private void openExhibit(Exhibit exhibit) {
        Bundle args = new Bundle();
        args.putString("exhibitId", exhibit.getId());
        nav.navigate(exhibit.isLocked() ? R.id.capsuleFragment : R.id.exhibitFragment, args);
    }

    /** "나중에 연결하기"로 미룬 태그를 전시품을 길게 눌러 연결한다. */
    private void linkTag(Exhibit exhibit) {
        Bundle args = new Bundle();
        args.putString("exhibitId", exhibit.getId());
        nav.navigate(R.id.nfcWriteFragment, args);
    }

    private void openWithHall(int destination) {
        Bundle args = new Bundle();
        args.putString("hallId", hallId);
        Hall hall = viewModel.getHall().getValue();
        if (destination == R.id.exhibitRegisterFragment && hall != null) {
            args.putString("hallColor", hall.getColor());
        }
        nav.navigate(destination, args);
    }
}

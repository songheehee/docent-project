package com.scsa.docent.ui.hall;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.scsa.docent.R;
import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.data.model.Member;
import com.scsa.docent.ui.common.Formats;
import com.scsa.docent.util.ImageUtil;
import com.scsa.docent.databinding.FragmentHallBinding;
import com.scsa.docent.ui.common.CoachMarks;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** 전시관의 전시품 목록 */
public class HallFragment extends Fragment {
    private FragmentHallBinding binding;
    private HallViewModel viewModel;
    private NavController nav;
    private ExhibitAdapter exhibitAdapter;
    private String hallId;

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

        binding.backButton.setOnClickListener(v -> nav.popBackStack());
        binding.settingsButton.setOnClickListener(v -> openWithHall(R.id.hallSettingsFragment));
        binding.memberRow.setOnClickListener(v -> openWithHall(R.id.hallMembersFragment));
        viewModel.getMembers().observe(getViewLifecycleOwner(), this::showMembers);
        binding.addButton.setOnClickListener(v -> openWithHall(R.id.exhibitRegisterFragment));

        viewModel.getHall().observe(getViewLifecycleOwner(), this::showHall);
        viewModel.getExhibits().observe(getViewLifecycleOwner(), exhibits -> {
            exhibitAdapter.submit(exhibits);
            showMessage(exhibits.isEmpty() ? getString(R.string.hall_exhibits_empty) : null);
            CoachMarks.showOnce(this, CoachMarks.HALL, guide());
            CoachMarks.showOnce(this, CoachMarks.HALL_EXHIBIT, exhibitGuide());
        });
        viewModel.getError().observe(getViewLifecycleOwner(), this::showMessage);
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

    /** 처음 온 사람에게 밝혀서 알려 줄 버튼들 */
    private List<CoachMarks.Step> guide() {
        return Arrays.asList(
                new CoachMarks.Step(() -> binding.addButton,
                        R.string.guide_hall_add_title, R.string.guide_hall_add_body),
                new CoachMarks.Step(() -> binding.memberRow,
                        R.string.guide_hall_members_title, R.string.guide_hall_members_body),
                new CoachMarks.Step(() -> binding.settingsButton,
                        R.string.guide_hall_settings_title, R.string.guide_hall_settings_body));
    }

    private List<CoachMarks.Step> exhibitGuide() {
        return Collections.singletonList(
                new CoachMarks.Step(() -> binding.exhibitList.getChildAt(0),
                        R.string.guide_hall_exhibit_title, R.string.guide_hall_exhibit_body));
    }

    private void showHall(Hall hall) {
        binding.tagText.setText(getString(R.string.hall_tag, hall.getMemberCount()));
        binding.memberRow.setContentDescription(getString(R.string.members_title) + ", " + binding.tagText.getText());
        binding.nameText.setText(hall.getName());
        binding.settingsButton.setVisibility(View.VISIBLE);
    }

    private void showMembers(List<Member> members) {
        LinearLayout stack = binding.avatars;
        stack.removeAllViews();
        float density = getResources().getDisplayMetrics().density;
        int size = Math.round(32 * density);
        int shown = Math.min(3, members.size());
        for (int i = 0; i < shown; i++) {
            Member member = members.get(i);
            View avatar;
            if (member.getPhotoUrl() != null && !member.getPhotoUrl().isEmpty()) {
                ImageView photo = new ImageView(requireContext());
                ImageUtil.loadAvatar(photo, member.getPhotoUrl());
                avatar = photo;
            } else {
                TextView initial = new TextView(requireContext());
                initial.setText(Formats.initial(member.getNickname()));
                initial.setTextAppearance(R.style.Text_Remuse_Label);
                initial.setGravity(android.view.Gravity.CENTER);
                initial.setBackgroundResource(R.drawable.bg_avatar);
                initial.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                        requireContext().getColor(i % 2 == 0 ? R.color.card_ssuk : R.color.card_daechu)));
                avatar = initial;
            }
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
            if (i > 0) params.setMarginStart(-Math.round(7 * density));
            stack.addView(avatar, params);
        }
    }

    private void showMessage(@Nullable String message) {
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

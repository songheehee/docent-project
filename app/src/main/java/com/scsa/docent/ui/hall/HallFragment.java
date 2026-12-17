package com.scsa.docent.ui.hall;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.scsa.docent.R;
import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.databinding.FragmentHallBinding;
import com.scsa.docent.ui.common.CoachMarks;
import com.scsa.docent.ui.common.GuideSample;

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
        binding.addButton.setOnClickListener(v -> openWithHall(R.id.exhibitRegisterFragment));

        viewModel.getHall().observe(getViewLifecycleOwner(), this::showHall);
        viewModel.getExhibits().observe(getViewLifecycleOwner(), exhibits -> {
            exhibitAdapter.submit(exhibits);
            showMessage(exhibits.isEmpty() ? getString(R.string.hall_exhibits_empty) : null);
        });
        viewModel.getError().observe(getViewLifecycleOwner(), this::showMessage);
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
                () -> binding.settingsButton,
                () -> binding.addButton);
    }

    private void showHall(Hall hall) {
        binding.tagText.setText(getString(R.string.hall_tag, hall.getMemberCount()));
        binding.tagText.setVisibility(View.VISIBLE);
        binding.nameText.setText(hall.getName());
        binding.settingsButton.setVisibility(View.VISIBLE);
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
        nav.navigate(destination, args);
    }
}

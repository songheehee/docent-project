package com.scsa.docent.ui.home;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.scsa.docent.MainActivity;
import com.scsa.docent.R;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.databinding.FragmentHomeBinding;
import com.scsa.docent.ui.common.CoachMarks;
import com.scsa.docent.ui.common.Formats;

import java.util.Arrays;
import java.util.List;

/** 3. 홈. 내가 참여한 전시관 목록. */
public class HomeFragment extends Fragment {
    private HomeViewModel viewModel;

    public HomeFragment() {
        super(R.layout.fragment_home);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        FragmentHomeBinding binding = FragmentHomeBinding.bind(view);
        NavController nav = NavHostFragment.findNavController(this);
        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);

        HallAdapter adapter = new HallAdapter(hall -> openHall(nav, hall));
        binding.hallList.setAdapter(adapter);
        binding.createHallButton.setOnClickListener(v -> nav.navigate(R.id.createHallFragment));
        binding.joinHallButton.setOnClickListener(v -> nav.navigate(R.id.joinHallFragment));
        binding.myButton.setOnClickListener(v -> ((MainActivity) requireActivity()).openMyTab());
        binding.nfcButton.setOnClickListener(v -> nav.navigate(R.id.nfcReadFragment));

        viewModel.getUser().observe(getViewLifecycleOwner(), user ->
                binding.greetingText.setText(getString(R.string.home_greeting, Formats.displayName(user))));
        viewModel.getError().observe(getViewLifecycleOwner(), message ->
                showMessage(binding, message));
        viewModel.getHalls().observe(getViewLifecycleOwner(), halls -> {
            adapter.submit(halls);
            showMessage(binding, halls.isEmpty() ? getString(R.string.home_empty) : null);
            CoachMarks.showOnce(this, CoachMarks.HOME, guide(binding));
        });
    }

    /** 다른 화면에서 전시관이나 호칭이 바뀌었을 수 있어 돌아올 때마다 다시 불러온다. */
    @Override
    public void onStart() {
        super.onStart();
        viewModel.load();
    }

    /** 처음 온 사람에게 밝혀서 알려 줄 버튼들 */
    private List<CoachMarks.Step> guide(FragmentHomeBinding binding) {
        return Arrays.asList(
                new CoachMarks.Step(null,
                        R.string.guide_home_welcome_title, R.string.guide_home_welcome_body),
                new CoachMarks.Step(() -> binding.createHallButton,
                        R.string.guide_home_create_title, R.string.guide_home_create_body),
                new CoachMarks.Step(() -> binding.joinHallButton,
                        R.string.guide_home_join_title, R.string.guide_home_join_body),
                new CoachMarks.Step(() -> binding.nfcButton,
                        R.string.guide_home_nfc_title, R.string.guide_home_nfc_body),
                new CoachMarks.Step(() -> requireActivity().findViewById(R.id.bottom_nav)
                        .findViewById(R.id.galleryFragment),
                        R.string.guide_home_gallery_title, R.string.guide_home_gallery_body),
                new CoachMarks.Step(() -> binding.myButton,
                        R.string.guide_home_my_title, R.string.guide_home_my_body));
    }

    private static void showMessage(FragmentHomeBinding binding, @Nullable String message) {
        binding.messageText.setText(message);
        binding.messageText.setVisibility(message == null ? View.GONE : View.VISIBLE);
    }

    private static void openHall(NavController nav, Hall hall) {
        Bundle args = new Bundle();
        args.putString("hallId", hall.getId());
        nav.navigate(R.id.hallFragment, args);
    }
}

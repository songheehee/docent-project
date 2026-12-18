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
import com.scsa.docent.ui.common.LoadFeedback;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.util.ImageUtil;
import com.scsa.docent.databinding.FragmentHomeBinding;
import com.scsa.docent.ui.common.CoachMarks;
import com.scsa.docent.ui.common.Formats;

import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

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

        viewModel.getUser().observe(getViewLifecycleOwner(), user -> {
            binding.greetingText.setText(getString(R.string.home_greeting, Formats.displayName(user)));
            String url = user.getPhotoUrl();
            boolean hasPhoto = url != null && !url.isEmpty();
            binding.profileImage.setVisibility(hasPhoto ? View.VISIBLE : View.GONE);
            ImageUtil.loadAvatar(binding.profileImage, hasPhoto ? url : null);
        });
        LoadFeedback.observe(this, viewModel.getError(), viewModel::load);
        viewModel.getHalls().observe(getViewLifecycleOwner(), halls -> {
            binding.hallsTitle.setVisibility(halls.isEmpty() ? View.GONE : View.VISIBLE);
            adapter.submit(halls);
            LoadFeedback.showEmpty(binding.loading, binding.messageText, R.string.home_empty, halls.isEmpty());
            CoachMarks.startOnce(this, guideTargets(binding));
        });
    }

    /** 다른 화면에서 전시관이나 호칭이 바뀌었을 수 있어 돌아올 때마다 다시 불러온다. */
    @Override
    public void onStart() {
        super.onStart();
        viewModel.load();
    }

    /** 사용 가이드에서 차례로 밝힐 버튼들 */
    private List<Supplier<View>> guideTargets(FragmentHomeBinding binding) {
        return Arrays.asList(null,
                () -> binding.createHallButton,
                () -> binding.joinHallButton,
                () -> binding.nfcButton,
                () -> requireActivity().findViewById(R.id.bottom_nav).findViewById(R.id.galleryFragment),
                () -> binding.myButton);
    }

    private static void openHall(NavController nav, Hall hall) {
        Bundle args = new Bundle();
        args.putString("hallId", hall.getId());
        nav.navigate(R.id.hallFragment, args);
    }
}

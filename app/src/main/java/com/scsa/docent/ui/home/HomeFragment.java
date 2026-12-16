package com.scsa.docent.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.scsa.docent.R;
import com.scsa.docent.databinding.FragmentHomeBinding;
import com.scsa.docent.ui.common.MeViewModel;
import com.scsa.docent.util.UiUtil;

/** 3 홈. 전시관 열기·초대 코드 참여는 ③, NFC 는 ⑤, 전시관 목록은 ③·⑩ 단계에서 연결한다 */
public class HomeFragment extends Fragment {

    private FragmentHomeBinding binding;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        MeViewModel meViewModel = new ViewModelProvider(requireActivity()).get(MeViewModel.class);
        meViewModel.getMe().observe(getViewLifecycleOwner(), me -> {
            binding.textGreeting.setText(me == null ? "" : getString(R.string.home_greeting, me.getNickname()));
        });
        meViewModel.loadIfNeeded();

        View.OnClickListener comingSoon = v -> UiUtil.toast(requireContext(), R.string.coming_soon);
        binding.buttonCreateHall.setOnClickListener(comingSoon);
        binding.buttonJoinHall.setOnClickListener(comingSoon);
        binding.buttonNfc.setOnClickListener(comingSoon);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

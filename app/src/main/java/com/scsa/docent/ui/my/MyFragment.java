package com.scsa.docent.ui.my;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.scsa.docent.MainActivity;
import com.scsa.docent.R;
import com.scsa.docent.databinding.FragmentMyBinding;
import com.scsa.docent.ui.common.CoachMarks;
import com.scsa.docent.ui.common.Formats;
import com.scsa.docent.ui.common.MeViewModel;
import com.scsa.docent.util.ImageUtil;

/** 19 마이 */
public class MyFragment extends Fragment {

    private FragmentMyBinding binding;
    private MeViewModel meViewModel;
    private MyHallsViewModel hallsViewModel;
    private MyMemoriesViewModel memoriesViewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentMyBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        meViewModel = new ViewModelProvider(requireActivity()).get(MeViewModel.class);
        meViewModel.getMe().observe(getViewLifecycleOwner(), me -> {
            if (me == null) return;
            binding.textName.setText(Formats.displayName(me));
            ImageUtil.loadAvatar(binding.imageAvatar, me.getPhotoUrl());
        });
        meViewModel.refresh();

        binding.cardProfile.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_my_to_nickname));

        ViewModelProvider models = new ViewModelProvider(this);
        hallsViewModel = models.get(MyHallsViewModel.class);
        memoriesViewModel = models.get(MyMemoriesViewModel.class);
        hallsViewModel.getHalls().observe(getViewLifecycleOwner(), halls ->
                binding.rowHalls.setText(getString(R.string.my_halls_count, halls.size())));
        memoriesViewModel.getMemories().observe(getViewLifecycleOwner(), memories ->
                binding.rowMemories.setText(getString(R.string.my_memories_count, memories.size())));
        openOnClick(binding.rowHalls, R.id.myHallsFragment);
        openOnClick(binding.rowMemories, R.id.myMemoriesFragment);
        openOnClick(binding.rowSettings, R.id.settingsFragment);
        // 안내는 홈에서 시작한다
        binding.rowGuide.setOnClickListener(v -> {
            CoachMarks.reset();
            ((MainActivity) requireActivity()).openHomeTab();
        });
        openOnClick(binding.rowSupport, R.id.supportFragment);

        binding.buttonLogout.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                .setMessage(R.string.my_logout_confirm)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.my_logout, (d, w) -> ((MainActivity) requireActivity()).goToLogin())
                .show());
    }

    private void openOnClick(View row, int destination) {
        row.setOnClickListener(v -> NavHostFragment.findNavController(this).navigate(destination));
    }

    /** 다른 화면에서 개수가 바뀌었을 수 있어 돌아올 때마다 다시 불러온다. */
    @Override
    public void onStart() {
        super.onStart();
        hallsViewModel.load();
        memoriesViewModel.load();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

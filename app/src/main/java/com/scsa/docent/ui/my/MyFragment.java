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
import com.scsa.docent.ui.common.LoadFeedback;
import com.scsa.docent.databinding.FragmentMyBinding;
import com.scsa.docent.ui.common.CoachMarks;
import com.scsa.docent.ui.common.Formats;
import com.scsa.docent.ui.common.MeViewModel;
import com.scsa.docent.ui.gallery.GalleryViewModel;
import com.scsa.docent.util.ImageUtil;

/** 19 마이 */
public class MyFragment extends Fragment {

    private FragmentMyBinding binding;
    private MeViewModel meViewModel;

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
        MyMemoriesViewModel memories = models.get(MyMemoriesViewModel.class);
        GalleryViewModel gallery = models.get(GalleryViewModel.class);
        memories.getMemories().observe(getViewLifecycleOwner(), list ->
                binding.memoriesCount.setText(String.valueOf(list.size())));
        gallery.getContent().observe(getViewLifecycleOwner(), content ->
                binding.capsulesCount.setText(String.valueOf(content.myCapsules().size())));
        Runnable refresh = () -> {
            memories.load();
            gallery.load();
        };
        LoadFeedback.observe(this, memories.getLoadError(), refresh);
        LoadFeedback.observe(this, gallery.getError(), refresh);
        memories.load();
        gallery.load();

        openOnClick(binding.rowCapsules, R.id.myCapsulesFragment);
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

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

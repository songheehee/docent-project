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
import com.scsa.docent.ui.common.MeViewModel;
import com.scsa.docent.util.ImageUtil;
import com.scsa.docent.util.UiUtil;

/** 19 마이. 내 전시관·녹음한 추억·설정은 뒤 단계에서 연결한다 */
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
            binding.textNickname.setText(me.getNickname());
            boolean hasName = me.getName() != null && !me.getName().isEmpty();
            binding.textName.setText(hasName ? me.getName() : "");
            binding.textName.setVisibility(hasName ? View.VISIBLE : View.GONE);
            ImageUtil.loadAvatar(binding.imageAvatar, me.getPhotoUrl());
        });
        meViewModel.refresh();

        binding.cardProfile.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_my_to_nickname));

        View.OnClickListener comingSoon = v -> UiUtil.toast(requireContext(), R.string.coming_soon);
        binding.rowHalls.setOnClickListener(comingSoon);
        binding.rowMemories.setOnClickListener(comingSoon);
        binding.rowSettings.setOnClickListener(comingSoon);
        binding.rowSupport.setOnClickListener(comingSoon);

        binding.buttonLogout.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                .setMessage(R.string.my_logout_confirm)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.my_logout, (d, w) -> ((MainActivity) requireActivity()).goToLogin())
                .show());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

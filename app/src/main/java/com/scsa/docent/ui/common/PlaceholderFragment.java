package com.scsa.docent.ui.common;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.scsa.docent.R;
import com.scsa.docent.databinding.FragmentPlaceholderBinding;

/** 아직 만들지 않은 화면의 자리. 내비게이션 그래프의 label 을 제목으로 보여준다. */
public class PlaceholderFragment extends Fragment {

    public PlaceholderFragment() {
        super(R.layout.fragment_placeholder);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        FragmentPlaceholderBinding binding = FragmentPlaceholderBinding.bind(view);
        NavController nav = NavHostFragment.findNavController(this);
        if (nav.getCurrentDestination() != null) {
            binding.titleText.setText(nav.getCurrentDestination().getLabel());
        }
        binding.backButton.setOnClickListener(v -> nav.popBackStack());
    }
}

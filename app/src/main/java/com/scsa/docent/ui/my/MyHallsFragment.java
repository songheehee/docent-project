package com.scsa.docent.ui.my;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.scsa.docent.R;
import com.scsa.docent.databinding.FragmentMyListBinding;
import com.scsa.docent.ui.home.HallAdapter;

/** 마이 → 내 전시관. */
public class MyHallsFragment extends Fragment {
    private MyHallsViewModel viewModel;

    public MyHallsFragment() {
        super(R.layout.fragment_my_list);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        FragmentMyListBinding binding = FragmentMyListBinding.bind(view);
        NavController nav = NavHostFragment.findNavController(this);
        viewModel = new ViewModelProvider(this).get(MyHallsViewModel.class);

        binding.titleText.setText(R.string.my_halls);
        binding.backButton.setOnClickListener(v -> nav.popBackStack());
        HallAdapter adapter = new HallAdapter(hall -> {
            Bundle args = new Bundle();
            args.putString("hallId", hall.getId());
            nav.navigate(R.id.hallFragment, args);
        });
        binding.list.setAdapter(adapter);

        viewModel.getError().observe(getViewLifecycleOwner(), message -> showMessage(binding, message));
        viewModel.getHalls().observe(getViewLifecycleOwner(), halls -> {
            adapter.submit(halls);
            showMessage(binding, halls.isEmpty() ? getString(R.string.my_halls_empty) : null);
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        viewModel.load();
    }

    private static void showMessage(FragmentMyListBinding binding, @Nullable String message) {
        binding.messageText.setText(message);
        binding.messageText.setVisibility(message == null ? View.GONE : View.VISIBLE);
    }
}

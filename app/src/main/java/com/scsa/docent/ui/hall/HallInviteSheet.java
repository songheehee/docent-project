package com.scsa.docent.ui.hall;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.scsa.docent.R;
import com.scsa.docent.databinding.SheetHallInviteBinding;

public class HallInviteSheet extends BottomSheetDialogFragment {
    static HallInviteSheet create(boolean created) {
        HallInviteSheet sheet = new HallInviteSheet();
        Bundle args = new Bundle();
        args.putBoolean("created", created);
        sheet.setArguments(args);
        return sheet;
    }

    @NonNull
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_hall_invite, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SheetHallInviteBinding binding = SheetHallInviteBinding.bind(view);
        boolean created = requireArguments().getBoolean("created");
        binding.inviteTitle.setText(created ? R.string.hall_created_title : R.string.hall_invite_title);
        binding.dismissButton.setText(created ? R.string.hall_invite_later : R.string.close);
        binding.dismissButton.setOnClickListener(v -> dismiss());

        HallViewModel model = new ViewModelProvider(requireParentFragment()).get(HallViewModel.class);
        if (savedInstanceState == null) model.clearInviteError();
        if (created) binding.inviteCard.redoButton.setVisibility(View.GONE);
        HallInviteCard.bind(binding.inviteCard, getViewLifecycleOwner(), model);
        model.getHall().observe(getViewLifecycleOwner(), hall -> {
            if (hall != null && (!hall.isAdmin() || hall.getInviteCode() == null)) dismiss();
        });
    }
}

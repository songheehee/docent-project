package com.scsa.docent.ui.nfc;

import android.content.Intent;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.scsa.docent.MainActivity;
import com.scsa.docent.R;
import com.scsa.docent.databinding.FragmentNfcReadBinding;
import com.scsa.docent.nfc.NfcTags;
import com.scsa.docent.nfc.TagNavigation;

/** 12. NFC 읽기. 태그를 기다리거나, 이미 읽은 태그의 전시품을 확인해 알맞은 화면으로 보낸다. */
public class NfcReadFragment extends Fragment {
    private FragmentNfcReadBinding binding;
    private NfcReadViewModel viewModel;

    public NfcReadFragment() {
        super(R.layout.fragment_nfc_read);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        binding = FragmentNfcReadBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(NfcReadViewModel.class);
        NavController nav = NavHostFragment.findNavController(this);

        binding.closeButton.setOnClickListener(v -> nav.popBackStack());
        binding.turnOnButton.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_NFC_SETTINGS)));
        viewModel.getEntry().observe(getViewLifecycleOwner(),
                entry -> TagNavigation.openEntry(nav, entry));
        viewModel.getError().observe(getViewLifecycleOwner(), this::showMessage);

        String exhibitId = getArguments() == null ? null : getArguments().getString("exhibitId");
        if (exhibitId != null && savedInstanceState == null) viewModel.load(exhibitId);
    }

    @Override
    public void onResume() {
        super.onResume();
        ((MainActivity) requireActivity()).setTagHandler(this::onTag);
        NfcAdapter adapter = NfcAdapter.getDefaultAdapter(requireContext());
        boolean off = adapter != null && !adapter.isEnabled();
        binding.turnOnButton.setVisibility(off ? View.VISIBLE : View.GONE);
        if (adapter == null) showMessage(getString(R.string.nfc_none));
        else if (off) showMessage(getString(R.string.nfc_off));
        else showMessage(viewModel.getError().getValue());
    }

    @Override
    public void onPause() {
        ((MainActivity) requireActivity()).setTagHandler(null);
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    private void onTag(Tag tag) {
        String exhibitId = NfcTags.readExhibitId(tag);
        requireActivity().runOnUiThread(() -> {
            if (binding == null) return;
            if (exhibitId == null) viewModel.showError(getString(R.string.nfc_read_unknown));
            else viewModel.load(exhibitId);
        });
    }

    private void showMessage(@Nullable String message) {
        binding.messageText.setText(message);
        binding.messageText.setVisibility(message == null ? View.GONE : View.VISIBLE);
    }
}

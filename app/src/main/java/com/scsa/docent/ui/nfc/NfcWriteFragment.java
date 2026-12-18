package com.scsa.docent.ui.nfc;

import android.content.Intent;
import android.nfc.NfcAdapter;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.scsa.docent.MainActivity;
import com.scsa.docent.R;
import com.scsa.docent.databinding.FragmentNfcWriteBinding;
import com.scsa.docent.nfc.NfcTags;

/** 11. NFC 쓰기. 전시품을 빈 태그에 연결한다. */
public class NfcWriteFragment extends Fragment {
    private FragmentNfcWriteBinding binding;
    private NfcWriteViewModel viewModel;
    private String title = "";

    public NfcWriteFragment() {
        super(R.layout.fragment_nfc_write);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        binding = FragmentNfcWriteBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(NfcWriteViewModel.class);
        NavController nav = NavHostFragment.findNavController(this);

        binding.closeButton.setOnClickListener(v -> nav.popBackStack());
        // 길게 누르기는 눈에 띄지 않아서 나중에 어디서 연결하는지 알려 준다
        binding.laterButton.setOnClickListener(v -> {
            Toast.makeText(requireContext(), R.string.nfc_write_later_hint, Toast.LENGTH_LONG).show();
            nav.popBackStack();
        });
        viewModel.getExhibit().observe(getViewLifecycleOwner(), exhibit -> title = exhibit.getTitle());
        viewModel.getError().observe(getViewLifecycleOwner(), this::showMessage);
        viewModel.getResult().observe(getViewLifecycleOwner(), this::showResult);
        viewModel.load(requireArguments().getString("exhibitId"));
    }

    @Override
    public void onResume() {
        super.onResume();
        ((MainActivity) requireActivity()).setTagHandler(viewModel::write);
        if (viewModel.getResult().getValue() == NfcTags.WriteResult.DONE) return;
        NfcAdapter adapter = NfcAdapter.getDefaultAdapter(requireContext());
        boolean off = adapter != null && !adapter.isEnabled();
        binding.mainButton.setVisibility(off ? View.VISIBLE : View.GONE);
        if (off) {
            binding.mainButton.setText(R.string.nfc_turn_on);
            binding.mainButton.setOnClickListener(v ->
                    startActivity(new Intent(Settings.ACTION_NFC_SETTINGS)));
        }
        showMessage(adapter == null ? getString(R.string.nfc_none)
                : off ? getString(R.string.nfc_off) : viewModel.getError().getValue());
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

    private void showResult(@Nullable NfcTags.WriteResult result) {
        if (result == null) return;
        switch (result) {
            case DONE -> showDone();
            case LINKED_TO_OTHER -> confirmOverwrite();
            case READ_ONLY -> showMessage(R.string.nfc_error_read_only);
            case TOO_SMALL -> showMessage(R.string.nfc_error_too_small);
            case UNSUPPORTED -> showMessage(R.string.nfc_error_unsupported);
            case LOST -> showMessage(R.string.nfc_error_lost);
        }
    }

    private void showDone() {
        binding.titleText.setText(R.string.nfc_write_done_title);
        binding.bodyText.setText(getString(R.string.nfc_write_done_body, title));
        binding.bodyText.setVisibility(View.VISIBLE);
        binding.stepsCard.setVisibility(View.GONE);
        binding.tipText.setVisibility(View.GONE);
        binding.laterButton.setVisibility(View.GONE);
        binding.mainButton.setVisibility(View.VISIBLE);
        binding.mainButton.setText(R.string.nfc_write_done);
        binding.mainButton.setOnClickListener(v ->
                NavHostFragment.findNavController(this).popBackStack());
        showMessage((String) null);
    }

    private void confirmOverwrite() {
        viewModel.clearResult();
        showMessage((String) null);
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.nfc_write_overwrite_title)
                .setMessage(getString(R.string.nfc_write_overwrite_body, title))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.nfc_write_overwrite, (dialog, which) -> {
                    viewModel.allowOverwrite();
                    if (binding != null) showMessage(R.string.nfc_write_again);
                })
                .show();
    }

    private void showMessage(@StringRes int message) {
        showMessage(getString(message));
    }

    private void showMessage(@Nullable String message) {
        binding.messageText.setText(message);
        binding.messageText.setVisibility(message == null ? View.GONE : View.VISIBLE);
    }
}

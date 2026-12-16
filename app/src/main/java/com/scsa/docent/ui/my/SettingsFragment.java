package com.scsa.docent.ui.my;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.nfc.NfcAdapter;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.scsa.docent.BuildConfig;
import com.scsa.docent.R;
import com.scsa.docent.databinding.FragmentSettingsBinding;
import com.scsa.docent.util.UiUtil;

/** 마이 → 설정. 앱이 쓰는 휴대폰 기능의 상태를 보여주고 휴대폰 설정을 열어준다. */
public class SettingsFragment extends Fragment {
    private FragmentSettingsBinding binding;

    public SettingsFragment() {
        super(R.layout.fragment_settings);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.bind(view);
        binding.backButton.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());
        binding.micRow.setOnClickListener(v -> open(new Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", requireContext().getPackageName(), null))));
        binding.versionState.setText(BuildConfig.VERSION_NAME);
    }

    /** 휴대폰 설정에서 바꾸고 돌아왔을 수 있다. */
    @Override
    public void onResume() {
        super.onResume();
        boolean mic = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;
        binding.micState.setText(mic ? R.string.app_settings_allowed : R.string.app_settings_denied);

        NfcAdapter nfc = NfcAdapter.getDefaultAdapter(requireContext());
        if (nfc == null) {
            binding.nfcState.setText(R.string.app_settings_unsupported);
        } else {
            binding.nfcState.setText(nfc.isEnabled() ? R.string.app_settings_on : R.string.app_settings_off);
            binding.nfcRow.setOnClickListener(v -> open(new Intent(Settings.ACTION_NFC_SETTINGS)));
        }
    }

    private void open(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            UiUtil.toast(requireContext(), R.string.app_settings_failed);
        }
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}

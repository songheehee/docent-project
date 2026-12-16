package com.scsa.docent.ui.record;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.scsa.docent.R;

/** 녹음 화면들이 함께 쓰는 마이크 권한 요청. 프래그먼트의 필드로 만들어야 한다. */
class MicPermission {
    private final Fragment fragment;
    private final Runnable onGranted;
    private final Runnable onDenied;
    private final ActivityResultLauncher<String> launcher;

    /** @param onDenied 거절했지만 다시 물어볼 수 있을 때. 아니면 설정으로 안내한다. */
    MicPermission(Fragment fragment, Runnable onGranted, Runnable onDenied) {
        this.fragment = fragment;
        this.onGranted = onGranted;
        this.onDenied = onDenied;
        launcher = fragment.registerForActivityResult(
                new ActivityResultContracts.RequestPermission(), this::onResult);
    }

    /** 이미 허용했으면 바로 onGranted 를 부른다. */
    void request() {
        boolean granted = ContextCompat.checkSelfPermission(fragment.requireContext(),
                Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
        if (granted) onGranted.run();
        else launcher.launch(Manifest.permission.RECORD_AUDIO);
    }

    private void onResult(boolean granted) {
        if (granted) onGranted.run();
        else if (fragment.shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO)) onDenied.run();
        else showSettingsDialog();
    }

    /** 다시 묻지 않도록 거절한 상태라 설정에서만 켤 수 있다. */
    private void showSettingsDialog() {
        Context context = fragment.requireContext();
        Uri app = Uri.fromParts("package", context.getPackageName(), null);
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.record_need_permission)
                .setMessage(R.string.record_permission_settings)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.record_open_settings, (dialog, which) ->
                        fragment.startActivity(
                                new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, app)))
                .show();
    }
}

package com.scsa.docent.ui.hall;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.view.View;

import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.LiveData;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.scsa.docent.R;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.databinding.HallInviteCardBinding;
import com.scsa.docent.util.UiUtil;

final class HallInviteCard {
    private HallInviteCard() {}

    static void bind(HallInviteCardBinding card, LifecycleOwner owner, HallViewModel model) {
        Context context = card.getRoot().getContext();
        LiveData<Hall> halls = model.getHall();
        model.getRegenerating().observe(owner, busy -> {
            card.redoButton.setEnabled(!busy);
            card.copyButton.setEnabled(!busy);
            card.shareButton.setEnabled(!busy);
        });
        model.getInviteError().observe(owner, message -> {
            card.errorText.setText(message);
            card.errorText.setVisibility(message == null ? View.GONE : View.VISIBLE);
        });
        card.redoButton.setOnClickListener(v -> new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.settings_redo_title)
                .setMessage(R.string.settings_redo_body)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.settings_redo, (dialog, which) -> model.regenerateCode())
                .show());
        halls.observe(owner, hall -> {
            boolean curator = hall != null && hall.isAdmin();
            card.getRoot().setVisibility(curator ? View.VISIBLE : View.GONE);
            String code = curator ? hall.getInviteCode() : null;
            card.codeText.setText(code != null && code.length() == 6
                    ? code.substring(0, 3) + " " + code.substring(3) : code);
            card.copyButton.setEnabled(code != null && !code.isEmpty());
            card.shareButton.setEnabled(card.copyButton.isEnabled());
        });
        card.copyButton.setOnClickListener(v -> {
            Hall hall = halls.getValue();
            if (hall == null || !hall.isAdmin() || hall.getInviteCode() == null) return;
            ClipboardManager clipboard = context.getSystemService(ClipboardManager.class);
            clipboard.setPrimaryClip(ClipData.newPlainText(
                    context.getString(R.string.settings_code), hall.getInviteCode()));
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                UiUtil.toast(context, R.string.settings_copied);
            }
        });
        card.shareButton.setOnClickListener(v -> {
            Hall hall = halls.getValue();
            if (hall == null || !hall.isAdmin() || hall.getInviteCode() == null) return;
            Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, context.getString(R.string.invite_message,
                            hall.getName(), hall.getInviteCode()));
            context.startActivity(Intent.createChooser(send, context.getString(R.string.share_invite)));
        });
    }
}

package com.scsa.docent.ui.hall;

import android.content.Context;
import android.view.LayoutInflater;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.scsa.docent.R;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.databinding.DialogHallNameBinding;
import com.scsa.docent.util.UiUtil;

import java.util.function.Consumer;

/** 전시관 이름을 바꾸는 창. */
final class HallNameDialog {

    private HallNameDialog() {
    }

    static void show(Context context, Hall hall, Consumer<String> onSave) {
        if (hall == null) return;
        DialogHallNameBinding binding = DialogHallNameBinding.inflate(LayoutInflater.from(context));
        binding.nameInput.setText(hall.getName());

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.settings_info)
                .setView(binding.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.action_save, null)
                .show();
        // 입력이 비어 있으면 창을 닫지 않기 위해 버튼 동작을 직접 정한다
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = UiUtil.text(binding.nameInput);
            if (name.isEmpty()) {
                binding.errorText.setText(R.string.create_need_name);
                return;
            }
            onSave.accept(name);
            dialog.dismiss();
        });
    }
}

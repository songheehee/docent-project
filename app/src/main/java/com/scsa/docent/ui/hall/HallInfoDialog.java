package com.scsa.docent.ui.hall;

import android.content.Context;
import android.view.LayoutInflater;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.scsa.docent.R;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.databinding.DialogHallInfoBinding;
import com.scsa.docent.util.UiUtil;

/** 전시관 이름과 성격을 바꾸는 창. 추천 성격을 누르면 입력칸에 채워진다. */
final class HallInfoDialog {

    interface Listener {
        void onSave(String name, String category);
    }

    private HallInfoDialog() {
    }

    static void show(Context context, Hall hall, Listener listener) {
        if (hall == null) return;
        LayoutInflater inflater = LayoutInflater.from(context);
        DialogHallInfoBinding binding = DialogHallInfoBinding.inflate(inflater);
        binding.nameInput.setText(hall.getName());
        binding.categoryInput.setText(hall.getCategory());
        for (String name : context.getResources().getStringArray(R.array.hall_categories)) {
            TextView chip = (TextView) inflater.inflate(R.layout.item_category, binding.categories, false);
            chip.setText(name);
            chip.setOnClickListener(v -> {
                binding.categoryInput.setText(name);
                binding.categoryInput.setSelection(binding.categoryInput.length());
            });
            binding.categories.addView(chip);
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.settings_info)
                .setView(binding.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.action_save, null)
                .show();
        // 입력이 비어 있으면 창을 닫지 않기 위해 버튼 동작을 직접 정한다
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = UiUtil.text(binding.nameInput);
            String category = UiUtil.text(binding.categoryInput);
            if (name.isEmpty() || category.isEmpty()) {
                binding.errorText.setText(name.isEmpty()
                        ? R.string.create_need_name : R.string.create_need_category);
                return;
            }
            listener.onSave(name, category);
            dialog.dismiss();
        });
    }
}

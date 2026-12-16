package com.scsa.docent.ui.register;

import android.content.Context;
import android.view.LayoutInflater;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.scsa.docent.R;
import com.scsa.docent.databinding.DialogSubjectBinding;
import com.scsa.docent.ui.common.Dates;
import com.scsa.docent.ui.common.Formats;

/** 앱을 쓰지 않는 주인공의 이름과 함께한 기간을 입력받는 창. */
final class SubjectDialog {

    interface Listener {
        /** 기간은 yyyy-MM-dd, 고르지 않았으면 null */
        void onAdd(String name, String periodStart, String periodEnd);
    }

    private final Context context;
    private final DialogSubjectBinding binding;
    private String start;
    private String end;

    private SubjectDialog(Context context) {
        this.context = context;
        binding = DialogSubjectBinding.inflate(LayoutInflater.from(context));
        binding.startButton.setOnClickListener(v -> Dates.pick(context, start, null, date -> {
            start = date;
            binding.startButton.setText(Formats.date(date));
        }));
        binding.endButton.setOnClickListener(v -> Dates.pick(context, end, null, date -> {
            end = date;
            binding.endButton.setText(Formats.date(date));
        }));
    }

    static void show(Context context, Listener listener) {
        SubjectDialog content = new SubjectDialog(context);
        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.subject_add_title)
                .setView(content.binding.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.confirm, null)
                .show();
        // 입력이 잘못되면 창을 닫지 않기 위해 버튼 동작을 직접 정한다
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (content.submit(listener)) dialog.dismiss();
        });
    }

    private boolean submit(Listener listener) {
        String name = binding.nameInput.getText().toString().trim();
        TextView error = binding.errorText;
        if (name.isEmpty()) {
            error.setText(R.string.subject_need_name);
            return false;
        }
        if (start != null && end != null && end.compareTo(start) < 0) {
            error.setText(R.string.subject_bad_period);
            return false;
        }
        listener.onAdd(name, start, end);
        return true;
    }
}

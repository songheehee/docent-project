package com.scsa.docent.ui.common;

import android.view.View;
import android.widget.TextView;

import androidx.annotation.StringRes;

import androidx.fragment.app.Fragment;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.LiveData;

import com.google.android.material.snackbar.Snackbar;
import com.scsa.docent.R;

/** 목록 조회 실패만 재시도한다. 등록이나 삭제 요청은 반복하지 않는다. */
public final class LoadFeedback implements DefaultLifecycleObserver {
    private Snackbar bar;

    public static void observe(Fragment screen, LiveData<String> errors, Runnable retry) {
        LifecycleOwner owner = screen.getViewLifecycleOwner();
        LoadFeedback feedback = new LoadFeedback();
        owner.getLifecycle().addObserver(feedback);
        errors.observe(owner, message -> {
            if (message == null) {
                feedback.dismiss();
                return;
            }
            if (feedback.bar != null && feedback.bar.isShownOrQueued()) return;
            View root = screen.requireView();
            View loading = root.findViewById(R.id.loading);
            if (loading != null) loading.setVisibility(View.GONE);
            Snackbar bar = Snackbar.make(root, message, Snackbar.LENGTH_INDEFINITE)
                    .setBackgroundTint(root.getContext().getColor(R.color.muk))
                    .setTextColor(root.getContext().getColor(R.color.hanji_light))
                    .setActionTextColor(root.getContext().getColor(R.color.gold))
                    .setAction(R.string.retry_load, v -> {
                        if (loading != null) loading.setVisibility(View.VISIBLE);
                        retry.run();
                    });
            View tabs = screen.requireActivity().findViewById(R.id.bottom_nav);
            if (tabs != null && tabs.isShown()) bar.setAnchorView(tabs);
            feedback.bar = bar;
            bar.show();
        });
    }

    /** 불러오기를 마친 목록 화면: 로딩을 숨기고, 비었으면 빈 액자 그림과 안내를 보여 준다. */
    public static void showEmpty(View loading, TextView messageText,
                                 @StringRes int emptyMessage, boolean empty) {
        loading.setVisibility(View.GONE);
        messageText.setCompoundDrawablesWithIntrinsicBounds(
                0, empty ? R.drawable.ic_empty_frame : 0, 0, 0);
        if (empty) messageText.setText(emptyMessage);
        else messageText.setText(null);
        messageText.setVisibility(empty ? View.VISIBLE : View.GONE);
    }

    private void dismiss() {
        if (bar != null) bar.dismiss();
        bar = null;
    }

    @Override public void onDestroy(LifecycleOwner owner) {
        dismiss();
    }
}

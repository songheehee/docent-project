package com.scsa.docent.ui.common;

import android.view.View;

import androidx.activity.OnBackPressedCallback;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.scsa.docent.util.UiUtil;

import java.util.function.BooleanSupplier;

/** 화면 상단의 닫기와 시스템 뒤로 가기에 같은 기준을 적용한다. */
public final class DraftExit {
    private DraftExit() {}

    public static void bind(Fragment screen, View back, BooleanSupplier busy) {
        OnBackPressedCallback callback = new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                if (busy.getAsBoolean()) return;
                UiUtil.hideKeyboard(back);
                NavHostFragment.findNavController(screen).navigateUp();
            }
        };
        screen.requireActivity().getOnBackPressedDispatcher()
                .addCallback(screen.getViewLifecycleOwner(), callback);
        back.setOnClickListener(v -> callback.handleOnBackPressed());
    }
}

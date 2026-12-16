package com.scsa.docent.ui.common;

import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.function.Consumer;

/** 상태바 뒤까지 배경을 채우는 화면에서 쓰는 도우미. */
public final class Screens {
    private Screens() {
    }

    /** 시스템 바가 차지하는 여백을 알려준다. 화면이 붙을 때와 여백이 바뀔 때마다 불린다. */
    public static void onBars(View root, Consumer<Insets> listener) {
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            listener.accept(insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout()));
            return insets;
        });
        root.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(@NonNull View v) {
                ViewCompat.requestApplyInsets(v);
            }

            @Override
            public void onViewDetachedFromWindow(@NonNull View v) {
            }
        });
    }
}

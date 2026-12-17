package com.scsa.docent.ui.common;

import android.content.Context;
import android.content.res.ColorStateList;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;

import com.scsa.docent.R;

import java.util.Arrays;
import java.util.List;

/**
 * 전시관 표지 색. 사진 대신 이 색 위에 전시관 이름 첫 글자를 올린다.
 * 키는 서버(HallService.COLORS)와 같다. 첫 번째가 기본.
 */
public final class HallColors {
    public static final List<String> KEYS =
            Arrays.asList("ssuk", "daechu", "hwangto", "jjok", "jaju", "muk");

    private static final int[] COLORS = {R.color.hall_ssuk, R.color.hall_daechu,
            R.color.hall_hwangto, R.color.hall_jjok, R.color.hall_jaju, R.color.hall_muk};
    private static final int[] NAMES = {R.string.color_ssuk, R.string.color_daechu,
            R.string.color_hwangto, R.string.color_jjok, R.string.color_jaju, R.string.color_muk};

    private HallColors() {
    }

    private static int index(@Nullable String key) {
        int i = KEYS.indexOf(key);
        return i < 0 ? 0 : i;
    }

    @ColorRes
    public static int color(@Nullable String key) {
        return COLORS[index(key)];
    }

    @StringRes
    public static int name(@Nullable String key) {
        return NAMES[index(key)];
    }

    /** 표지 칸을 칠하고 전시관 이름 첫 글자를 쓴다. */
    public static void showCover(TextView cover, @Nullable String key, @Nullable String hallName) {
        Context context = cover.getContext();
        cover.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(context, color(key))));
        String name = hallName == null ? "" : hallName.trim();
        cover.setText(Formats.initial(name));
    }
}

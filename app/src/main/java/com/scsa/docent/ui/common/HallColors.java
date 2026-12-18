package com.scsa.docent.ui.common;

import android.content.Context;
import android.content.res.ColorStateList;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.Nullable;
import androidx.annotation.StyleRes;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;

import com.scsa.docent.R;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.di.ServiceLocator;

import java.util.Arrays;
import java.util.List;

/**
 * 전시관 색상 키를 선택 버튼과 표지에 공통으로 사용한다.
 * 키는 서버(HallService.COLORS)와 같다. 첫 번째가 기본.
 */
public final class HallColors {
    public static final List<String> KEYS =
            Arrays.asList("ssuk", "daechu", "hwangto", "jjok", "jaju", "muk", "apricot", "olive");

    private static final int[] COLORS = {R.color.hall_ssuk, R.color.hall_daechu,
            R.color.hall_hwangto, R.color.hall_jjok, R.color.hall_jaju, R.color.hall_muk,
            R.color.hall_apricot, R.color.hall_olive};
    private static final int[] NAMES = {R.string.color_ssuk, R.string.color_daechu,
            R.string.color_hwangto, R.string.color_jjok, R.string.color_jaju, R.string.color_muk,
            R.string.color_apricot, R.string.color_olive};

    private HallColors() {
    }

    private static int index(@Nullable String key) {
        int i = KEYS.indexOf(key);
        return i < 0 ? 0 : i;
    }

    private static final int[] DATE_THEMES = {
            R.style.ThemeOverlay_Remuse_DatePicker_Ssuk,
            R.style.ThemeOverlay_Remuse_DatePicker_Daechu,
            R.style.ThemeOverlay_Remuse_DatePicker_Hwangto,
            R.style.ThemeOverlay_Remuse_DatePicker_Jjok,
            R.style.ThemeOverlay_Remuse_DatePicker_Jaju,
            R.style.ThemeOverlay_Remuse_DatePicker_Muk,
            R.style.ThemeOverlay_Remuse_DatePicker_Apricot,
            R.style.ThemeOverlay_Remuse_DatePicker_Olive
    };

    @StyleRes
    public static int dateTheme(@Nullable String key) {
        return DATE_THEMES[index(key)];
    }

    @ColorRes
    public static int color(@Nullable String key) {
        return COLORS[index(key)];
    }

    @StringRes
    public static int name(@Nullable String key) {
        return NAMES[index(key)];
    }

    private static String preferenceKey(String hallId) {
        return ServiceLocator.authRepository().getMyUserId() + ":" + hallId;
    }

    public static String selected(Context context, Hall hall) {
        return selected(context, hall.getId(), hall.getColor());
    }

    public static String selected(Context context, String hallId, @Nullable String defaultColor) {
        return context.getSharedPreferences("hall_colors", Context.MODE_PRIVATE)
                .getString(preferenceKey(hallId), defaultColor);
    }

    @Nullable
    public static String overrideColor(Context context, Hall hall) {
        return selected(context, hall.getId(), null);
    }

    public static void select(Context context, Hall hall, @Nullable String key) {
        context.getSharedPreferences("hall_colors", Context.MODE_PRIVATE).edit()
                .putString(preferenceKey(hall.getId()), key).apply();
    }

    public static void showCover(TextView cover, @Nullable String key, @Nullable String name) {
        cover.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(cover.getContext(), color(key))));
        cover.setTextColor(cover.getContext().getColor(R.color.cover_ink));
        cover.setText(Formats.initial(name == null ? "" : name.trim()));
    }
}

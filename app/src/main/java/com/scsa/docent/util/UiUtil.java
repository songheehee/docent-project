package com.scsa.docent.util;

import android.content.Context;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.scsa.docent.R;

/** 화면에서 자주 쓰는 작은 도우미 */
public final class UiUtil {

    private UiUtil() {
    }

    /** 서버가 보낸 문장을 그대로 보여 준다. 없으면 기본 문장 */
    public static String message(Context context, @Nullable Exception e) {
        if (e != null && e.getMessage() != null && !e.getMessage().isEmpty()) return e.getMessage();
        return context.getString(R.string.error_network);
    }

    public static void toast(Context context, CharSequence text) {
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show();
    }

    public static void toast(Context context, int resId) {
        Toast.makeText(context, resId, Toast.LENGTH_SHORT).show();
    }

    public static String text(EditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }

    public static void hideKeyboard(View view) {
        InputMethodManager imm = (InputMethodManager) view.getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
    }
}

package com.scsa.docent.ui.common;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.text.format.DateFormat;

import com.scsa.docent.R;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.function.Consumer;

/** 날짜 고르기 창. */
public final class Dates {
    private Dates() {
    }

    /**
     * @param current 처음 보여줄 날짜(yyyy-MM-dd). null 이면 min 또는 오늘
     * @param min     고를 수 있는 가장 이른 날. 제한이 없으면 null
     * @param onPick  고른 날짜를 yyyy-MM-dd 로 받는다
     */
    public static void pick(Context context, String color, String current, LocalDate min,
                            Consumer<String> onPick) {
        LocalDate start = current != null ? LocalDate.parse(current)
                : min != null ? min : LocalDate.now();
        DatePickerDialog dialog = new DatePickerDialog(context, HallColors.dateTheme(color),
                (view, year, month, day) ->
                        onPick.accept(LocalDate.of(year, month + 1, day).toString()),
                start.getYear(), start.getMonthValue() - 1, start.getDayOfMonth());
        if (min != null) {
            dialog.getDatePicker().setMinDate(
                    min.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
        }
        dialog.show();
        colorButtons(context, dialog);
    }

    /**
     * 시각 고르기 창.
     * @param current 처음 보여줄 시각(HH:mm)
     * @param onPick  고른 시각을 HH:mm 으로 받는다
     */
    public static void pickTime(Context context, String color, String current, Consumer<String> onPick) {
        LocalTime start = LocalTime.parse(current);
        TimePickerDialog dialog = new TimePickerDialog(context, HallColors.dateTheme(color),
                (view, hour, minute) -> onPick.accept(LocalTime.of(hour, minute).toString()),
                start.getHour(), start.getMinute(), DateFormat.is24HourFormat(context));
        dialog.show();
        colorButtons(context, dialog);
    }

    /** 달력의 표지 색과 관계없이 밝은 배경에서 버튼 글자가 잘 보이도록 한다. */
    private static void colorButtons(Context context, android.app.AlertDialog dialog) {
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setTextColor(context.getColor(R.color.daechu));
        dialog.getButton(DialogInterface.BUTTON_NEGATIVE).setTextColor(context.getColor(R.color.muk_light));
    }
}

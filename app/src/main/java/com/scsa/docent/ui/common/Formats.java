package com.scsa.docent.ui.common;

import android.content.Context;
import android.text.SpannableStringBuilder;
import android.text.Spanned;

import com.scsa.docent.R;
import com.scsa.docent.data.model.User;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/** 화면에 보여줄 날짜, 시간, 이름 표기. 날짜는 yyyy-MM-dd 로 받고, 뒤에 시각이 붙어 있으면 무시한다. */
public final class Formats {
    private Formats() {
    }

    /** 15:30 → 오후 3:30 */
    public static String time(String hhmm) {
        LocalTime t = LocalTime.parse(hhmm.substring(0, 5));
        int hour = t.getHour() % 12 == 0 ? 12 : t.getHour() % 12;
        return String.format(Locale.ROOT, "%s %d:%02d", t.getHour() < 12 ? "오전" : "오후", hour, t.getMinute());
    }

    /** 타임캡슐이 열리는 때. 2027-01-03, 15:30 → 2027.01.03 오후 3:30. 시각이 없으면 날짜만 */
    public static String openAt(String isoDate, String hhmm) {
        return hhmm == null ? date(isoDate) : date(isoDate) + " " + time(hhmm);
    }

    /** 2022-08-15 → 2022.08.15 */
    public static String date(String isoDate) {
        return isoDate.substring(0, 10).replace('-', '.');
    }

    /** 내 호칭이면 뒤에 작은 "나" 뱃지를 붙인다. */
    public static CharSequence nickname(Context context, String nickname, boolean me) {
        if (!me) return nickname;
        SpannableStringBuilder text = new SpannableStringBuilder(nickname == null ? "" : nickname);
        int start = text.length();
        text.append(context.getString(R.string.me_badge));
        text.setSpan(new MeBadgeSpan(context), start, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return text;
    }

    /** 2022-08-15T09:30:12 → 2022.08.15 09:30. 시각이 없으면 날짜만 */
    public static String dateTime(String isoDateTime) {
        return isoDateTime.length() < 16 ? date(isoDateTime)
                : date(isoDateTime) + " " + isoDateTime.substring(11, 16);
    }

    /** 2022-08-15 → 2022년 8월 15일 */
    public static String longDate(String isoDate) {
        LocalDate d = LocalDate.parse(isoDate.substring(0, 10));
        return String.format(Locale.ROOT, "%d년 %d월 %d일",
                d.getYear(), d.getMonthValue(), d.getDayOfMonth());
    }

    /** 2026-12-17 → 12월 17일. 올해가 아니면 2025년 12월 17일 */
    public static String shortDate(String isoDate) {
        LocalDate d = LocalDate.parse(isoDate.substring(0, 10));
        String monthDay = String.format(Locale.ROOT, "%d월 %d일", d.getMonthValue(), d.getDayOfMonth());
        return d.getYear() == LocalDate.now().getYear() ? monthDay
                : String.format(Locale.ROOT, "%d년 %s", d.getYear(), monthDay);
    }

    /** 2022-08-15 → 08.15 */
    public static String monthDay(String isoDate) {
        return date(isoDate).substring(5);
    }

    /** 84000 → 01:24 */
    public static String duration(long millis) {
        long seconds = millis / 1000;
        return String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60);
    }

    /** 함께한 햇수. 마지막 날이 없으면 오늘까지 센다. */
    public static int years(String start, String end, LocalDate today) {
        LocalDate last = end == null ? today : LocalDate.parse(end);
        return (int) ChronoUnit.YEARS.between(LocalDate.parse(start), last);
    }

    /** 나를 부를 이름. 이름을 정하지 않았으면 호칭을 쓴다. */
    public static String displayName(User me) {
        return me.getName() == null || me.getName().isEmpty() ? me.getNickname() : me.getName();
    }

    /** 이름의 첫 글자. 이모지로 시작해도 깨지지 않게 코드 포인트 단위로 자른다. */
    public static String initial(String name) {
        return name.isEmpty() ? "" : name.substring(0, name.offsetByCodePoints(0, 1));
    }
}

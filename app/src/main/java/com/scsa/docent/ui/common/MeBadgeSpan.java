package com.scsa.docent.ui.common;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.text.style.ReplacementSpan;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.scsa.docent.R;

/** 내 이름 뒤에 붙는 작은 쑥색 "나" 뱃지. 글자 크기에 맞춰 줄 가운데에 그린다. */
public class MeBadgeSpan extends ReplacementSpan {
    private static final float TEXT_SCALE = 0.72f;

    private final int background;
    private final int foreground;
    private final float gap;
    private final float padH;
    private final float padV;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);

    public MeBadgeSpan(Context context) {
        float density = context.getResources().getDisplayMetrics().density;
        background = ContextCompat.getColor(context, R.color.ssuk_bg);
        foreground = ContextCompat.getColor(context, R.color.ssuk_text);
        gap = 6 * density;
        padH = 6 * density;
        padV = 2 * density;
    }

    private static TextPaint badgePaint(Paint paint) {
        TextPaint p = new TextPaint(paint);
        p.setTextSize(paint.getTextSize() * TEXT_SCALE);
        p.setTypeface(Typeface.create(paint.getTypeface(), Typeface.BOLD));
        return p;
    }

    @Override
    public int getSize(@NonNull Paint paint, CharSequence text, int start, int end,
                       @Nullable Paint.FontMetricsInt fm) {
        if (fm != null) paint.getFontMetricsInt(fm);
        return Math.round(gap + padH * 2 + badgePaint(paint).measureText(text, start, end));
    }

    @Override
    public void draw(@NonNull Canvas canvas, CharSequence text, int start, int end, float x,
                     int top, int y, int bottom, @NonNull Paint paint) {
        TextPaint p = badgePaint(paint);
        Paint.FontMetrics own = p.getFontMetrics();
        Paint.FontMetrics line = paint.getFontMetrics();
        float centerY = y + (line.ascent + line.descent) / 2;
        float height = own.descent - own.ascent + padV * 2;
        float width = p.measureText(text, start, end) + padH * 2;
        RectF pill = new RectF(x + gap, centerY - height / 2, x + gap + width, centerY + height / 2);

        fill.setColor(background);
        canvas.drawRoundRect(pill, height / 2, height / 2, fill);
        p.setColor(foreground);
        canvas.drawText(text, start, end, pill.left + padH,
                centerY - (own.ascent + own.descent) / 2, p);
    }
}

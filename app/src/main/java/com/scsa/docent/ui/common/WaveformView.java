package com.scsa.docent.ui.common;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.scsa.docent.R;

import java.util.Random;
import java.util.function.Consumer;

/**
 * 재생 위치를 보여주는 막대 파형. 누르거나 끌면 그 위치로 옮긴다.
 * 재생 화면에서는 고정 패턴을, 녹음 화면에서는 마이크의 실제 입력 크기를 표시한다.
 */
public class WaveformView extends View {
    private static final int BAR_COUNT = 32;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] heights = new float[BAR_COUNT];
    private final int playedColor;
    private int restColor;
    private float progress;
    private boolean seeking;
    private Consumer<Float> onSeek;

    public WaveformView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        playedColor = ContextCompat.getColor(context, R.color.hwangto);
        restColor = ContextCompat.getColor(context, R.color.wave_off);
        setSeed(0);
    }

    public void resetLevels() {
        java.util.Arrays.fill(heights, 0.1f);
        invalidate();
    }

    public void pushLevel(int peak) {
        System.arraycopy(heights, 1, heights, 0, BAR_COUNT - 1);
        heights[BAR_COUNT - 1] = 0.1f + 0.9f * (float) Math.sqrt(Math.min(1f, peak / 32767f));
        invalidate();
    }

    /** 같은 seed 는 늘 같은 모양이 된다. */
    public void setSeed(long seed) {
        Random random = new Random(seed);
        for (int i = 0; i < BAR_COUNT; i++) heights[i] = 0.3f + 0.7f * random.nextFloat();
        invalidate();
    }

    /** 아직 재생하지 않은 부분의 색. 처음에는 밤 화면에 맞춰져 있다. */
    public void setRestColor(int color) {
        restColor = color;
        invalidate();
    }

    /** @param progress 0~1 */
    public void setProgress(float progress) {
        this.progress = progress;
        invalidate();
    }

    /** 손가락으로 위치를 고르는 중인지. */
    public boolean isSeeking() {
        return seeking;
    }

    public void setOnSeek(Consumer<Float> onSeek) {
        this.onSeek = onSeek;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float step = getWidth() / (float) BAR_COUNT;
        float bar = step / 2;
        float maxHeight = Math.min(34 * getResources().getDisplayMetrics().density, getHeight());
        float center = getHeight() / 2f;
        for (int i = 0; i < BAR_COUNT; i++) {
            float half = heights[i] * maxHeight / 2;
            float left = i * step + bar / 2;
            paint.setColor(i < progress * BAR_COUNT ? playedColor : restColor);
            canvas.drawRoundRect(left, center - half, left + bar, center + half,
                    bar / 2, bar / 2, paint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (onSeek == null) return super.onTouchEvent(event);
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                seeking = true;
                getParent().requestDisallowInterceptTouchEvent(true);
                setProgress(fraction(event));
            }
            case MotionEvent.ACTION_UP -> {
                seeking = false;
                onSeek.accept(fraction(event));
                performClick();
            }
            default -> seeking = false;
        }
        return true;
    }

    private float fraction(MotionEvent event) {
        return Math.max(0, Math.min(1, event.getX() / getWidth()));
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }
}

package com.scsa.docent.ui.exhibit;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;

import androidx.appcompat.widget.AppCompatImageView;

import com.bumptech.glide.Glide;
import com.scsa.docent.R;
import com.scsa.docent.ui.common.Photos;

/** 처음에는 사진 영역을 채우고, 두 손가락으로 원본 전체부터 확대 화면까지 조절한다. */
public final class ZoomPhotoView extends AppCompatImageView {
    private final Matrix transform = new Matrix();
    private final GestureDetector gestures;
    private final ScaleGestureDetector pinch;
    private float scale;
    private float fill;
    private float fit;
    private float x;
    private float y;
    private String url;

    public ZoomPhotoView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setScaleType(ScaleType.MATRIX);
        pinch = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector detector) {
                zoom(scale * detector.getScaleFactor(), detector.getFocusX(), detector.getFocusY());
                return true;
            }
        });
        pinch.setQuickScaleEnabled(false);
        gestures = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent event) { return true; }

            @Override public boolean onDoubleTap(MotionEvent event) {
                if (scale > fill * 1.01f) reset();
                else zoom(fill * 2.5f, event.getX(), event.getY());
                return true;
            }

            @Override public boolean onSingleTapConfirmed(MotionEvent event) {
                return performClick();
            }

            @Override public boolean onScroll(MotionEvent first, MotionEvent current, float dx, float dy) {
                if (!pinch.isInProgress() && current.getPointerCount() == 1) {
                    x -= dx;
                    y -= dy;
                    applyBounds();
                }
                return true;
            }
        });
        setOnClickListener(v -> {
            if (scale > fill * 1.01f || scale < fill * 0.99f) reset();
            else zoom(fit < fill * 0.99f ? fit : fill * 2f, getWidth() / 2f, getHeight() / 2f);
        });
    }

    public void show(String photoUrl) {
        if (photoUrl == null) {
            url = null;
            setEnabled(false);
            Photos.show(this, null, R.drawable.ic_picture);
        } else if (!photoUrl.equals(url)) {
            url = photoUrl;
            setEnabled(true);
            setImageTintList(null);
            setScaleType(ScaleType.MATRIX);
            // 가장자리를 미리 잘라내지 않아야 축소했을 때 사진 전체를 볼 수 있다.
            Glide.with(this).load(Photos.source(url)).override(2048).centerInside().into(this);
        }
    }

    @Override public void setImageDrawable(Drawable drawable) {
        super.setImageDrawable(drawable);
        if (transform != null) reset();
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        reset();
    }

    private void reset() {
        scale = 0;
        Drawable d = getDrawable();
        if (d == null || getWidth() == 0 || getHeight() == 0
                || d.getIntrinsicWidth() <= 0 || d.getIntrinsicHeight() <= 0) return;
        float sx = (float) getWidth() / d.getIntrinsicWidth();
        float sy = (float) getHeight() / d.getIntrinsicHeight();
        fit = Math.min(sx, sy);
        fill = Math.max(sx, sy);
        scale = fill;
        x = (getWidth() - scale * d.getIntrinsicWidth()) / 2f;
        y = (getHeight() - scale * d.getIntrinsicHeight()) / 2f;
        applyBounds();
    }

    private void zoom(float target, float focusX, float focusY) {
        if (scale <= 0) return;
        float next = Math.max(fit, Math.min(fill * 4, target));
        x = focusX - (focusX - x) * next / scale;
        y = focusY - (focusY - y) * next / scale;
        scale = next;
        applyBounds();
    }

    private void applyBounds() {
        Drawable d = getDrawable();
        if (d == null || scale <= 0) return;
        x = bound(x, getWidth() - d.getIntrinsicWidth() * scale);
        y = bound(y, getHeight() - d.getIntrinsicHeight() * scale);
        transform.setScale(scale, scale);
        transform.postTranslate(x, y);
        setImageMatrix(transform);
    }

    private static float bound(float offset, float space) {
        return space >= 0 ? space / 2f : Math.max(space, Math.min(0, offset));
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        if (!isEnabled() || scale <= 0) return false;
        pinch.onTouchEvent(event);
        gestures.onTouchEvent(event);
        return true;
    }

    @Override public boolean performClick() {
        return super.performClick();
    }
}

package com.scsa.docent.ui.common;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import com.scsa.docent.App;
import com.scsa.docent.R;
import com.scsa.docent.databinding.ViewCoachBubbleBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * 화면 안내. 화면을 어둡게 덮고 버튼을 하나씩 밝히며 설명한다.
 * 화면마다 처음 들어갔을 때 한 번 뜨고, 마이의 사용 가이드를 누르면 모든 화면의 안내가 다시 뜬다.
 */
@SuppressLint("ViewConstructor")
public final class CoachMarks extends FrameLayout {
    public static final String HOME = "home";
    public static final String HALL = "hall";
    /** 전시관에 첫 전시품이 생겼을 때. 전시관 안내와 겹치면 다음에 들어올 때 뜬다 */
    public static final String HALL_EXHIBIT = "hallExhibit";
    public static final String REGISTER = "register";
    public static final String EXHIBIT = "exhibit";

    /** 안내 한 장. target 이 없으면 화면 가운데에 설명만 보여준다. */
    public static final class Step {
        @Nullable private final Supplier<View> target;
        @StringRes private final int title;
        @StringRes private final int body;

        public Step(@Nullable Supplier<View> target, @StringRes int title, @StringRes int body) {
            this.target = target;
            this.title = title;
            this.body = body;
        }

        @Nullable
        private View findTarget() {
            View view = target == null ? null : target.get();
            return view != null && view.isShown() && view.getWidth() > 0 ? view : null;
        }
    }

    private static final String TAG = "coach";
    /** 로그아웃해도 지워지지 않게 로그인 정보와 따로 둔다 */
    private static final String PREFS = "remuse_guide";
    private static final int DIM = 0xCC1A140F;
    /** 화면이 바뀌고 목록이 그려질 때까지 기다린다 */
    private static final long DELAY_MS = 400;

    private final String screen;
    private final List<Step> steps;
    private final ViewCoachBubbleBinding bubble;
    private final Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path dim = new Path();
    private final RectF hole = new RectF();
    private final RectF measured = new RectF();
    private final int[] here = new int[2];
    private final int[] there = new int[2];
    private final ViewTreeObserver.OnPreDrawListener follow = () -> {
        followTarget();
        return true;
    };
    private final OnBackPressedCallback closeOnBack = new OnBackPressedCallback(true) {
        @Override
        public void handleOnBackPressed() {
            finish();
        }
    };
    private int index;

    // ---- 띄우기 ----

    /** 이 폰에서 이 계정으로 이 화면의 안내를 끝까지 보거나 건너뛴 적이 없으면 띄운다. */
    public static void showOnce(Fragment fragment, String screen, List<Step> steps) {
        View view = fragment.getView();
        String key = key(screen);
        if (view == null || key == null || prefs().getBoolean(key, false)) return;
        view.postDelayed(() -> {
            if (fragment.getView() == view && !prefs().getBoolean(key, false)) {
                attach(fragment, screen, steps);
            }
        }, DELAY_MS);
    }

    /** 모든 화면의 안내가 다음에 들어갈 때 다시 뜨게 한다. */
    public static void reset() {
        SharedPreferences.Editor edit = prefs().edit();
        for (String s : new String[]{HOME, HALL, HALL_EXHIBIT, REGISTER, EXHIBIT}) {
            String key = key(s);
            if (key != null) edit.remove(key);
        }
        edit.apply();
    }

    private static void attach(Fragment fragment, String screen, List<Step> all) {
        ViewGroup content = fragment.requireActivity().findViewById(android.R.id.content);
        if (content.findViewWithTag(TAG) != null) return;
        // 지금 화면에 없는 버튼(권한이 없거나 목록이 비었을 때)은 건너뛴다
        List<Step> steps = new ArrayList<>();
        for (Step step : all) {
            if (step.target == null || step.findTarget() != null) steps.add(step);
        }
        if (steps.isEmpty()) return;

        CoachMarks marks = new CoachMarks(fragment.requireContext(), screen, steps);
        content.addView(marks, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        hideBehind(content, true);
        LifecycleOwner owner = fragment.getViewLifecycleOwner();
        fragment.requireActivity().getOnBackPressedDispatcher().addCallback(owner, marks.closeOnBack);
        // 안내 도중 태그를 대는 등 다른 화면으로 넘어가면 함께 사라지고, 다음에 다시 뜬다
        owner.getLifecycle().addObserver(new DefaultLifecycleObserver() {
            @Override
            public void onDestroy(@NonNull LifecycleOwner o) {
                marks.remove();
            }
        });
        marks.showStep(0);
    }

    /** 화면 읽기 기능이 덮인 화면을 읽지 않게 한다. */
    private static void hideBehind(ViewGroup content, boolean hide) {
        content.getChildAt(0).setImportantForAccessibility(hide
                ? IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS : IMPORTANT_FOR_ACCESSIBILITY_AUTO);
    }

    private static SharedPreferences prefs() {
        return App.getInstance().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    @Nullable
    private static String key(String screen) {
        String userId = App.getInstance().getUserId();
        return userId == null ? null : userId + "/" + screen;
    }

    // ---- 화면 ----

    private CoachMarks(Context context, String screen, List<Step> steps) {
        super(context);
        this.screen = screen;
        this.steps = steps;
        setTag(TAG);
        setWillNotDraw(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(dp(2));
        border.setColor(ContextCompat.getColor(context, R.color.gold));

        bubble = ViewCoachBubbleBinding.inflate(LayoutInflater.from(context), this, false);
        int width = Math.min(getResources().getDisplayMetrics().widthPixels - dp(40), dp(380));
        addView(bubble.getRoot(), new LayoutParams(width, LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.CENTER_HORIZONTAL));
        bubble.skipButton.setOnClickListener(v -> finish());
        bubble.nextButton.setOnClickListener(v -> next());
        // 어디를 눌러도 다음으로 넘어가고, 덮인 버튼은 눌리지 않는다
        setOnClickListener(v -> next());
    }

    private void next() {
        if (index + 1 < steps.size()) showStep(index + 1);
        else finish();
    }

    private void showStep(int newIndex) {
        index = newIndex;
        Step step = steps.get(newIndex);
        boolean last = newIndex == steps.size() - 1;
        bubble.titleText.setText(step.title);
        bubble.bodyText.setText(step.body);
        bubble.countText.setText(getResources().getString(
                R.string.guide_count, newIndex + 1, steps.size()));
        bubble.countText.setVisibility(steps.size() == 1 ? INVISIBLE : VISIBLE);
        bubble.skipButton.setVisibility(last ? GONE : VISIBLE);
        bubble.nextButton.setText(last ? R.string.guide_done : R.string.guide_next);
        View target = step.findTarget();
        if (target != null) {
            target.requestRectangleOnScreen(
                    new Rect(0, 0, target.getWidth(), target.getHeight()), true);
        }
        invalidate();
    }

    private void finish() {
        String key = key(screen);
        if (key != null) prefs().edit().putBoolean(key, true).apply();
        remove();
    }

    private void remove() {
        closeOnBack.remove();
        ViewGroup content = (ViewGroup) getParent();
        if (content == null) return;
        hideBehind(content, false);
        content.removeView(this);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnPreDrawListener(follow);
    }

    @Override
    protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnPreDrawListener(follow);
        super.onDetachedFromWindow();
    }

    /** 목록을 다시 불러와 버튼이 움직여도 밝은 자리와 말풍선이 따라간다. */
    private void followTarget() {
        View target = steps.get(index).findTarget();
        measured.setEmpty();
        if (target != null) {
            getLocationInWindow(here);
            target.getLocationInWindow(there);
            float left = there[0] - here[0];
            float top = there[1] - here[1];
            measured.set(left, top, left + target.getWidth(), top + target.getHeight());
            measured.inset(-dp(6), -dp(6));
            // 화면 끝에 붙은 버튼도 테두리가 다 보이게 한다
            if (!measured.intersect(dp(3), dp(3), getWidth() - dp(3), getHeight() - dp(3))) {
                measured.setEmpty();
            }
        }
        if (!measured.equals(hole)) {
            hole.set(measured);
            invalidate();
        }
        placeBubble();
    }

    /** 밝힌 곳 아래에 자리가 있으면 아래, 없으면 위에 놓는다. */
    private void placeBubble() {
        WindowInsetsCompat window = ViewCompat.getRootWindowInsets(this);
        Insets bars = window == null ? Insets.NONE : window.getInsets(
                WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
        int height = bubble.getRoot().getHeight();
        float top = bars.top + dp(12);
        float bottom = getHeight() - bars.bottom - dp(12) - height;
        float y;
        if (hole.isEmpty()) y = (getHeight() - height) / 2f;
        else if (hole.bottom + dp(12) <= bottom) y = hole.bottom + dp(12);
        else if (hole.top - dp(12) - height >= top) y = hole.top - dp(12) - height;
        else y = bottom;
        bubble.getRoot().setTranslationY(Math.max(top, y));
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        dim.rewind();
        dim.setFillType(Path.FillType.EVEN_ODD);
        dim.addRect(0, 0, getWidth(), getHeight(), Path.Direction.CW);
        float radius = Math.min(dp(18), Math.min(hole.width(), hole.height()) / 2);
        if (!hole.isEmpty()) dim.addRoundRect(hole, radius, radius, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(dim);
        canvas.drawColor(DIM);
        canvas.restore();
        if (!hole.isEmpty()) canvas.drawRoundRect(hole, radius, radius, border);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}

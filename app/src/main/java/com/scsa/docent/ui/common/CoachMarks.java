package com.scsa.docent.ui.common;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.scsa.docent.App;
import com.scsa.docent.R;
import com.scsa.docent.databinding.ViewCoachBubbleBinding;

import java.util.List;
import java.util.function.Supplier;

/**
 * 사용 가이드. 화면을 어둡게 덮고 버튼을 하나씩 밝히며 설명한다.
 * 홈에서 시작해 예시 전시관(GuideSample)의 화면들을 저절로 차례로 열고, 끝나면 홈으로 돌아온다.
 * 처음 홈에 왔을 때 한 번 뜨고, 마이페이지의 사용 가이드를 누르면 다시 뜬다.
 */
@SuppressLint("ViewConstructor")
public final class CoachMarks extends FrameLayout {

    /** 안내하는 화면. 적힌 순서대로 넘어간다. {제목, 설명} 순서는 각 화면이 넘기는 버튼 순서와 같다. */
    public enum Screen {
        HOME(R.id.homeFragment, new int[][]{
                {R.string.guide_home_welcome_title, R.string.guide_home_welcome_body},
                {R.string.guide_home_create_title, R.string.guide_home_create_body},
                {R.string.guide_home_join_title, R.string.guide_home_join_body},
                {R.string.guide_home_nfc_title, R.string.guide_home_nfc_body},
                {R.string.guide_home_gallery_title, R.string.guide_home_gallery_body},
                {R.string.guide_home_my_title, R.string.guide_home_my_body}}),
        HALL(R.id.hallFragment, new int[][]{
                {R.string.guide_hall_exhibit_title, R.string.guide_hall_exhibit_body},
                {R.string.guide_hall_members_title, R.string.guide_hall_members_body},
                {R.string.guide_hall_settings_title, R.string.guide_hall_settings_body},
                {R.string.guide_hall_add_title, R.string.guide_hall_add_body}}),
        REGISTER(R.id.exhibitRegisterFragment, new int[][]{
                {R.string.guide_register_photo_title, R.string.guide_register_photo_body},
                {R.string.guide_register_private_title, R.string.guide_register_private_body},
                {R.string.guide_register_capsule_title, R.string.guide_register_capsule_body},
                {R.string.guide_register_next_title, R.string.guide_register_next_body}}),
        EXHIBIT(R.id.exhibitFragment, new int[][]{
                {R.string.guide_exhibit_record_title, R.string.guide_exhibit_record_body},
                {R.string.guide_exhibit_list_title, R.string.guide_exhibit_list_body},
                {R.string.guide_exhibit_more_title, R.string.guide_exhibit_more_body}});

        private final int destination;
        private final int[][] texts;

        Screen(int destination, int[][] texts) {
            this.destination = destination;
            this.texts = texts;
        }

        /** 다음 화면. 마지막이면 null */
        @Nullable
        private Screen next() {
            return ordinal() + 1 < values().length ? values()[ordinal() + 1] : null;
        }

        /** 앞 화면들에서 보여준 장수 */
        private int offset() {
            int sum = 0;
            for (Screen s : values()) if (s.ordinal() < ordinal()) sum += s.texts.length;
            return sum;
        }

        private static int total() {
            int sum = 0;
            for (Screen s : values()) sum += s.texts.length;
            return sum;
        }
    }

    private static final String TAG = "coach";
    /** 로그아웃해도 지워지지 않게 로그인 정보와 따로 둔다 */
    private static final String PREFS = "remuse_guide";
    private static final int DIM = 0xCC1A140F;
    /** 새 화면을 보여주는 동안에는 옅게 덮는다 */
    private static final int DIM_MOVING = 0x4D1A140F;
    /** 홈이 그려질 때까지 기다리는 시간 */
    private static final long DELAY_MS = 250;
    /** 다음 화면으로 넘어가면 설명하기 전에 새 화면을 잠시 보여주는 시간 */
    private static final long SCREEN_MS = 220;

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
    private final Runnable begin = this::begin;
    private Screen screen;
    private List<Supplier<View>> targets;
    private NavController nav;
    private LifecycleOwner owner;
    private int index;
    /** 다음 화면이 그려지기를 기다리는 중. 어둡게 덮은 채로 누르지 못하게 한다 */
    private boolean moving;
    /** 안내가 스스로 다음 화면을 여는 중. 이때는 앞 화면이 사라져도 덮개를 남긴다 */
    private boolean opening;

    // ---- 띄우기 ----

    /** 홈에서 부른다. 이 폰에서 이 계정으로 끝까지 보거나 건너뛴 적이 없으면 시작한다. */
    public static void startOnce(Fragment home, List<Supplier<View>> targets) {
        View view = home.getView();
        if (view == null || !isNeeded()) return;
        view.postDelayed(() -> {
            if (home.getView() == view && isNeeded() && find(home) == null) {
                show(home, Screen.HOME, targets);
            }
        }, DELAY_MS);
    }

    /** 예시로 연 화면에서 부른다. 앞 화면에서 덮은 것을 이어 쓴다. */
    public static void continueTour(Fragment fragment, Screen screen, List<Supplier<View>> targets) {
        CoachMarks marks = find(fragment);
        if (marks != null && marks.screen == screen) return;
        show(fragment, screen, targets);
    }

    /** 다음에 홈에 가면 처음부터 다시 보여준다. */
    public static void reset() {
        String key = key();
        if (key != null) prefs().edit().remove(key).apply();
    }

    private static boolean isNeeded() {
        String key = key();
        return key != null && !prefs().getBoolean(key, false);
    }

    @Nullable
    private static CoachMarks find(Fragment fragment) {
        return fragment.requireActivity().findViewById(android.R.id.content).findViewWithTag(TAG);
    }

    private static void show(Fragment fragment, Screen screen, List<Supplier<View>> targets) {
        CoachMarks marks = find(fragment);
        if (marks == null) {
            marks = new CoachMarks(fragment.requireContext());
            ViewGroup content = fragment.requireActivity().findViewById(android.R.id.content);
            content.addView(marks, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            hideBehind(content, true);
        }
        marks.enter(fragment, screen, targets);
    }

    private void enter(Fragment fragment, Screen newScreen, List<Supplier<View>> newTargets) {
        bubble.getRoot().setVisibility(INVISIBLE);
        opening = false;
        screen = newScreen;
        targets = newTargets;
        index = 0;
        nav = NavHostFragment.findNavController(fragment);
        LifecycleOwner view = fragment.getViewLifecycleOwner();
        owner = view;
        closeOnBack.remove();
        fragment.requireActivity().getOnBackPressedDispatcher().addCallback(view, closeOnBack);
        // 안내 도중 태그를 대는 등 다른 화면으로 넘어가면 함께 사라진다
        view.getLifecycle().addObserver(new DefaultLifecycleObserver() {
            @Override
            public void onDestroy(@NonNull LifecycleOwner o) {
                if (owner == view && !opening) remove();
            }
        });
        moving = true;
        removeCallbacks(begin);
        // 홈은 이미 기다렸다
        postDelayed(begin, newScreen == Screen.HOME ? 0 : SCREEN_MS);
    }

    private void begin() {
        removeCallbacks(begin);
        if (!moving || opening || !isAttachedToWindow()
                || owner.getLifecycle().getCurrentState() == Lifecycle.State.DESTROYED) return;
        moving = false;
        bubble.getRoot().setVisibility(VISIBLE);
        showStep(0);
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
    private static String key() {
        String userId = App.getInstance().getUserId();
        return userId == null ? null : userId + "/tour";
    }

    // ---- 화면 ----

    private CoachMarks(Context context) {
        super(context);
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
        if (moving) return;
        if (index + 1 < screen.texts.length) showStep(index + 1);
        else if (screen.next() != null) open(screen.next());
        else finish();
    }

    /** 앞의 예시 화면은 지우고 연다. 언제 그만두어도 홈으로 돌아간다. */
    private void open(Screen next) {
        opening = true;
        moving = true;
        bubble.getRoot().setVisibility(INVISIBLE);
        invalidate();
        Bundle args = new Bundle();
        args.putString("hallId", GuideSample.ID);
        if (next == Screen.EXHIBIT) args.putString("exhibitId", GuideSample.ID);
        nav.navigate(next.destination, args, new NavOptions.Builder()
                .setPopUpTo(Screen.HOME.destination, false).build());
    }

    /** 지금 설명하는 버튼. 설명만 있거나 화면에 없으면 null */
    @Nullable
    private View findTarget() {
        Supplier<View> target = targets.get(index);
        View view = target == null ? null : target.get();
        return view != null && view.isShown() && view.getWidth() > 0 ? view : null;
    }

    private void showStep(int newIndex) {
        index = newIndex;
        boolean last = newIndex == screen.texts.length - 1 && screen.next() == null;
        bubble.titleText.setText(screen.texts[newIndex][0]);
        bubble.bodyText.setText(screen.texts[newIndex][1]);
        bubble.stepProgress.setMax(Screen.total());
        bubble.stepProgress.setProgress(screen.offset() + newIndex + 1);
        bubble.countText.setText(getResources().getString(
                R.string.guide_count, screen.offset() + newIndex + 1, Screen.total()));
        bubble.skipButton.setVisibility(last ? GONE : VISIBLE);
        bubble.nextButton.setText(last ? R.string.guide_done : R.string.guide_next);
        View target = findTarget();
        if (target != null) {
            target.requestRectangleOnScreen(
                    new Rect(0, 0, target.getWidth(), target.getHeight()), true);
        }
        invalidate();
    }

    private void finish() {
        String key = key();
        if (key != null) prefs().edit().putBoolean(key, true).apply();
        remove();
        if (screen != Screen.HOME) nav.popBackStack(Screen.HOME.destination, false);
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
        if (moving) {
            if (!hole.isEmpty()) {
                hole.setEmpty();
                invalidate();
            }
            return;
        }
        View target = findTarget();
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
        canvas.drawColor(moving ? DIM_MOVING : DIM);
        canvas.restore();
        if (!hole.isEmpty()) canvas.drawRoundRect(hole, radius, radius, border);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}

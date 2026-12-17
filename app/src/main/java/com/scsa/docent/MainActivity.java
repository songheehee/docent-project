package com.scsa.docent;

import android.Manifest;
import android.content.Intent;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavBackStackEntry;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.scsa.docent.audio.Playback;
import com.scsa.docent.capsule.CapsuleAlarms;
import com.scsa.docent.data.model.Memory;
import com.scsa.docent.databinding.ActivityMainBinding;
import com.scsa.docent.di.ServiceLocator;
import com.scsa.docent.nfc.NfcTags;
import com.scsa.docent.nfc.TagNavigation;
import com.scsa.docent.ui.common.Formats;
import com.scsa.docent.ui.common.MeViewModel;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public class MainActivity extends AppCompatActivity {
    private static final List<Integer> TAB_SCREENS =
            Arrays.asList(R.id.homeFragment, R.id.galleryFragment, R.id.myFragment);

    /** 태그를 대면 바로 전시품으로 이동하는 화면. 입력이나 녹음 중에는 이동하지 않는다. */
    private static final List<Integer> TAG_OPENS_FROM = Arrays.asList(
            R.id.homeFragment, R.id.galleryFragment, R.id.myFragment,
            R.id.hallFragment, R.id.exhibitFragment, R.id.capsuleFragment,
            R.id.myHallsFragment, R.id.myMemoriesFragment, R.id.settingsFragment, R.id.supportFragment);

    /** 어두운 배경이나 사진이 상태바 뒤까지 이어지는 화면. 여백은 화면이 직접 정한다. */
    private static final List<Integer> NIGHT_SCREENS =
            Collections.singletonList(R.id.exhibitFragment);

    /** 작은 재생 바를 보여 주는 화면. 전시품 화면은 목록에서 바로 멈추고, 녹음 중에는 가린다 */
    private static final List<Integer> MINI_PLAYER_SCREENS = Arrays.asList(
            R.id.homeFragment, R.id.galleryFragment, R.id.myFragment,
            R.id.hallFragment, R.id.hallSettingsFragment, R.id.hallMembersFragment, R.id.capsuleFragment,
            R.id.myHallsFragment, R.id.myMemoriesFragment, R.id.settingsFragment, R.id.supportFragment);

    /** 로그인 없이 보는 화면 */
    private static final List<Integer> AUTH_SCREENS =
            Arrays.asList(R.id.loginFragment, R.id.signupFragment, R.id.passwordResetFragment);
    private static final String PENDING_EXHIBIT = "pendingExhibit";

    private final ActivityResultLauncher<String> notificationPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
            });
    private ActivityMainBinding binding;
    /** 로그인이 만료되기 전에 확인하던 태그의 전시품. 다시 로그인해서 홈에 오면 이어서 연다. */
    private String pendingExhibitId;
    private boolean night;
    private NavController nav;
    private NfcAdapter nfcAdapter;
    private volatile Consumer<Tag> tagHandler;
    private Playback.State playState;
    /** 재생 중에는 재생 바의 진행 막대를 0.5초마다 옮긴다 */
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            showProgress();
            if (playState != null && playState.playing) binding.mini.getRoot().postDelayed(this, 500);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            applyInsets(insets);
            return night ? insets : WindowInsetsCompat.CONSUMED;
        });

        NavHostFragment host = binding.navHost.getFragment();
        nav = host.getNavController();
        // 처음 화면은 홈이다. 로그인하지 않았으면 홈이 보이기 전에 로그인으로 바꾼다
        if (savedInstanceState == null && !ServiceLocator.authRepository().isLoggedIn()) {
            nav.navigate(R.id.action_global_login);
        }
        NavigationUI.setupWithNavController(binding.bottomNav, nav);
        nav.addOnDestinationChangedListener((controller, destination, args) -> {
            boolean isTab = TAB_SCREENS.contains(destination.getId());
            binding.bottomNav.setVisibility(isTab ? View.VISIBLE : View.GONE);
            showMiniPlayer();
            night = NIGHT_SCREENS.contains(destination.getId());
            WindowInsetsControllerCompat bars =
                    WindowCompat.getInsetsController(getWindow(), binding.main);
            bars.setAppearanceLightStatusBars(!night);
            bars.setAppearanceLightNavigationBars(!night);
            ViewCompat.requestApplyInsets(binding.main);
            if (destination.getId() == R.id.homeFragment) CapsuleAlarms.sync();
            if (destination.getId() == R.id.homeFragment && pendingExhibitId != null) {
                String exhibitId = pendingExhibitId;
                pendingExhibitId = null;
                // 홈으로 옮기는 중이라 끝난 다음에 연다
                binding.main.post(() -> openTag(exhibitId));
            }
        });
        App.getInstance().getSessionExpired().observe(this, expired -> {
            if (Boolean.TRUE.equals(expired)) onSessionExpired();
        });

        CapsuleAlarms.getNeedsPermission().observe(this, needed -> {
            if (!needed || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return;
            CapsuleAlarms.permissionAsked();
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        });

        setUpMiniPlayer();

        nfcAdapter = NfcAdapter.getDefaultAdapter(this);
        if (savedInstanceState == null) openFrom(getIntent());
        else pendingExhibitId = savedInstanceState.getString(PENDING_EXHIBIT);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(PENDING_EXHIBIT, pendingExhibitId);
    }

    @Override
    protected void onDestroy() {
        binding.mini.getRoot().removeCallbacks(tick);
        super.onDestroy();
    }

    // ---- 작은 재생 바 ----

    private void setUpMiniPlayer() {
        Playback playback = Playback.get();
        binding.mini.miniPlay.setOnClickListener(v -> playback.toggle());
        binding.mini.miniNext.setOnClickListener(v -> playback.next());
        binding.mini.miniClose.setOnClickListener(v -> playback.stop());
        playback.getState().observe(this, this::showPlayback);
        playback.getError().observe(this, event -> {
            String message = event.getIfNotHandled();
            if (message != null) Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        });
    }

    private void showPlayback(Playback.State state) {
        playState = state;
        Memory m = state.memory;
        if (m != null) {
            CharSequence name = Formats.nickname(this, m.getAuthorNickname(), m.isMine());
            binding.mini.miniInitial.setText(Formats.initial(m.getAuthorNickname()));
            binding.mini.miniTitle.setText(m.getTitle() == null || m.getTitle().isEmpty()
                    ? getString(R.string.memory_untitled) : m.getTitle());
            binding.mini.miniSub.setText(m.getExhibitTitle() == null
                    ? name : TextUtils.concat(name, " · ", m.getExhibitTitle()));
            binding.mini.miniPlay.setImageResource(state.playing ? R.drawable.ic_pause : R.drawable.ic_play);
            binding.mini.miniPlay.setContentDescription(
                    getString(state.playing ? R.string.mini_pause : R.string.mini_play));
            boolean hasNext = Playback.get().hasNext();
            binding.mini.miniNext.setEnabled(hasNext);
            binding.mini.miniNext.setAlpha(hasNext ? 1f : 0.35f);
        }
        showMiniPlayer();
        binding.mini.getRoot().removeCallbacks(tick);
        tick.run();
    }

    private void showMiniPlayer() {
        NavDestination current = nav.getCurrentDestination();
        boolean show = playState != null && playState.memory != null
                && current != null && MINI_PLAYER_SCREENS.contains(current.getId());
        binding.mini.getRoot().setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void showProgress() {
        long duration = Playback.get().getDuration();
        long position = Playback.get().getPosition();
        binding.mini.miniProgress.setProgress(duration <= 0 ? 0
                : (int) Math.min(1000, position * 1000 / duration));
    }

    public void openHomeTab() {
        binding.bottomNav.setSelectedItemId(R.id.homeFragment);
    }

    /** 아래 탭에서 마이를 누른 것과 같다. */
    public void openMyTab() {
        binding.bottomNav.setSelectedItemId(R.id.myFragment);
    }

    /** 로그아웃하거나 로그인이 만료되었을 때: 모든 화면을 지우고 로그인 화면으로 */
    public void goToLogin() {
        ServiceLocator.authRepository().logout();
        Playback.get().stop(); // 다음 사람에게 앞사람의 추억이 들리지 않게
        new ViewModelProvider(this).get(MeViewModel.class).clear();
        // 다음에 로그인한 사람에게 앞사람의 탭 화면이 남지 않게 한다
        for (int tab : TAB_SCREENS) nav.clearBackStack(tab);
        nav.navigate(R.id.action_global_login);
    }

    /** 서버가 로그인 만료(401)를 알렸을 때. 이미 로그인·가입 화면이면 그대로 둔다. */
    private void onSessionExpired() {
        App.getInstance().clearSessionExpired();
        NavBackStackEntry entry = nav.getCurrentBackStackEntry();
        if (entry == null || AUTH_SCREENS.contains(entry.getDestination().getId())) return;
        // 태그를 확인하던 중이었으면 다시 로그인한 뒤 이어서 연다
        if (entry.getDestination().getId() == R.id.nfcReadFragment && entry.getArguments() != null) {
            pendingExhibitId = entry.getArguments().getString("exhibitId");
        }
        goToLogin();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        openFrom(intent);
    }

    /** 앱이 켜져 있는 동안에는 다른 앱 대신 리뮤즈가 태그를 직접 읽는다. */
    @Override
    protected void onResume() {
        super.onResume();
        if (nfcAdapter == null) return;
        nfcAdapter.enableReaderMode(this, this::onTag,
                NfcAdapter.FLAG_READER_NFC_A | NfcAdapter.FLAG_READER_NFC_B
                        | NfcAdapter.FLAG_READER_NFC_F | NfcAdapter.FLAG_READER_NFC_V, null);
    }

    @Override
    protected void onPause() {
        if (nfcAdapter != null) nfcAdapter.disableReaderMode(this);
        super.onPause();
    }

    /** 태그를 직접 다루는 화면이 등록한다. handler 는 NFC 스레드에서 불린다. */
    public void setTagHandler(@Nullable Consumer<Tag> handler) {
        tagHandler = handler;
    }

    private void onTag(Tag tag) {
        Consumer<Tag> handler = tagHandler;
        if (handler != null) {
            handler.accept(tag);
            return;
        }
        String exhibitId = NfcTags.readExhibitId(tag);
        if (exhibitId != null) runOnUiThread(() -> openTag(exhibitId));
    }

    /** 태그를 대거나 타임캡슐 알림을 눌러서 열렸으면 그 전시품으로 간다. */
    private void openFrom(Intent intent) {
        String opened = CapsuleAlarms.readExhibitId(intent);
        if (opened != null) {
            openCapsule(opened);
            return;
        }
        String exhibitId = NfcTags.readExhibitId(intent);
        if (exhibitId != null) openTag(exhibitId);
    }

    private void openCapsule(String exhibitId) {
        NavDestination current = nav.getCurrentDestination();
        if (ServiceLocator.authRepository().isLoggedIn()
                && current != null && (TAG_OPENS_FROM.contains(current.getId())
                || current.getId() == R.id.nfcWriteFragment)) {
            TagNavigation.openExhibit(nav, exhibitId);
        } else {
            // 입력이나 녹음을 마치고 홈에 오면 연다
            pendingExhibitId = exhibitId;
        }
    }

    /** 로그인하지 않았어도 방문자로 바로 추억을 남길 수 있다 (뒤로 가면 로그인 화면) */
    private void openTag(String exhibitId) {
        NavDestination current = nav.getCurrentDestination();
        List<Integer> from = ServiceLocator.authRepository().isLoggedIn() ? TAG_OPENS_FROM : AUTH_SCREENS;
        if (current != null && from.contains(current.getId())) {
            TagNavigation.open(nav, exhibitId);
        }
    }

    /** 아래 여백은 탭바가 보이면 탭바가, 아니면 화면 전체가 갖는다. */
    private void applyInsets(WindowInsetsCompat insets) {
        if (night) {
            binding.main.setPadding(0, 0, 0, 0);
            return;
        }
        Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                | WindowInsetsCompat.Type.displayCutout());
        int ime = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
        boolean tabs = binding.bottomNav.getVisibility() == View.VISIBLE;
        binding.bottomNav.setPadding(0, 0, 0, tabs ? bars.bottom : 0);
        binding.main.setPadding(bars.left, bars.top, bars.right,
                tabs ? 0 : Math.max(bars.bottom, ime));
    }
}

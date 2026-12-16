package com.scsa.docent;

import android.content.Intent;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.scsa.docent.databinding.ActivityMainBinding;
import com.scsa.docent.nfc.NfcTags;
import com.scsa.docent.nfc.TagNavigation;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

public class MainActivity extends AppCompatActivity {
    private static final List<Integer> TAB_SCREENS =
            Arrays.asList(R.id.homeFragment, R.id.galleryFragment, R.id.myFragment);

    /** 태그를 대면 바로 전시품으로 이동하는 화면. 입력이나 녹음 중에는 이동하지 않는다. */
    private static final List<Integer> TAG_OPENS_FROM = Arrays.asList(
            R.id.startFragment, R.id.homeFragment, R.id.galleryFragment, R.id.myFragment,
            R.id.hallFragment, R.id.exhibitFragment, R.id.capsuleFragment);

    /** 어두운 배경이나 사진이 상태바 뒤까지 이어지는 화면. 여백은 화면이 직접 정한다. */
    private static final List<Integer> NIGHT_SCREENS =
            Arrays.asList(R.id.exhibitFragment, R.id.playerFragment);

    private ActivityMainBinding binding;
    private boolean night;
    private NavController nav;
    private NfcAdapter nfcAdapter;
    private volatile Consumer<Tag> tagHandler;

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
        NavigationUI.setupWithNavController(binding.tabBar, nav);
        nav.addOnDestinationChangedListener((controller, destination, args) -> {
            boolean isTab = TAB_SCREENS.contains(destination.getId());
            binding.tabBar.setVisibility(isTab ? View.VISIBLE : View.GONE);
            night = NIGHT_SCREENS.contains(destination.getId());
            WindowInsetsControllerCompat bars =
                    WindowCompat.getInsetsController(getWindow(), binding.main);
            bars.setAppearanceLightStatusBars(!night);
            bars.setAppearanceLightNavigationBars(!night);
            ViewCompat.requestApplyInsets(binding.main);
        });

        nfcAdapter = NfcAdapter.getDefaultAdapter(this);
        if (savedInstanceState == null) openTagFrom(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        openTagFrom(intent);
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

    private void openTagFrom(Intent intent) {
        String exhibitId = NfcTags.readExhibitId(intent);
        if (exhibitId != null) openTag(exhibitId);
    }

    private void openTag(String exhibitId) {
        NavDestination current = nav.getCurrentDestination();
        if (current != null && TAG_OPENS_FROM.contains(current.getId())) {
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
        boolean tabs = binding.tabBar.getVisibility() == View.VISIBLE;
        binding.tabBar.setPadding(0, 0, 0, tabs ? bars.bottom : 0);
        binding.main.setPadding(bars.left, bars.top, bars.right,
                tabs ? 0 : Math.max(bars.bottom, ime));
    }
}

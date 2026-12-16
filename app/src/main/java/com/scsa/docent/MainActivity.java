package com.scsa.docent;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.scsa.docent.databinding.ActivityMainBinding;
import com.scsa.docent.di.ServiceLocator;
import com.scsa.docent.ui.common.MeViewModel;

import java.util.Set;

/**
 * 단일 Activity. 화면 이동은 Navigation Component(nav_graph.xml)가 맡는다.
 * NFC 태그 수신은 ⑤ 단계에서 여기에 추가한다.
 */
public class MainActivity extends AppCompatActivity {

    /** 하단 탭이 보이는 화면 */
    private static final Set<Integer> TAB_DESTINATIONS =
            Set.of(R.id.homeFragment, R.id.galleryFragment, R.id.myFragment);
    /** 로그인 없이 보는 화면 */
    private static final Set<Integer> AUTH_DESTINATIONS =
            Set.of(R.id.splashFragment, R.id.loginFragment, R.id.signupFragment);

    private ActivityMainBinding binding;
    private NavController navController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager().findFragmentById(R.id.nav_host);
        navController = navHost.getNavController();
        NavigationUI.setupWithNavController(binding.bottomNav, navController);

        navController.addOnDestinationChangedListener((controller, destination, args) -> {
            int visibility = TAB_DESTINATIONS.contains(destination.getId()) ? View.VISIBLE : View.GONE;
            binding.bottomNav.setVisibility(visibility);
            binding.bottomNavDivider.setVisibility(visibility);
        });

        // 로그인이 만료되면(서버 401) 로그인 화면으로. 이미 로그인·가입 화면이면 그대로 둔다
        App.getInstance().getSessionExpired().observe(this, expired -> {
            if (!Boolean.TRUE.equals(expired)) return;
            App.getInstance().clearSessionExpired();
            new ViewModelProvider(this).get(MeViewModel.class).clear();
            if (navController.getCurrentDestination() != null
                    && !AUTH_DESTINATIONS.contains(navController.getCurrentDestination().getId())) {
                navController.navigate(R.id.action_global_login);
            }
        });
    }

    /** 로그아웃하거나 로그인이 만료되었을 때: 모든 화면을 지우고 로그인 화면으로 */
    public void goToLogin() {
        ServiceLocator.authRepository().logout();
        new ViewModelProvider(this).get(MeViewModel.class).clear();
        navController.navigate(R.id.action_global_login);
    }
}

package com.scsa.docent.ui.start;

import android.view.View;

import androidx.fragment.app.Fragment;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.scsa.docent.R;
import com.scsa.docent.di.ServiceLocator;

/** 1. 시작. 로고를 잠시 보여준 뒤 로그인 여부에 따라 다음 화면으로 넘어간다. */
public class StartFragment extends Fragment {
    private static final long SHOW_MS = 1500;

    private final Runnable goNext = this::goNext;

    public StartFragment() {
        super(R.layout.fragment_start);
    }

    @Override
    public void onResume() {
        super.onResume();
        requireView().postDelayed(goNext, SHOW_MS);
    }

    @Override
    public void onPause() {
        View view = getView();
        if (view != null) view.removeCallbacks(goNext);
        super.onPause();
    }

    private void goNext() {
        int next = ServiceLocator.authRepository().isLoggedIn() ? R.id.homeFragment : R.id.loginFragment;
        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(R.id.startFragment, true)
                .build();
        NavHostFragment.findNavController(this).navigate(next, null, options);
    }
}

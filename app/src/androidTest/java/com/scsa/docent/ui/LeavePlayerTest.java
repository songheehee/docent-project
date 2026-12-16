package com.scsa.docent.ui;

import static org.junit.Assume.assumeTrue;

import android.os.Bundle;
import android.os.SystemClock;

import androidx.navigation.Navigation;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.scsa.docent.BuildConfig;
import com.scsa.docent.MainActivity;
import com.scsa.docent.R;

import org.junit.Test;
import org.junit.runner.RunWith;

/** 재생하는 도중에 화면을 닫아도 앱이 꺼지지 않는지 확인한다. 예시 데이터로 실행한다. */
@RunWith(AndroidJUnit4.class)
public class LeavePlayerTest {
    @Test
    public void leavingWhilePlayingDoesNotCrash() {
        assumeTrue(BuildConfig.USE_FAKE);
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            SystemClock.sleep(3000);
            Bundle args = new Bundle();
            args.putString("exhibitId", "exhibit-summer");
            args.putString("memoryId", "summer-mom");
            scenario.onActivity(a -> Navigation.findNavController(a, R.id.nav_host)
                    .navigate(R.id.playerFragment, args));
            SystemClock.sleep(2500);
            scenario.onActivity(a -> Navigation.findNavController(a, R.id.nav_host).popBackStack());
            SystemClock.sleep(1000);
        }
    }
}

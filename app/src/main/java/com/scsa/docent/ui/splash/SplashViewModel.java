package com.scsa.docent.ui.splash;

import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.scsa.docent.data.model.User;
import com.scsa.docent.data.repository.AuthRepository;
import com.scsa.docent.data.repository.ResultCallback;
import com.scsa.docent.data.repository.UserRepository;
import com.scsa.docent.di.ServiceLocator;

/** 시작 화면: 로고를 잠깐 보여 주고 로그인 상태에 따라 홈 또는 로그인으로 */
public class SplashViewModel extends ViewModel {

    public enum Destination { LOGIN, HOME }

    private static final long MIN_SHOW_MS = 900;

    private final AuthRepository authRepository = ServiceLocator.authRepository();
    private final UserRepository userRepository = ServiceLocator.userRepository();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final MutableLiveData<Destination> destination = new MutableLiveData<>();
    private boolean started;

    public LiveData<Destination> getDestination() {
        return destination;
    }

    public void start() {
        if (started) return;
        started = true;
        long startAt = System.currentTimeMillis();

        if (!authRepository.isLoggedIn()) {
            postAfter(startAt, Destination.LOGIN);
            return;
        }
        // 저장된 토큰이 아직 유효한지 확인. 네트워크 오류면 일단 홈으로 (홈에서 다시 시도)
        userRepository.getMe(new ResultCallback<User>() {
            @Override
            public void onSuccess(User result) {
                postAfter(startAt, Destination.HOME);
            }

            @Override
            public void onError(Exception e) {
                postAfter(startAt, authRepository.isLoggedIn() ? Destination.HOME : Destination.LOGIN);
            }
        });
    }

    private void postAfter(long startAt, Destination d) {
        long wait = Math.max(0, MIN_SHOW_MS - (System.currentTimeMillis() - startAt));
        handler.postDelayed(() -> destination.setValue(d), wait);
    }

    @Override
    protected void onCleared() {
        handler.removeCallbacksAndMessages(null);
    }
}

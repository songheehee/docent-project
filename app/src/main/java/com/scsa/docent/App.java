package com.scsa.docent;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.scsa.docent.capsule.CapsuleAlarms;

/**
 * 앱 전역 객체 (AndroidManifest.xml 의 android:name=".App").
 * 로그인 토큰과 내 사용자 id 를 SharedPreferences 에 보관한다
 * → 앱을 껐다 켜도 로그인이 유지되고, NFC 태그로 앱이 켜져도 바로 전시품을 열 수 있다.
 */
public class App extends Application {

    private static final String PREFS = "remuse_prefs";
    private static final String KEY_TOKEN = "token";
    private static final String KEY_USER_ID = "userId";

    private static App instance;
    private SharedPreferences prefs;

    /** 서버가 401(로그인 만료)을 주면 true → MainActivity 가 로그인 화면으로 보낸다 */
    private final MutableLiveData<Boolean> sessionExpired = new MutableLiveData<>(false);

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        // 이름순으로 고정하면서 폐기한 전시관 방문 기록만 정리한다.
        if (!prefs.getBoolean("recent_hall_removed", false)) {
            new Thread(() -> {
                if (deleteSharedPreferences("recent_hall")) {
                    prefs.edit().putBoolean("recent_hall_removed", true).apply();
                }
            }, "remove-legacy-hall-history").start();
        }
    }

    public static App getInstance() {
        return instance;
    }

    public void saveLogin(String token, String userId) {
        prefs.edit().putString(KEY_TOKEN, token).putString(KEY_USER_ID, userId).apply();
        sessionExpired.postValue(false);
    }

    public String getToken() {
        return prefs.getString(KEY_TOKEN, null);
    }

    public String getUserId() {
        return prefs.getString(KEY_USER_ID, null);
    }

    public boolean isLoggedIn() {
        return getToken() != null;
    }

    public void logout() {
        prefs.edit().clear().apply();
        CapsuleAlarms.clear();
    }

    /** 로그인한 상태에서 401 을 받았을 때 (토큰 만료). 로그인 전 실패(비밀번호 틀림)는 무시 */
    public void expireSession() {
        if (!isLoggedIn()) return;
        logout();
        sessionExpired.postValue(true);
    }

    public LiveData<Boolean> getSessionExpired() {
        return sessionExpired;
    }

    public void clearSessionExpired() {
        sessionExpired.setValue(false);
    }
}

package com.scsa.docent;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;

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

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static App getInstance() {
        return instance;
    }

    public void saveLogin(String token, String userId) {
        prefs.edit().putString(KEY_TOKEN, token).putString(KEY_USER_ID, userId).apply();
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
    }
}

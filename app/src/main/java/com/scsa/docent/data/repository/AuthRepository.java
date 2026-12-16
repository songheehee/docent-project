package com.scsa.docent.data.repository;

import com.scsa.docent.data.model.User;

/** 이메일/비밀번호 가입·로그인. 로그인 토큰은 App(SharedPreferences)에 저장한다 */
public interface AuthRepository {

    boolean isLoggedIn();

    /** 로그인한 내 사용자 id (로그인 전이면 null) */
    String getMyUserId();

    /** 가입하면서 내 호칭(nickname)도 함께 정한다. 성공하면 바로 로그인 상태 */
    void signUp(String email, String password, String nickname, String name, ResultCallback<User> callback);

    void login(String email, String password, ResultCallback<User> callback);

    void logout();
}

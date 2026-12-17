package com.scsa.docent.data.repository;

import com.scsa.docent.data.model.User;

/** 이메일/비밀번호 가입·로그인. 로그인 토큰은 App(SharedPreferences)에 저장한다 */
public interface AuthRepository {

    boolean isLoggedIn();

    /** 로그인한 내 사용자 id (로그인 전이면 null) */
    String getMyUserId();

    /** 가입. 이름이 처음 호칭이 된다. 성공하면 바로 로그인 상태 */
    void signUp(String email, String password, String name, ResultCallback<User> callback);

    void login(String email, String password, ResultCallback<User> callback);

    void logout();

    /** 비밀번호 찾기: 가입한 이메일로 6자리 인증번호를 보낸다 */
    void sendResetCode(String email, ResultCallback<Void> callback);

    /** 비밀번호 찾기: 인증번호가 맞으면 새 비밀번호로 바꾼다 */
    void resetPassword(String email, String code, String newPassword, ResultCallback<Void> callback);
}

package com.scsa.docent.data.fake;

import com.scsa.docent.data.model.User;
import com.scsa.docent.data.repository.AuthRepository;
import com.scsa.docent.data.repository.ResultCallback;

public class FakeAuthRepository implements AuthRepository {
    private final FakeStore store;
    private final FakeExecutor executor = new FakeExecutor();
    /** 로그인 화면이 붙기 전까지는 로그인된 상태로 시작한다. */
    private boolean loggedIn = true;

    public FakeAuthRepository(FakeStore store) {
        this.store = store;
    }

    @Override
    public boolean isLoggedIn() {
        return loggedIn;
    }

    @Override
    public String getMyUserId() {
        return loggedIn ? FakeStore.ME : null;
    }

    @Override
    public void signUp(String email, String password, String name,
                       ResultCallback<User> callback) {
        executor.run(() -> {
            loggedIn = true;
            return store.updateProfile(name, name);
        }, callback);
    }

    @Override
    public void login(String email, String password, ResultCallback<User> callback) {
        executor.run(() -> {
            loggedIn = true;
            return store.getMe();
        }, callback);
    }

    @Override
    public void logout() {
        loggedIn = false;
    }

    @Override
    public void sendResetCode(String email, ResultCallback<Void> callback) {
        executor.run(() -> null, callback);
    }

    @Override
    public void resetPassword(String email, String code, String newPassword, ResultCallback<Void> callback) {
        executor.run(() -> null, callback);
    }
}

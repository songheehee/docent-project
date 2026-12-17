package com.scsa.docent.data.repository.remote;

import com.scsa.docent.App;
import com.scsa.docent.data.model.AuthRequests.LoginRequest;
import com.scsa.docent.data.model.AuthRequests.LoginResponse;
import com.scsa.docent.data.model.AuthRequests.ResetCodeRequest;
import com.scsa.docent.data.model.AuthRequests.ResetPasswordRequest;
import com.scsa.docent.data.model.AuthRequests.SignupRequest;
import com.scsa.docent.data.model.User;
import com.scsa.docent.data.repository.AuthRepository;
import com.scsa.docent.data.repository.ResultCallback;
import com.scsa.docent.network.ApiService;

public class RemoteAuthRepository implements AuthRepository {

    private final ApiService api;

    public RemoteAuthRepository(ApiService api) {
        this.api = api;
    }

    @Override
    public boolean isLoggedIn() {
        return App.getInstance().isLoggedIn();
    }

    @Override
    public String getMyUserId() {
        return App.getInstance().getUserId();
    }

    @Override
    public void signUp(String email, String password, String name, ResultCallback<User> callback) {
        RemoteCall.enqueue(api.signup(new SignupRequest(email, password, name)), saveLogin(callback));
    }

    @Override
    public void login(String email, String password, ResultCallback<User> callback) {
        RemoteCall.enqueue(api.login(new LoginRequest(email, password)), saveLogin(callback));
    }

    @Override
    public void logout() {
        App.getInstance().logout();
    }

    @Override
    public void sendResetCode(String email, ResultCallback<Void> callback) {
        RemoteCall.enqueue(api.sendResetCode(new ResetCodeRequest(email)), callback);
    }

    @Override
    public void resetPassword(String email, String code, String newPassword, ResultCallback<Void> callback) {
        RemoteCall.enqueue(api.resetPassword(new ResetPasswordRequest(email, code, newPassword)), callback);
    }

    /** 가입·로그인 성공 시 토큰과 내 id 를 저장하고 내 정보만 넘긴다 */
    private ResultCallback<LoginResponse> saveLogin(ResultCallback<User> callback) {
        return new ResultCallback<LoginResponse>() {
            @Override
            public void onSuccess(LoginResponse result) {
                App.getInstance().saveLogin(result.getToken(), result.getUser().getId());
                callback.onSuccess(result.getUser());
            }

            @Override
            public void onError(Exception e) {
                callback.onError(e);
            }
        };
    }
}

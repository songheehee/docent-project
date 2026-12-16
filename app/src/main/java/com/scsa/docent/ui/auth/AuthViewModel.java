package com.scsa.docent.ui.auth;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.scsa.docent.data.model.User;
import com.scsa.docent.data.repository.AuthRepository;
import com.scsa.docent.data.repository.ResultCallback;
import com.scsa.docent.di.ServiceLocator;
import com.scsa.docent.util.Event;
import com.scsa.docent.util.Resource;

/** 2 로그인·가입 (각 화면이 자기 ViewModel 인스턴스를 가진다) */
public class AuthViewModel extends ViewModel {

    private final AuthRepository authRepository = ServiceLocator.authRepository();
    private final MutableLiveData<Event<Resource<User>>> result = new MutableLiveData<>();

    public LiveData<Event<Resource<User>>> getResult() {
        return result;
    }

    public boolean isLoading() {
        Event<Resource<User>> e = result.getValue();
        return e != null && e.peek().isLoading();
    }

    public void login(String email, String password) {
        if (isLoading()) return;
        result.setValue(new Event<>(Resource.loading()));
        authRepository.login(email, password, callback());
    }

    public void signUp(String email, String password, String nickname, String name) {
        if (isLoading()) return;
        result.setValue(new Event<>(Resource.loading()));
        authRepository.signUp(email, password, nickname, name, callback());
    }

    private ResultCallback<User> callback() {
        return new ResultCallback<User>() {
            @Override
            public void onSuccess(User user) {
                result.setValue(new Event<>(Resource.success(user)));
            }

            @Override
            public void onError(Exception e) {
                result.setValue(new Event<>(Resource.error(e)));
            }
        };
    }
}

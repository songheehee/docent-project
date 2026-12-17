package com.scsa.docent.ui.auth;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.scsa.docent.data.repository.AuthRepository;
import com.scsa.docent.data.repository.ResultCallback;
import com.scsa.docent.di.ServiceLocator;
import com.scsa.docent.util.Event;
import com.scsa.docent.util.Resource;

/** 2-1 비밀번호 찾기: 인증번호 받기 → 번호와 새 비밀번호 입력 */
public class PasswordResetViewModel extends ViewModel {

    private final AuthRepository authRepository = ServiceLocator.authRepository();
    private final MutableLiveData<Event<Resource<Void>>> codeResult = new MutableLiveData<>();
    private final MutableLiveData<Event<Resource<Void>>> resetResult = new MutableLiveData<>();
    /** 인증번호를 한 번이라도 보냈으면 번호·새 비밀번호 칸을 보여준다 */
    private final MutableLiveData<Boolean> codeSent = new MutableLiveData<>(false);

    LiveData<Event<Resource<Void>>> getCodeResult() {
        return codeResult;
    }

    LiveData<Event<Resource<Void>>> getResetResult() {
        return resetResult;
    }

    LiveData<Boolean> getCodeSent() {
        return codeSent;
    }

    boolean isLoading() {
        return isLoading(codeResult) || isLoading(resetResult);
    }

    private static boolean isLoading(LiveData<Event<Resource<Void>>> data) {
        Event<Resource<Void>> e = data.getValue();
        return e != null && e.peek().isLoading();
    }

    void sendCode(String email) {
        if (isLoading()) return;
        codeResult.setValue(new Event<>(Resource.loading()));
        authRepository.sendResetCode(email, new ResultCallback<>() {
            @Override
            public void onSuccess(Void result) {
                codeSent.setValue(true);
                codeResult.setValue(new Event<>(Resource.success(null)));
            }

            @Override
            public void onError(Exception e) {
                codeResult.setValue(new Event<>(Resource.error(e)));
            }
        });
    }

    void reset(String email, String code, String newPassword) {
        if (isLoading()) return;
        resetResult.setValue(new Event<>(Resource.loading()));
        authRepository.resetPassword(email, code, newPassword, new ResultCallback<>() {
            @Override
            public void onSuccess(Void result) {
                resetResult.setValue(new Event<>(Resource.success(null)));
            }

            @Override
            public void onError(Exception e) {
                resetResult.setValue(new Event<>(Resource.error(e)));
            }
        });
    }
}

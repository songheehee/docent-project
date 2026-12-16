package com.scsa.docent.ui.my;

import android.app.Application;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.scsa.docent.R;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.data.model.User;
import com.scsa.docent.data.repository.HallRepository;
import com.scsa.docent.data.repository.ResultCallback;
import com.scsa.docent.data.repository.UserRepository;
import com.scsa.docent.di.ServiceLocator;
import com.scsa.docent.util.Event;
import com.scsa.docent.util.ImageUtil;
import com.scsa.docent.util.Resource;

import java.util.ArrayList;
import java.util.List;

/**
 * 9 내 호칭: 호칭·이름 저장, 프로필 사진 바꾸기/지우기, 참여한 전시관별 미리보기.
 * 저장에 성공하면 바뀐 User 를 돌려주고, 화면은 그것을 MeViewModel 에 넣어 다른 화면도 갱신한다.
 */
public class NicknameViewModel extends AndroidViewModel {

    private final UserRepository userRepository = ServiceLocator.userRepository();
    private final HallRepository hallRepository = ServiceLocator.hallRepository();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    /** 저장·사진 작업 결과. 성공 시 data = 바뀐 내 정보, 메시지는 문자열 리소스 id */
    private final MutableLiveData<Event<Resource<User>>> saveResult = new MutableLiveData<>();
    private final MutableLiveData<Integer> successMessage = new MutableLiveData<>();
    private final MutableLiveData<List<Hall>> halls = new MutableLiveData<>();

    public NicknameViewModel(@NonNull Application application) {
        super(application);
    }

    public LiveData<Event<Resource<User>>> getSaveResult() {
        return saveResult;
    }

    /** 마지막 성공 작업의 안내 문구 (R.string.*) */
    public LiveData<Integer> getSuccessMessage() {
        return successMessage;
    }

    public LiveData<List<Hall>> getHalls() {
        return halls;
    }

    public boolean isBusy() {
        Event<Resource<User>> e = saveResult.getValue();
        return e != null && e.peek().isLoading();
    }

    /** 전시관별 미리보기용 목록. 실패하면 빈 목록 (미리보기만 안 보인다) */
    public void loadHalls() {
        hallRepository.getMyHalls(new ResultCallback<List<Hall>>() {
            @Override
            public void onSuccess(List<Hall> result) {
                halls.setValue(result == null ? new ArrayList<>() : result);
            }

            @Override
            public void onError(Exception e) {
                halls.setValue(new ArrayList<>());
            }
        });
    }

    public void saveProfile(String nickname, String name) {
        if (isBusy()) return;
        saveResult.setValue(new Event<>(Resource.loading()));
        userRepository.updateProfile(nickname, name, callback(R.string.nickname_saved));
    }

    /** 갤러리에서 고른 사진을 줄여서 바로 올린다 */
    public void uploadPhoto(Uri uri) {
        if (isBusy()) return;
        saveResult.setValue(new Event<>(Resource.loading()));
        ImageUtil.IO.execute(() -> {
            try {
                byte[] jpeg = ImageUtil.toJpeg(getApplication(), uri, ImageUtil.PROFILE_MAX_SIDE);
                mainHandler.post(() -> userRepository.uploadPhoto(jpeg, callback(R.string.photo_saved)));
            } catch (Exception e) {
                mainHandler.post(() -> saveResult.setValue(new Event<>(Resource.error(
                        new Exception(getApplication().getString(R.string.photo_error))))));
            }
        });
    }

    public void deletePhoto() {
        if (isBusy()) return;
        saveResult.setValue(new Event<>(Resource.loading()));
        userRepository.deletePhoto(callback(R.string.photo_deleted));
    }

    private ResultCallback<User> callback(int messageRes) {
        return new ResultCallback<User>() {
            @Override
            public void onSuccess(User result) {
                successMessage.setValue(messageRes);
                saveResult.setValue(new Event<>(Resource.success(result)));
            }

            @Override
            public void onError(Exception e) {
                saveResult.setValue(new Event<>(Resource.error(e)));
            }
        };
    }
}

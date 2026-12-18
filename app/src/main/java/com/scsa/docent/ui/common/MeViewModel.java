package com.scsa.docent.ui.common;

import androidx.lifecycle.LiveData;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.scsa.docent.data.model.Member;
import com.scsa.docent.data.model.User;
import com.scsa.docent.data.repository.ResultCallback;
import com.scsa.docent.data.repository.UserRepository;
import com.scsa.docent.di.ServiceLocator;

/**
 * 로그인한 내 정보(내 호칭)를 여러 화면이 함께 쓴다.
 * Activity 범위로 만든다: new ViewModelProvider(requireActivity()).get(MeViewModel.class)
 * 내 호칭 화면에서 저장하면 setMe() 로 바로 반영되어 홈·마이 화면도 함께 바뀐다.
 */
public class MeViewModel extends ViewModel {

    private final UserRepository userRepository = ServiceLocator.userRepository();
    private final MutableLiveData<User> me = new MutableLiveData<>();
    private boolean loading;
    private final Map<String, List<Member>> members = new HashMap<>();
    private final MutableLiveData<String> photosReady = new MutableLiveData<>();
    private int session;

    public LiveData<String> photosReady() { return photosReady; }

    public String photoFor(String hallId, String userId, boolean mine) {
        User user = me.getValue();
        if (mine || (user != null && user.getId().equals(userId))) {
            return user == null ? null : user.getPhotoUrl();
        }
        if (hallId == null || userId == null || GuideSample.is(hallId)) return null;
        if (!members.containsKey(hallId)) {
            int requestSession = session;
            members.put(hallId, null);
            ServiceLocator.hallRepository().getMembers(hallId, new ResultCallback<>() {
                @Override public void onSuccess(List<Member> result) {
                    if (session != requestSession) return;
                    members.put(hallId, result);
                    photosReady.postValue(hallId);
                }

                @Override public void onError(Exception error) {
                    if (session == requestSession) members.remove(hallId);
                }
            });
        }
        List<Member> list = members.get(hallId);
        if (list != null) {
            for (Member member : list) {
                if (userId.equals(member.getUserId())) return memberPhoto(member);
            }
        }
        return null;
    }

    public LiveData<User> getMe() {
        return me;
    }

    public String memberPhoto(Member member) {
        User user = me.getValue();
        if (user != null && (member.isMe() || user.getId().equals(member.getUserId()))) {
            return user.getPhotoUrl();
        }
        return member.getPhotoUrl();
    }

    /** 처음 한 번 또는 다시 불러올 때 */
    public void refresh() {
        if (loading) return;
        loading = true;
        userRepository.getMe(new ResultCallback<User>() {
            @Override
            public void onSuccess(User result) {
                loading = false;
                me.setValue(result);
            }

            @Override
            public void onError(Exception e) {
                loading = false;   // 401 이면 MainActivity 가 로그인 화면으로 보낸다
            }
        });
    }

    public void loadIfNeeded() {
        if (me.getValue() == null) refresh();
    }

    public void setMe(User user) {
        me.setValue(user);
    }

    /** 전시관 호칭 칸에 적은 값. 비웠거나 기본 호칭과 같으면 기본 호칭을 쓰도록 null */
    public String hallNickname(String typed) {
        User user = me.getValue();
        return typed.isEmpty() || (user != null && typed.equals(user.getNickname())) ? null : typed;
    }

    public void clear() {
        session++;
        members.clear();
        me.setValue(null);
    }
}

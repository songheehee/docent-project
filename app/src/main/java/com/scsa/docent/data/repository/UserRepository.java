package com.scsa.docent.data.repository;

import com.scsa.docent.data.model.User;

/** 내 정보와 내 호칭. 호칭은 본인만 바꿀 수 있고 모든 전시관에 똑같이 보인다 */
public interface UserRepository {

    void getMe(ResultCallback<User> callback);

    void updateProfile(String nickname, String name, ResultCallback<User> callback);

    /** 프로필 사진 (JPEG 바이트) */
    void uploadPhoto(byte[] jpeg, ResultCallback<User> callback);

    void deletePhoto(ResultCallback<User> callback);
}

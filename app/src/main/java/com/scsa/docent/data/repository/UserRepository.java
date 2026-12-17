package com.scsa.docent.data.repository;

import com.scsa.docent.data.model.User;

/** 내 정보와 기본 호칭. 전시관별 호칭은 HallRepository 에서 바꾼다 */
public interface UserRepository {

    void getMe(ResultCallback<User> callback);

    /** 이름 바꾸기. 전시관별 호칭을 정하지 않은 곳에는 이름이 보인다 */
    void updateProfile(String name, ResultCallback<User> callback);

    /** 프로필 사진 (JPEG 바이트) */
    void uploadPhoto(byte[] jpeg, ResultCallback<User> callback);

    void deletePhoto(ResultCallback<User> callback);
}

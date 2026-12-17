package com.scsa.docent.data.model;

/**
 * 사용자 (서버 UserResponse 와 필드명이 같아야 Gson 이 자동으로 매핑합니다).
 * nickname = 기본 호칭 (예: 막내딸). 전시관별로 정한 호칭은 Hall.myNickname 에 있다.
 */
public class User {
    private String id;
    private String email;
    private String nickname;
    private String name;       // 예전 가입자는 null 일 수 있다
    private String photoUrl;   // 사진 API 주소 (없으면 null) → ApiClient.imageUrl() 로 Glide 에 넘긴다

    public User() {
    }

    public String getId() { return id; }
    public String getEmail() { return email; }
    public String getNickname() { return nickname; }
    public String getName() { return name; }
    public String getPhotoUrl() { return photoUrl; }
}

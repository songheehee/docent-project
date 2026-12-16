package com.scsa.docent.data.model;

/** 전시관 구성원 (서버 MemberResponse). 호칭은 각자 마이 탭에서 정한 users.nickname */
public class Member {
    private String userId;
    private String nickname;
    private String name;
    private String photoUrl;
    private String role;    // ADMIN / MEMBER
    private boolean me;     // 나인지

    public Member() {
    }

    public String getUserId() { return userId; }
    public String getNickname() { return nickname; }
    public String getName() { return name; }
    public String getPhotoUrl() { return photoUrl; }
    public String getRole() { return role; }
    public boolean isMe() { return me; }

    public boolean isAdmin() {
        return Hall.ROLE_ADMIN.equals(role);
    }
}

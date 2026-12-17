package com.scsa.docent.data.model;

/** 전시관 구성원 (서버 MemberResponse). nickname 은 이 전시관에서 보이는 호칭 */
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

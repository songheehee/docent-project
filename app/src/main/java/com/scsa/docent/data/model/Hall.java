package com.scsa.docent.data.model;

/** 전시관 (서버 HallResponse) */
public class Hall {
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_MEMBER = "MEMBER";

    private String id;
    private String name;
    private String category;     // 자유 입력 (기념관, 추모관, 우정관 ...)
    private String coverUrl;     // 대표 사진 API 주소 (없으면 null)
    private String inviteCode;   // 관리자에게만 내려옴 (MEMBER 는 null)
    private int memberCount;
    private int exhibitCount;
    private String myRole;       // ADMIN / MEMBER
    private String myNickname;   // 이 전시관에서만 쓰는 내 호칭 (기본 호칭을 쓰면 null)
    private String createdAt;

    public Hall() {
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getCoverUrl() { return coverUrl; }
    public String getInviteCode() { return inviteCode; }
    public int getMemberCount() { return memberCount; }
    public int getExhibitCount() { return exhibitCount; }
    public String getMyRole() { return myRole; }
    public String getMyNickname() { return myNickname; }
    public String getCreatedAt() { return createdAt; }

    public boolean isAdmin() {
        return ROLE_ADMIN.equals(myRole);
    }
}

package com.scsa.docent.data.model;

import java.text.Collator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 전시관 (서버 HallResponse) */
public class Hall {
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_MEMBER = "MEMBER";

    private String id;
    private String name;
    private String color;        // 표지 색 (ui.common.HallColors 의 키)
    private String inviteCode;   // 관리자에게만 내려옴 (MEMBER 는 null)
    private int memberCount;
    private int exhibitCount;
    private String myRole;       // ADMIN / MEMBER
    private String myNickname;   // 이 전시관에서만 쓰는 내 호칭 (기본 호칭을 쓰면 null)
    private String createdAt;

    public Hall() {
    }

    /** 이름 가나다순으로 정렬한 새 목록 */
    public static List<Hall> sortedByName(List<Hall> halls) {
        Collator korean = Collator.getInstance(Locale.KOREAN);
        List<Hall> sorted = new ArrayList<>(halls);
        sorted.sort((a, b) -> korean.compare(a.name, b.name));
        return sorted;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getColor() { return color; }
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

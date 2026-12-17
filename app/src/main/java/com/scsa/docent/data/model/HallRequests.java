package com.scsa.docent.data.model;

/** 전시관 관련 요청/응답 */
public final class HallRequests {

    private HallRequests() {
    }

    /** 전시관 이름·성격 수정 (ADMIN) */
    public static class HallInfoRequest {
        private final String name;
        private final String category;

        public HallInfoRequest(String name, String category) {
            this.name = name;
            this.category = category;
        }
    }

    /** 관리자 지정/해제 (ADMIN) */
    public static class RoleRequest {
        private final String role;

        public RoleRequest(String role) {
            this.role = role;
        }
    }

    /** 이 전시관에서의 내 호칭. null 이면 기본 호칭을 쓴다 */
    public static class NicknameRequest {
        private final String nickname;

        public NicknameRequest(String nickname) {
            this.nickname = nickname;
        }
    }

    /** 초대 코드로 찾은 전시관 미리보기 (구성원이 아니어도 볼 수 있는 정보만) */
    public static class InvitePreview {
        private String hallId;
        private String hallName;
        private String category;
        private int memberCount;
        private boolean alreadyMember;

        public String getHallId() { return hallId; }
        public String getHallName() { return hallName; }
        public String getCategory() { return category; }
        public int getMemberCount() { return memberCount; }
        public boolean isAlreadyMember() { return alreadyMember; }
    }
}

package com.scsa.docent.data.model;

/** 전시관 관련 요청/응답 */
public final class HallRequests {

    private HallRequests() {
    }

    /** 앱에서는 전시관 종류를 쓰지 않지만 서버에는 꼭 보내야 해서 모두 같은 값을 보낸다. */
    public static final String DEFAULT_CATEGORY = "전시관";

    /** 전시관 이름 수정 (ADMIN) */
    public static class HallInfoRequest {
        private final String name;
        private final String category = DEFAULT_CATEGORY;

        public HallInfoRequest(String name) {
            this.name = name;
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
        private int memberCount;
        private boolean alreadyMember;

        public String getHallId() { return hallId; }
        public String getHallName() { return hallName; }
        public int getMemberCount() { return memberCount; }
        public boolean isAlreadyMember() { return alreadyMember; }
    }
}

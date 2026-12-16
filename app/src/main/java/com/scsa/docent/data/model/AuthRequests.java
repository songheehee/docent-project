package com.scsa.docent.data.model;

/** 가입·로그인·내 호칭 요청/응답 (서버 AuthController, UserController 의 DTO 와 필드명이 같다) */
public final class AuthRequests {

    private AuthRequests() {
    }

    public static class SignupRequest {
        private final String email;
        private final String password;
        private final String nickname;
        private final String name;

        public SignupRequest(String email, String password, String nickname, String name) {
            this.email = email;
            this.password = password;
            this.nickname = nickname;
            this.name = name;
        }
    }

    public static class LoginRequest {
        private final String email;
        private final String password;

        public LoginRequest(String email, String password) {
            this.email = email;
            this.password = password;
        }
    }

    /** 가입·로그인 성공 시: 토큰 + 내 정보 */
    public static class LoginResponse {
        private String token;
        private User user;

        public String getToken() { return token; }
        public User getUser() { return user; }
    }

    /** 내 호칭·이름 바꾸기 */
    public static class ProfileRequest {
        private final String nickname;
        private final String name;

        public ProfileRequest(String nickname, String name) {
            this.nickname = nickname;
            this.name = name;
        }
    }
}

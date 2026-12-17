package com.scsa.docent.data.model;

/** 가입·로그인·내 호칭 요청/응답 (서버 AuthController, UserController 의 DTO 와 필드명이 같다) */
public final class AuthRequests {

    private AuthRequests() {
    }

    public static class SignupRequest {
        private final String email;
        private final String password;
        private final String name;

        public SignupRequest(String email, String password, String name) {
            this.email = email;
            this.password = password;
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

    /** 이름 바꾸기 */
    public static class ProfileRequest {
        private final String name;

        public ProfileRequest(String name) {
            this.name = name;
        }
    }

    /** 비밀번호 찾기: 인증번호 받기 */
    public static class ResetCodeRequest {
        private final String email;

        public ResetCodeRequest(String email) {
            this.email = email;
        }
    }

    /** 비밀번호 찾기: 새 비밀번호로 바꾸기 */
    public static class ResetPasswordRequest {
        private final String email;
        private final String code;
        private final String newPassword;

        public ResetPasswordRequest(String email, String code, String newPassword) {
            this.email = email;
            this.code = code;
            this.newPassword = newPassword;
        }
    }
}

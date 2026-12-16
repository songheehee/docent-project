package com.scsa.docent.data.model;

/** 서버 실패 응답 {"status":403, "error":"FORBIDDEN", "message":"..."} — message 를 화면에 그대로 보여 준다 */
public class ErrorResponse {
    private int status;
    private String error;
    private String message;

    public int getStatus() { return status; }
    public String getError() { return error; }
    public String getMessage() { return message; }
}

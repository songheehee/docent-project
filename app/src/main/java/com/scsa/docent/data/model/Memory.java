package com.scsa.docent.data.model;

/**
 * 추억 (서버 MemoryResponse). 전시품에 남긴 목소리·소리 녹음.
 * authorNickname: 구성원이면 그 사람의 호칭, 방문자면 방문자가 입력한 이름
 */
public class Memory {
    public static final String TYPE_VOICE = "VOICE";
    public static final String TYPE_SOUND = "SOUND";
    public static final String TYPE_IMPORTED = "IMPORTED";

    /** 녹음 최대 길이 3분 */
    public static final long MAX_DURATION_MS = 3 * 60 * 1000L;

    private String id;
    private String exhibitId;
    private String exhibitTitle;
    private String hallId;
    private String authorId;
    private String authorNickname;
    private String authorPhotoUrl;
    private boolean visitor;      // 방문자가 남김 → 목록에 "방문자" 표시
    private String title;         // 선택
    private long durationMs;
    private String type;          // VOICE / SOUND / IMPORTED
    private String audioUrl;      // 음성 API 주소 (구성원 + 잠금 아님일 때만 받을 수 있음)
    private boolean mine;
    private String createdAt;

    public Memory() {
    }

    public String getId() { return id; }
    public String getExhibitId() { return exhibitId; }
    public String getExhibitTitle() { return exhibitTitle; }
    public String getHallId() { return hallId; }
    public String getAuthorId() { return authorId; }
    public String getAuthorNickname() { return authorNickname; }
    public String getAuthorPhotoUrl() { return authorPhotoUrl; }
    public boolean isVisitor() { return visitor; }
    public String getTitle() { return title; }
    public long getDurationMs() { return durationMs; }
    public String getType() { return type; }
    public String getAudioUrl() { return audioUrl; }
    public boolean isMine() { return mine; }
    public String getCreatedAt() { return createdAt; }

    /** 제목 수정 요청 */
    public static class TitleRequest {
        private final String title;

        public TitleRequest(String title) {
            this.title = title;
        }
    }
}

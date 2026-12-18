package com.scsa.docent.data.model;


/**
 * 전시품 (서버 ExhibitResponse).
 * 잠금 여부·남은 일수·추억 개수는 서버가 계산해서 내려 준다 (타임캡슐은 서버 시간 기준).
 */
public class Exhibit {
    private String id;
    private String hallId;
    private String title;
    private String description;
    private String photoUrl;          // 원본 사진 API (타임캡슐 잠금이면 null)
    private String blurPhotoUrl;      // 흐린 사진 API (잠금 화면용)
    private boolean privateExhibit;   // 나만보기
    private boolean mine;             // 내가 올림
    private String openDate;          // 타임캡슐 공개일 "yyyy-MM-dd" (없으면 null)
    private String openTime;          // 열리는 시각 "HH:mm" (없으면 null)
    private String recipientId;       // 받는 사람
    private boolean locked;           // 나에게 잠겨 있음
    private long daysLeft;            // 공개까지 남은 일수
    private long memoryCount;
    private String createdAt;

    public Exhibit() {
    }

    public String getId() { return id; }
    public String getHallId() { return hallId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getPhotoUrl() { return photoUrl; }
    public String getBlurPhotoUrl() { return blurPhotoUrl; }
    public boolean isPrivateExhibit() { return privateExhibit; }
    public boolean isMine() { return mine; }
    public String getOpenDate() { return openDate; }
    public String getOpenTime() { return openTime; }
    public String getRecipientId() { return recipientId; }
    public boolean isLocked() { return locked; }
    public long getDaysLeft() { return daysLeft; }
    public long getMemoryCount() { return memoryCount; }
    public String getCreatedAt() { return createdAt; }
}

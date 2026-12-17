package com.scsa.docent.data.model;

import java.util.ArrayList;
import java.util.List;

/** 전시품 관련 요청/응답 */
public final class ExhibitRequests {

    private ExhibitRequests() {
    }

    /**
     * 전시품 등록·수정에 쓰는 값 (등록은 사진과 함께 multipart 로 보낸다).
     * openDate 가 있으면 타임캡슐, recipientId 가 있으면 그 사람에게만 잠긴다.
     */
    public static class ExhibitForm {
        public String title;
        public String description;
        public String kind = Exhibit.KIND_PHOTO;
        public boolean privateExhibit;
        public String openDate;       // "yyyy-MM-dd" 또는 null
        public String recipientId;    // 또는 null
        public List<String> subjectUserIds = new ArrayList<>();  // 주인공 중 구성원
        public List<String> subjectIds = new ArrayList<>();      // 주인공 중 subjects
    }

    /** 방문자 화면 (서버 VisitResponse) */
    public static class Visit {
        private String title;
        private String photoUrl;        // 나만보기·잠긴 타임캡슐이면 null
        private int memoryCount;
        private List<Memory> memories;  // 내가 방문자로 남긴 추억, 최신순

        public String getTitle() { return title; }
        public String getPhotoUrl() { return photoUrl; }
        public int getMemoryCount() { return memoryCount; }
        public List<Memory> getMemories() { return memories; }
    }

    /**
     * NFC 태그로 들어왔을 때 어느 화면을 열지 (서버 EntryResponse).
     *   MEMBER  → 전시품 화면 (locked 면 타임캡슐 잠금 화면)
     *   VISITOR → 추억 남기기(방문자) 화면. 나머지는 Visit 으로 받는다
     */
    public static class ExhibitEntry {
        public static final String MODE_MEMBER = "MEMBER";
        public static final String MODE_VISITOR = "VISITOR";

        private String mode;
        private String hallId;
        private String exhibitId;
        private String title;
        private boolean locked;

        public String getMode() { return mode; }
        public String getHallId() { return hallId; }
        public String getExhibitId() { return exhibitId; }
        public String getTitle() { return title; }
        public boolean isLocked() { return locked; }

        public boolean isMember() {
            return MODE_MEMBER.equals(mode);
        }
    }
}

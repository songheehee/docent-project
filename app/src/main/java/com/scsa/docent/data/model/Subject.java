package com.scsa.docent.data.model;

/**
 * 앱을 쓰지 않는 주인공 (떠나보낸 분, 반려동물). 서버 SubjectResponse.
 * "고인" 같은 표시 없이 함께한 기간만 보여 준다.
 */
public class Subject {
    private String id;
    private String name;
    private String periodStart;  // "yyyy-MM-dd" (선택)
    private String periodEnd;    // "yyyy-MM-dd" (선택)
    private String photoUrl;

    public Subject() {
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getPeriodStart() { return periodStart; }
    public String getPeriodEnd() { return periodEnd; }
    public String getPhotoUrl() { return photoUrl; }
}

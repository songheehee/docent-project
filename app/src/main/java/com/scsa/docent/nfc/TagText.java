package com.scsa.docent.nfc;

/**
 * 태그에 적는 글. docent:{hallId}:{exhibitId}
 * 개인 정보는 담지 않는다.
 */
public final class TagText {
    private static final String PREFIX = "docent:";

    private TagText() {
    }

    public static String of(String hallId, String exhibitId) {
        return PREFIX + hallId + ":" + exhibitId;
    }

    /** 리뮤즈 태그가 아니면 null */
    public static String exhibitId(String text) {
        if (text == null || !text.startsWith(PREFIX)) return null;
        String[] parts = text.split(":", -1);
        if (parts.length != 3 || parts[1].isEmpty() || parts[2].isEmpty()) return null;
        return parts[2];
    }
}

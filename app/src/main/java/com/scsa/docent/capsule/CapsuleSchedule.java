package com.scsa.docent.capsule;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/** 열릴 때 알릴 타임캡슐 목록의 계산. 시각은 서버와 같은 한국 시간으로 센다. */
final class CapsuleSchedule {
    static final ZoneId ZONE = ZoneId.of("Asia/Seoul");

    static final class Capsule {
        String exhibitId;
        String title;
        String openDate;
        /** HH:mm. 예전에 저장한 목록이나 시각이 없는 타임캡슐은 null 이고 그날 00:00 에 열린다 */
        String openTime;

        Capsule(String exhibitId, String title, String openDate, String openTime) {
            this.exhibitId = exhibitId;
            this.title = title;
            this.openDate = openDate;
            this.openTime = openTime;
        }

        LocalDateTime openAt() {
            return LocalDate.parse(openDate).atTime(openTime == null ? LocalTime.MIDNIGHT : LocalTime.parse(openTime));
        }

        boolean isOpen(LocalDateTime now) {
            return !openAt().isAfter(now);
        }
    }

    private CapsuleSchedule() {
    }

    /** 새로 받은 목록으로 바꾼다. 열렸지만 아직 알리지 못한 것은 남기고, 이미 알린 것은 다시 넣지 않는다. */
    static List<Capsule> merge(List<Capsule> saved, List<Capsule> locked, LocalDateTime now) {
        List<Capsule> result = open(saved, now);
        for (Capsule c : locked) if (!c.isOpen(now)) result.add(c);
        return result;
    }

    static List<Capsule> open(List<Capsule> capsules, LocalDateTime now) {
        List<Capsule> result = new ArrayList<>();
        for (Capsule c : capsules) if (c.isOpen(now)) result.add(c);
        return result;
    }

    /** 가장 먼저 열리는 때. 없으면 -1 */
    static long nextOpening(List<Capsule> capsules) {
        LocalDateTime first = null;
        for (Capsule c : capsules) {
            LocalDateTime at = c.openAt();
            if (first == null || at.isBefore(first)) first = at;
        }
        return first == null ? -1 : first.atZone(ZONE).toInstant().toEpochMilli();
    }
}

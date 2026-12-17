package com.scsa.docent.capsule;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/** 열리는 날 알릴 타임캡슐 목록의 계산. 날짜는 서버와 같은 한국 날짜로 센다. */
final class CapsuleSchedule {
    static final ZoneId ZONE = ZoneId.of("Asia/Seoul");

    static final class Capsule {
        String exhibitId;
        String title;
        String openDate;

        Capsule(String exhibitId, String title, String openDate) {
            this.exhibitId = exhibitId;
            this.title = title;
            this.openDate = openDate;
        }

        boolean isOpen(LocalDate today) {
            return !LocalDate.parse(openDate).isAfter(today);
        }
    }

    private CapsuleSchedule() {
    }

    /** 새로 받은 목록으로 바꾼다. 열렸지만 아직 알리지 못한 것은 남기고, 이미 알린 것은 다시 넣지 않는다. */
    static List<Capsule> merge(List<Capsule> saved, List<Capsule> locked, LocalDate today) {
        List<Capsule> result = open(saved, today);
        for (Capsule c : locked) if (!c.isOpen(today)) result.add(c);
        return result;
    }

    static List<Capsule> open(List<Capsule> capsules, LocalDate today) {
        List<Capsule> result = new ArrayList<>();
        for (Capsule c : capsules) if (c.isOpen(today)) result.add(c);
        return result;
    }

    /** 가장 먼저 열리는 날의 00:00. 없으면 -1 */
    static long nextOpening(List<Capsule> capsules) {
        LocalDate first = null;
        for (Capsule c : capsules) {
            LocalDate date = LocalDate.parse(c.openDate);
            if (first == null || date.isBefore(first)) first = date;
        }
        return first == null ? -1 : first.atStartOfDay(ZONE).toInstant().toEpochMilli();
    }
}

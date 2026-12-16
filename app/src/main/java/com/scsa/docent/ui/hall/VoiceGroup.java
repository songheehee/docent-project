package com.scsa.docent.ui.hall;

import com.scsa.docent.data.model.Memory;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 목소리 탭의 사람별 추억 묶음. 방문자 추억은 userId 가 null 인 묶음 하나로 모은다. */
final class VoiceGroup {
    final String userId;
    final String name;
    final List<Memory> memories;

    VoiceGroup(String userId, String name, List<Memory> memories) {
        this.userId = userId;
        this.name = name;
        this.memories = memories;
    }

    int exhibitCount() {
        Set<String> ids = new HashSet<>();
        for (Memory m : memories) ids.add(m.getExhibitId());
        return ids.size();
    }
}

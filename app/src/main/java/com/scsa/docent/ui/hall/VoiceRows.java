package com.scsa.docent.ui.hall;

import com.scsa.docent.data.model.Memory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** 목소리 탭에 보여줄 줄 목록을 만든다. */
final class VoiceRows {
    static final String VISITOR_KEY = "visitors";

    /** 사람 줄이면 memory 가 null, 펼친 사람 아래의 추억 줄이면 값이 있다. */
    static final class Row {
        final VoiceGroup group;
        final Memory memory;
        final boolean isMe;
        final boolean expanded;

        Row(VoiceGroup group, Memory memory, boolean isMe, boolean expanded) {
            this.group = group;
            this.memory = memory;
            this.isMe = isMe;
            this.expanded = expanded;
        }
    }

    private VoiceRows() {
    }

    /** 전시관의 추억을 남긴 사람별로 묶는다. */
    static List<VoiceGroup> group(List<Memory> memories) {
        Map<String, VoiceGroup> groups = new LinkedHashMap<>();
        for (Memory m : memories) {
            String userId = m.isVisitor() ? null : m.getAuthorId();
            groups.computeIfAbsent(userId, id -> new VoiceGroup(
                    id, m.getAuthorNickname(), new ArrayList<>())).memories.add(m);
        }
        return new ArrayList<>(groups.values());
    }

    /** 순서는 다른 구성원, 나, 방문자. */
    static List<Row> build(List<VoiceGroup> groups, String myId, String expandedKey) {
        List<Row> others = new ArrayList<>();
        List<Row> mine = new ArrayList<>();
        List<Row> visitors = new ArrayList<>();
        for (VoiceGroup group : groups) {
            boolean isMe = Objects.equals(group.userId, myId);
            boolean expanded = keyOf(group).equals(expandedKey);
            List<Row> target = isMe ? mine : group.userId == null ? visitors : others;
            target.add(new Row(group, null, isMe, expanded));
            if (expanded) {
                for (Memory m : group.memories) target.add(new Row(group, m, isMe, true));
            }
        }
        others.addAll(mine);
        others.addAll(visitors);
        return others;
    }

    static String keyOf(VoiceGroup group) {
        return group.userId == null ? VISITOR_KEY : group.userId;
    }

    /** 추억을 남긴 방문자 이름. 같은 이름은 한 번만 센다. */
    static List<String> visitorNames(VoiceGroup group) {
        Set<String> names = new LinkedHashSet<>();
        for (Memory m : group.memories) names.add(m.getAuthorNickname());
        return new ArrayList<>(names);
    }
}

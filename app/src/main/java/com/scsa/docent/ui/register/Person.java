package com.scsa.docent.ui.register;

import com.scsa.docent.data.model.Member;
import com.scsa.docent.data.model.Subject;

/** 주인공으로 고를 수 있는 사람. 전시관 구성원이거나 앱을 쓰지 않는 주인공이다. */
final class Person {
    final String id;
    final String name;
    final boolean isMember;

    Person(Member member) {
        id = member.getUserId();
        name = member.getNickname();
        isMember = true;
    }

    Person(Subject subject) {
        id = subject.getId();
        name = subject.getName();
        isMember = false;
    }
}

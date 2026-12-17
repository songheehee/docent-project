package com.scsa.docent.ui.common;

import com.google.gson.Gson;
import com.scsa.docent.App;
import com.scsa.docent.R;
import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.data.model.Memory;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** 사용 가이드에서 보여 줄 예시 전시관. 아직 전시관이 없는 사람도 볼 수 있고, 서버에는 아무것도 남지 않는다. */
public final class GuideSample {
    public static final String ID = "guide-sample";
    private static final Gson GSON = new Gson();

    private GuideSample() {
    }

    public static boolean is(String id) {
        return ID.equals(id);
    }

    public static Hall hall() {
        return GSON.fromJson("{id:'" + ID + "',name:'우리 가족의 이야기',color:'ssuk',"
                + "memberCount:4,exhibitCount:1,myRole:'ADMIN'}", Hall.class);
    }

    public static Exhibit exhibit() {
        String photo = "android.resource://" + App.getInstance().getPackageName()
                + "/" + R.drawable.sample_summer;
        return GSON.fromJson("{id:'" + ID + "',hallId:'" + ID + "',title:'우리의 여름날',"
                + "description:'다 같이 떠난 여름 여행',photoUrl:'" + photo + "',mine:true,"
                + "memoryCount:2,createdAt:'2026-08-15T10:00:00'}", Exhibit.class);
    }

    public static List<Exhibit> exhibits() {
        return Collections.singletonList(exhibit());
    }

    public static List<Memory> memories() {
        return Arrays.asList(memory("1", "엄마", "바다에서 먹은 수박", 42000),
                memory("2", "할아버지", "처음 본 파도", 65000));
    }

    private static Memory memory(String id, String name, String title, long durationMs) {
        return GSON.fromJson("{id:'" + ID + id + "',exhibitId:'" + ID + "',authorNickname:'" + name
                + "',title:'" + title + "',durationMs:" + durationMs
                + ",createdAt:'2026-08-16T10:00:00'}", Memory.class);
    }
}

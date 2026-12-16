package com.scsa.docent.nfc;

import android.os.Bundle;

import androidx.navigation.NavBackStackEntry;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.NavOptions;

import com.scsa.docent.R;
import com.scsa.docent.data.model.ExhibitRequests.ExhibitEntry;

/** 태그에서 읽은 전시품으로 화면을 옮긴다. */
public final class TagNavigation {
    private TagNavigation() {
    }

    /** 전시품을 확인하러 간다. 로그인한 상태에서만 부른다. */
    public static void open(NavController nav, String exhibitId) {
        NavDestination current = nav.getCurrentDestination();
        int currentId = current == null ? 0 : current.getId();
        if (currentId == R.id.splashFragment) {
            // 전시품에서 뒤로 가면 홈이 나오도록 먼저 깔아 둔다
            nav.navigate(R.id.homeFragment, null, replacing(currentId));
        } else if (currentId == R.id.exhibitFragment || currentId == R.id.capsuleFragment) {
            // 태그에 폰을 계속 대고 있으면 같은 전시품이 다시 읽힌다
            NavBackStackEntry entry = nav.getCurrentBackStackEntry();
            Bundle shown = entry == null ? null : entry.getArguments();
            if (shown != null && exhibitId.equals(shown.getString("exhibitId"))) return;
            // 액자를 옮겨 가며 대도 전시품 화면이 겹겹이 쌓이지 않게 한다
            nav.popBackStack();
        }
        nav.navigate(R.id.nfcReadFragment, args(exhibitId), replacing(R.id.nfcReadFragment));
    }

    /** 서버가 알려준 접근 상태에 맞는 화면을 연다. */
    public static void openEntry(NavController nav, ExhibitEntry entry) {
        int destination = !entry.isMember() ? R.id.visitorFragment
                : entry.isLocked() ? R.id.capsuleFragment : R.id.exhibitFragment;
        Bundle args = args(entry.getExhibitId());
        // 방문자는 전시품을 조회할 수 없어 여기서 받은 제목만 보여준다
        if (!entry.isMember()) args.putString("title", entry.getTitle());
        nav.navigate(destination, args, replacing(R.id.nfcReadFragment));
    }

    private static Bundle args(String exhibitId) {
        Bundle args = new Bundle();
        args.putString("exhibitId", exhibitId);
        return args;
    }

    private static NavOptions replacing(int destination) {
        return new NavOptions.Builder().setPopUpTo(destination, true).build();
    }
}

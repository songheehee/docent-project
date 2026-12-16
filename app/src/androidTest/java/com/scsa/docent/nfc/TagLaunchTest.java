package com.scsa.docent.nfc;

import static org.junit.Assert.*;

import android.content.Context;
import android.content.Intent;
import android.nfc.NdefMessage;
import android.nfc.NfcAdapter;
import android.os.SystemClock;

import androidx.navigation.NavDestination;
import androidx.navigation.Navigation;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.scsa.docent.MainActivity;
import com.scsa.docent.R;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/** 태그를 댔을 때 시스템이 보내는 것과 같은 인텐트로 앱을 열어 알맞은 화면이 뜨는지 확인한다. */
@RunWith(AndroidJUnit4.class)
public class TagLaunchTest {
    private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();

    private Intent tagIntent(String exhibitId) {
        return new Intent(context, MainActivity.class)
                .setAction(NfcAdapter.ACTION_NDEF_DISCOVERED)
                .setType("text/plain")
                .putExtra(NfcAdapter.EXTRA_NDEF_MESSAGES,
                        new NdefMessage[]{NfcTags.message("hall", exhibitId)});
    }

    private void assertOpens(String exhibitId, int expected) {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(tagIntent(exhibitId))) {
            AtomicInteger current = new AtomicInteger();
            long deadline = SystemClock.uptimeMillis() + 5000;
            while (current.get() != expected && SystemClock.uptimeMillis() < deadline) {
                SystemClock.sleep(100);
                scenario.onActivity(a -> {
                    NavDestination d = Navigation.findNavController(a, R.id.nav_host)
                            .getCurrentDestination();
                    current.set(d == null ? 0 : d.getId());
                });
            }
            assertEquals(context.getResources().getResourceName(expected),
                    context.getResources().getResourceName(current.get()));
        }
    }

    @Test
    public void memberOpensExhibit() {
        assertOpens("exhibit-summer", R.id.exhibitFragment);
    }

    @Test
    public void lockedOpensCapsule() {
        assertOpens("exhibit-letter", R.id.capsuleFragment);
    }

    @Test
    public void visitorOpensVisitorScreen() {
        assertOpens("exhibit-graduation", R.id.visitorFragment);
    }

    @Test
    public void othersPrivateExhibitOpensVisitorScreen() {
        assertOpens("exhibit-secret", R.id.visitorFragment);
    }

    @Test
    public void unknownExhibitStaysOnReadScreen() {
        assertOpens("no-such-exhibit", R.id.nfcReadFragment);
    }

    /** NTAG213 의 사용자 메모리는 144바이트이고, NDEF 앞뒤 표시에 3바이트를 쓴다. */
    @Test
    public void messageWithUuidsFitsNtag213() {
        String uuid = UUID.randomUUID().toString();
        assertTrue(NfcTags.message(uuid, uuid).getByteArrayLength() <= 144 - 3);
    }
}

package com.scsa.docent.audio;

import android.app.PendingIntent;
import android.content.Intent;

import androidx.annotation.Nullable;
import androidx.media3.common.Player;
import androidx.media3.session.MediaSession;
import androidx.media3.session.MediaSessionService;

import com.scsa.docent.MainActivity;

/**
 * 앱을 내리거나 화면을 꺼도 추억이 이어 재생되게 하고,
 * 알림창·잠금 화면·블루투스 이어폰에서 재생/멈춤/다음을 누를 수 있게 한다.
 */
public class PlaybackService extends MediaSessionService {
    private MediaSession session;

    @Override
    public void onCreate() {
        super.onCreate();
        // 알림을 누르면 앱으로 돌아온다
        Intent open = new Intent(this, MainActivity.class)
                .setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent activity = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        session = new MediaSession.Builder(this, Playback.get().getSessionPlayer())
                .setSessionActivity(activity)
                .build();
    }

    @Nullable
    @Override
    public MediaSession onGetSession(MediaSession.ControllerInfo controllerInfo) {
        return session;
    }

    /** 최근 앱에서 지웠을 때 듣고 있지 않았으면 같이 끝낸다. */
    @Override
    public void onTaskRemoved(@Nullable Intent rootIntent) {
        Player player = session.getPlayer();
        if (!player.getPlayWhenReady() || player.getMediaItemCount() == 0) stopSelf();
    }

    @Override
    public void onDestroy() {
        // 플레이어는 Playback 이 계속 갖고 있으므로 세션만 닫는다
        session.release();
        session = null;
        super.onDestroy();
    }
}

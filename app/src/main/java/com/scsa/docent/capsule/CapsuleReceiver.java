package com.scsa.docent.capsule;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 알람이 울렸거나, 알람이 지워지는 때(폰을 다시 켬, 앱을 새로 설치함)에 불린다. */
public class CapsuleReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (!CapsuleAlarms.notifyTest(intent)) CapsuleAlarms.notifyOpened();
    }
}

package com.scsa.docent.capsule;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.gson.Gson;
import com.scsa.docent.App;
import com.scsa.docent.MainActivity;
import com.scsa.docent.R;
import com.scsa.docent.capsule.CapsuleSchedule.Capsule;
import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.data.repository.ResultCallback;
import com.scsa.docent.di.ServiceLocator;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 타임캡슐이 열리는 때(날짜와 시각)에 알린다.
 * 잠긴 타임캡슐 목록을 폰에 저장해 두고 가장 이른 때에 알람을 하나만 맞추므로, 그 시각에 서버가 꺼져 있어도 울린다.
 * 모든 메서드는 메인 스레드에서 부른다.
 */
public final class CapsuleAlarms {
    private static final String PREFS = "capsule_alarms";
    private static final String KEY_CAPSULES = "capsules";
    private static final String KEY_ASKED = "askedPermission";
    private static final String CHANNEL = "capsule_open";
    private static final String ACTION_OPEN = "com.scsa.docent.OPEN_CAPSULE";
    private static final String EXTRA_EXHIBIT = "exhibitId";
    private static final String EXTRA_TITLE = "title";
    private static final String ACTION_TEST = "com.scsa.docent.TEST_CAPSULE";
    private static final long TEST_DELAY_MS = 30_000;
    private static final int SYNC_JOB = 1;
    /** 서버와 같은 한국 시간 */
    public static final ZoneId ZONE = CapsuleSchedule.ZONE;

    /** 알림 권한을 물어볼 때가 되었는지: 기다리는 타임캡슐이 있는데 아직 묻지 않았다 */
    private static final MutableLiveData<Boolean> needsPermission = new MutableLiveData<>(false);
    /** 마지막으로 시작한 sync 만 결과를 저장한다. 로그아웃해도 바뀐다 */
    private static int latestSync;

    private CapsuleAlarms() {
    }

    public static LiveData<Boolean> getNeedsPermission() {
        return needsPermission;
    }

    public static void permissionAsked() {
        prefs().edit().putBoolean(KEY_ASKED, true).apply();
        needsPermission.setValue(false);
    }

    // ---- 목록 맞추기 ----

    public static void sync() {
        sync(() -> {
        });
    }

    /** 내 전시관들의 잠긴 타임캡슐을 서버에서 받아 알람을 다시 맞춘다. 실패하면 전에 맞춘 알람을 그대로 둔다. */
    static void sync(Runnable onDone) {
        int id = ++latestSync;
        if (!ServiceLocator.authRepository().isLoggedIn()) {
            onDone.run();
            return;
        }
        scheduleSyncJob();
        ServiceLocator.hallRepository().getMyHalls(new ResultCallback<>() {
            @Override
            public void onSuccess(List<Hall> halls) {
                collect(id, halls, 0, new ArrayList<>(), onDone);
            }

            @Override
            public void onError(Exception e) {
                onDone.run();
            }
        });
    }

    private static void collect(int id, List<Hall> halls, int index, List<Capsule> locked, Runnable onDone) {
        if (id != latestSync) {
            onDone.run();
            return;
        }
        if (index == halls.size()) {
            save(CapsuleSchedule.merge(load(), locked, now()));
            setAlarm();
            onDone.run();
            return;
        }
        ServiceLocator.exhibitRepository().getExhibits(halls.get(index).getId(), new ResultCallback<>() {
            @Override
            public void onSuccess(List<Exhibit> exhibits) {
                for (Exhibit e : exhibits) {
                    if (e.isLocked()) locked.add(new Capsule(e.getId(), e.getTitle(), e.getOpenDate(), e.getOpenTime()));
                }
                collect(id, halls, index + 1, locked, onDone);
            }

            @Override
            public void onError(Exception e) {
                onDone.run();
            }
        });
    }

    /** 다른 구성원이 만든 타임캡슐도 알 수 있도록, 앱을 열지 않아도 하루 두 번 목록을 맞춘다. */
    private static void scheduleSyncJob() {
        Context context = App.getInstance();
        JobScheduler jobs = context.getSystemService(JobScheduler.class);
        if (jobs.getPendingJob(SYNC_JOB) != null) return;
        jobs.schedule(new JobInfo.Builder(SYNC_JOB, new ComponentName(context, CapsuleSyncJob.class))
                .setPeriodic(TimeUnit.HOURS.toMillis(12))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPersisted(true)
                .build());
    }

    /** 로그아웃: 앞사람의 타임캡슐을 알리지 않는다. */
    public static void clear() {
        latestSync++;
        Context context = App.getInstance();
        prefs().edit().remove(KEY_CAPSULES).apply();
        context.getSystemService(AlarmManager.class).cancel(alarmIntent(context));
        context.getSystemService(JobScheduler.class).cancel(SYNC_JOB);
        NotificationManagerCompat.from(context).cancelAll();
    }

    // ---- 알람 ----

    /** 열린 타임캡슐을 알리고 다음 알람을 맞춘다. 폰이 꺼져 있었으면 켜진 뒤에 불린다. */
    static void notifyOpened() {
        List<Capsule> capsules = load();
        List<Capsule> opened = CapsuleSchedule.open(capsules, now());
        capsules.removeAll(opened);
        save(capsules);
        for (Capsule c : opened) show(c);
        setAlarm();
    }

    private static void setAlarm() {
        Context context = App.getInstance();
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        long time = CapsuleSchedule.nextOpening(load());
        PendingIntent intent = alarmIntent(context);
        if (time < 0) {
            alarms.cancel(intent);
            return;
        }
        setAt(alarms, time, intent);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && !canNotify(context) && !prefs().getBoolean(KEY_ASKED, false)) {
            needsPermission.setValue(true);
        }
    }

    private static void setAt(AlarmManager alarms, long time, PendingIntent intent) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, intent);
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, intent);
        }
    }

    /** 시험용: 서버가 30초 뒤에 열어 주기로 한 타임캡슐. */
    public static void scheduleTest(Exhibit capsule) {
        Context context = App.getInstance();
        Intent intent = new Intent(context, CapsuleReceiver.class)
                .setAction(ACTION_TEST)
                .setData(Uri.fromParts("remuse", capsule.getId(), null))
                .putExtra(EXTRA_EXHIBIT, capsule.getId())
                .putExtra(EXTRA_TITLE, capsule.getTitle());
        setAt(context.getSystemService(AlarmManager.class), System.currentTimeMillis() + TEST_DELAY_MS,
                PendingIntent.getBroadcast(context, 0, intent,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
    }

    /** 시험용 알람이면 알리고 true. 내일 또 알리지 않도록 기다리는 목록에서 뺀다. */
    static boolean notifyTest(Intent intent) {
        if (!ACTION_TEST.equals(intent.getAction())) return false;
        if (!ServiceLocator.authRepository().isLoggedIn()) return true;
        String exhibitId = intent.getStringExtra(EXTRA_EXHIBIT);
        List<Capsule> capsules = load();
        capsules.removeIf(c -> c.exhibitId.equals(exhibitId));
        save(capsules);
        setAlarm();
        show(new Capsule(exhibitId, intent.getStringExtra(EXTRA_TITLE), now().toLocalDate().toString(), null));
        return true;
    }

    private static PendingIntent alarmIntent(Context context) {
        return PendingIntent.getBroadcast(context, 0, new Intent(context, CapsuleReceiver.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    // ---- 알림 ----

    private static boolean canNotify(Context context) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressLint("MissingPermission") // canNotify 에서 확인한다
    private static void show(Capsule c) {
        Context context = App.getInstance();
        if (!canNotify(context)) return;
        context.getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel(CHANNEL, context.getString(R.string.capsule_channel),
                        NotificationManager.IMPORTANCE_HIGH));

        // data 가 다르면 타임캡슐마다 다른 PendingIntent 가 된다
        Intent open = new Intent(context, MainActivity.class)
                .setAction(ACTION_OPEN)
                .setData(Uri.fromParts("remuse", c.exhibitId, null))
                .putExtra(EXTRA_EXHIBIT, c.exhibitId)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        String body = context.getString(R.string.capsule_opened_body, c.title);
        NotificationManagerCompat.from(context).notify(c.exhibitId, 0,
                new NotificationCompat.Builder(context, CHANNEL)
                        .setSmallIcon(R.drawable.ic_notification)
                        .setColor(ContextCompat.getColor(context, R.color.daechu))
                        .setContentTitle(context.getString(R.string.capsule_opened_title))
                        .setContentText(body)
                        .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setCategory(NotificationCompat.CATEGORY_REMINDER)
                        .setAutoCancel(true)
                        .setContentIntent(PendingIntent.getActivity(context, 0, open,
                                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE))
                        .build());
    }

    /** 알림을 눌러서 열었으면 그 전시품. 아니면 null */
    @Nullable
    public static String readExhibitId(Intent intent) {
        if (intent == null || !ACTION_OPEN.equals(intent.getAction())
                || (intent.getFlags() & Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0) return null;
        return intent.getStringExtra(EXTRA_EXHIBIT);
    }

    // ---- 저장 ----

    private static LocalDateTime now() {
        return LocalDateTime.now(ZONE);
    }

    private static SharedPreferences prefs() {
        return App.getInstance().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static List<Capsule> load() {
        Capsule[] saved = new Gson().fromJson(prefs().getString(KEY_CAPSULES, "[]"), Capsule[].class);
        return new ArrayList<>(Arrays.asList(saved));
    }

    private static void save(List<Capsule> capsules) {
        prefs().edit().putString(KEY_CAPSULES, new Gson().toJson(capsules)).apply();
    }
}

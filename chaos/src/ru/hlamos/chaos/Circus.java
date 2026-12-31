package ru.hlamos.chaos;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import java.util.Arrays;

public final class Circus extends Service {
    static final String[] PACKAGES = {
        "boost", "weather", "store", "cleaner", "ram", "ads", "wallpapers", "updates",
        "battery", "cloud", "antivirus", "news"
    };
    static final String[] TASKS = {
        "Тормозим ускоритель", "Сушим прогноз", "Надуваем скидки", "Полируем мусор",
        "Качаем воздух", "Продаём пиксели", "Морщим обои", "Откладываем патч",
        "Делим проценты", "Сгущаем тучи", "Считаем иголки", "Раздуваем сенсацию"
    };
    static final int[] pids = new int[PACKAGES.length];
    static long until;
    static final String STOP = "ru.hlamos.chaos.STOP";
    private static final String CHANNEL = "circus";
    private final Handler timer = new Handler(Looper.getMainLooper());
    private final Link[] links = new Link[PACKAGES.length];

    private final class Link implements ServiceConnection {
        final int index;
        Link(int i) { index = i; }
        @Override public void onServiceConnected(ComponentName name, IBinder binder) {
            Message query = Message.obtain(null, 1);
            query.replyTo = new Messenger(new Handler(getMainLooper(), report -> {
                if (links[index] == this && report.what == 1) pids[index] = report.arg1;
                return true;
            }));
            try {
                new Messenger(binder).send(query);
            } catch (RemoteException ignored) {
                pids[index] = 0;
            }
        }
        @Override public void onServiceDisconnected(ComponentName name) { pids[index] = 0; }
    }

    private Notification notice() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Фоновый цирк",
                NotificationManager.IMPORTANCE_LOW));
        PendingIntent stop = PendingIntent.getService(this, 1, new Intent(this, Circus.class)
                .setAction(STOP), PendingIntent.FLAG_IMMUTABLE);
        PendingIntent open = PendingIntent.getActivity(this, 2, new Intent(this, Dashboard.class)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.status).setContentTitle("Хуже MIUI 12")
                .setContentText("До 12 приложений в фоне · 2 минуты")
                .setContentIntent(open).setOngoing(true)
                .setWhen(System.currentTimeMillis() + 120000L)
                .setUsesChronometer(true).setChronometerCountDown(true)
                .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
                .addAction(new Notification.Action.Builder(null, "Остановить все", stop).build())
                .build();
    }

    // Check elapsed time after sleep without waking the device.
    private void checkDeadline() {
        long left = until - SystemClock.elapsedRealtime();
        if (left <= 0) stopSelf();
        else timer.postDelayed(this::checkDeadline, Math.min(1000L, left));
    }
    @Override public int onStartCommand(Intent intent, int flags, int id) {
        if (intent == null || STOP.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (until != 0) return START_NOT_STICKY;
        startForeground(13, notice());
        until = SystemClock.elapsedRealtime() + 120000L;
        checkDeadline();
        for (int i = 0; i < PACKAGES.length; i++) {
            String pkg = "ru.hlamos." + PACKAGES[i];
            if (getPackageManager().checkSignatures(getPackageName(), pkg)
                    != PackageManager.SIGNATURE_MATCH) continue;
            Link link = new Link(i);
            Intent work = new Intent().setClassName(pkg, "ru.hlamos.worker.Worker");
            try {
                if (bindService(work, link, BIND_AUTO_CREATE)) links[i] = link;
                else unbindService(link);
            } catch (SecurityException | IllegalArgumentException ignored) {
                // A missing or disabled package is not counted as running.
            }
        }
        return START_NOT_STICKY;
    }

    @Override public void onDestroy() {
        timer.removeCallbacksAndMessages(null);
        for (int i = 0; i < links.length; i++) {
            if (links[i] != null) unbindService(links[i]);
            links[i] = null;
        }
        Arrays.fill(pids, 0);
        until = 0;
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent) { return null; }
}

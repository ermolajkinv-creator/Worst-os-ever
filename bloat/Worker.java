package ru.hlamos.worker;

import android.app.Service;
import android.content.Intent;
import android.os.*;

// A bound-only process. No timers, polling, file access or wake locks.
public final class Worker extends Service {
    private final Messenger port = new Messenger(new Handler(Looper.getMainLooper(), request -> {
        if (request.what == 1 && request.replyTo != null) {
            Message report = Message.obtain(null, 1, android.os.Process.myPid(), 0);
            try {
                request.replyTo.send(report);
            } catch (RemoteException ignored) {
                // The user already closed the session.
            }
        }
        return true;
    }));

    @Override public IBinder onBind(Intent intent) {
        return port.getBinder();
    }
}

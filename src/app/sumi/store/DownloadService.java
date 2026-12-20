package app.sumi.store;

import android.app.Notification;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

/** Keeps downloads alive with a foreground notification. */
public class DownloadService extends Service {

    public static final String ACTION_START = "app.sumi.store.START_DOWNLOAD";
    public static final String ACTION_CANCEL = "app.sumi.store.CANCEL_DOWNLOAD";
    public static final String ACTION_STOP = "app.sumi.store.STOP_DOWNLOAD";
    private static final int FOREGROUND_ID = 4190;
    private static volatile DownloadService instance;

    public static void stopIfIdle(Context c) {
        DownloadService s = instance;
        if (s == null) return;
        if (!Downloads.active().isEmpty()) return;
        Core.post(new Runnable() {
            @Override
            public void run() {
                DownloadService s2 = instance;
                if (s2 != null) s2.stopSelf();
            }
        });
    }

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        Notify.init(this);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? ACTION_START : String.valueOf(intent.getAction());
        if (ACTION_CANCEL.equals(action)) {
            long id = intent.getLongExtra("id", -1);
            Downloads.cancel(id);
            Notify.cancel(this, id);
            return START_NOT_STICKY;
        }
        if (ACTION_STOP.equals(action)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        startInForeground();
        return START_STICKY;
    }

    private void startInForeground() {
        Notification n;
        java.util.List<Downloads.Item> active = Downloads.active();
        String text = active.isEmpty() ? "准备下载…" : ("正在下载 " + active.size() + " 个文件");
        if (Build.VERSION.SDK_INT >= 26) {
            n = new Notification.Builder(this, Notify.CH_DOWNLOAD)
                    .setContentTitle("Gt Store")
                    .setContentText(text)
                    .setSmallIcon(android.R.drawable.stat_sys_download)
                    .setOngoing(true)
                    .build();
        } else {
            //noinspection deprecation
            n = new Notification.Builder(this)
                    .setContentTitle("Gt Store")
                    .setContentText(text)
                    .setSmallIcon(android.R.drawable.stat_sys_download)
                    .setOngoing(true)
                    .build();
        }
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(FOREGROUND_ID, n, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
            } else {
                startForeground(FOREGROUND_ID, n);
            }
        } catch (Throwable t) {
            Core.Logs.w("startForeground failed " + t);
        }
    }

    @Override
    public void onDestroy() {
        instance = null;
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}

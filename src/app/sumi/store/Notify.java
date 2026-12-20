package app.sumi.store;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** Notification channels and progress notifications for downloads / updates. */
public final class Notify {

    public static final String CH_DOWNLOAD = "downloads";
    public static final String CH_UPDATE = "updates";
    private static final int BASE_ID = 4200;

    private Notify() {
    }

    public static void init(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        NotificationChannel dl = new NotificationChannel(CH_DOWNLOAD, "下载", NotificationManager.IMPORTANCE_LOW);
        dl.setDescription("应用下载进度");
        dl.setShowBadge(false);
        nm.createNotificationChannel(dl);
        NotificationChannel up = new NotificationChannel(CH_UPDATE, "更新", NotificationManager.IMPORTANCE_DEFAULT);
        up.setDescription("可用的应用更新");
        nm.createNotificationChannel(up);
    }

    private static PendingIntent openApp(Context c, int requestCode) {
        Intent i = new Intent(c, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 31) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getActivity(c, requestCode, i, flags);
    }

    private static PendingIntent cancelAction(Context c, long id) {
        Intent i = new Intent(c, DownloadService.class);
        i.setAction(DownloadService.ACTION_CANCEL);
        i.putExtra("id", id);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 31) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getService(c, (int) (10000 + id), i, flags);
    }

    @SuppressWarnings("deprecation")
    public static Notification progress(Context c, Downloads.Item item) {
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            b = new Notification.Builder(c, CH_DOWNLOAD);
        } else {
            b = new Notification.Builder(c);
        }
        int pct = item.total > 0 ? (int) (100 * item.done / item.total) : 0;
        b.setContentTitle(item.title)
                .setContentText(item.assetName + " · " + Core.fmtBytes(item.done)
                        + (item.total > 0 ? " / " + Core.fmtBytes(item.total) : ""))
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setOngoing(item.state == Downloads.RUNNING || item.state == Downloads.QUEUED)
                .setOnlyAlertOnce(true)
                .setContentIntent(openApp(c, (int) item.id))
                .setProgress(100, pct, item.total <= 0);
        b.addAction(new Notification.Action.Builder(
                android.R.drawable.ic_menu_close_clear_cancel, "取消", cancelAction(c, item.id)).build());
        return b.build();
    }

    @SuppressWarnings("deprecation")
    public static void post(Context c, long id, Notification n) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.notify(BASE_ID + (int) (id % 1000), n);
    }

    @SuppressWarnings("deprecation")
    public static void postDone(Context c, Downloads.Item item) {
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            b = new Notification.Builder(c, CH_DOWNLOAD);
        } else {
            b = new Notification.Builder(c);
        }
        b.setContentTitle(item.title + " 下载完成")
                .setContentText(item.assetName + " · 点击安装")
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setAutoCancel(true)
                .setContentIntent(openApp(c, (int) item.id));
        post(c, item.id, b.build());
    }

    @SuppressWarnings("deprecation")
    public static void postFailed(Context c, String title, String text) {
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            b = new Notification.Builder(c, CH_DOWNLOAD);
        } else {
            b = new Notification.Builder(c);
        }
        b.setContentTitle(title)
                .setContentText(text)
                .setSmallIcon(android.R.drawable.stat_notify_error)
                .setAutoCancel(true);
        post(c, 999, b.build());
    }

    public static void cancel(Context c, long id) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(BASE_ID + (int) (id % 1000));
    }

    public static void postUpdate(Context c, int count) {
        if (count <= 0) return;
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            b = new Notification.Builder(c, CH_UPDATE);
        } else {
            b = new Notification.Builder(c);
        }
        b.setContentTitle("有 " + count + " 个应用可更新")
                .setContentText("打开 Gt Store 查看")
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setAutoCancel(true)
                .setContentIntent(openApp(c, 7777));
        post(c, 7777, b.build());
    }
}

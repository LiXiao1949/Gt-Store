package app.sumi.store;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Restarts the update schedule after boot and runs scheduled update checks. */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context c, Intent intent) {
        String action = intent == null ? "" : String.valueOf(intent.getAction());
        if (Intent.ACTION_BOOT_COMPLETED.equals(action) || "android.intent.action.MY_PACKAGE_REPLACED".equals(action)) {
            Updater.scheduleAutoCheck(c);
            return;
        }
        if (Updater.ACTION_CHECK.equals(action)) {
            final PendingResult pending = goAsync();
            final Context app = c.getApplicationContext();
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        Updater.checkAll(app);
                    } catch (Throwable t) {
                        Core.Logs.e("scheduled check failed " + t);
                    } finally {
                        pending.finish();
                    }
                }
            }, "sumi-update-check").start();
        }
    }
}

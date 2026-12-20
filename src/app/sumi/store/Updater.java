package app.sumi.store;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Background update checks for apps installed through the store. */
public final class Updater {

    public static final String ACTION_CHECK = "app.sumi.store.CHECK_UPDATES";

    private Updater() {
    }

    public static void scheduleAutoCheck(Context c) {
        if (!Core.prefs(c).getBoolean("auto_check", true)) {
            cancel(c);
            return;
        }
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            long interval = 12L * 3600_000L;
            PendingIntent pi = pending(c);
            am.setInexactRepeating(AlarmManager.RTC, System.currentTimeMillis() + 5 * 60_000L,
                    interval, pi);
            Core.Logs.d("update check scheduled");
        } catch (Throwable t) {
            Core.Logs.w("cannot schedule update check " + t);
        }
    }

    private static PendingIntent pending(Context c) {
        Intent i = new Intent(c, BootReceiver.class);
        i.setAction(ACTION_CHECK);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 31) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c, 991, i, flags);
    }

    public static void cancel(Context c) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am != null) am.cancel(pending(c));
        } catch (Throwable ignored) {
        }
    }

    /** Blocking; run on a worker thread. Returns the number of updates found. */
    public static int checkAll(Context c) {
        Map<String, Store.Installed> installed = Store.installed();
        int updates = 0;
        for (Store.Installed inst : new ArrayList<>(installed.values())) {
            if (inst.owner.isEmpty() || inst.name.isEmpty()) continue;
            Api.Result<Api.Release> latest = Api.latest(inst.forge, inst.owner, inst.name);
            inst.checkedAt = System.currentTimeMillis();
            if (latest.isOk() && latest.value != null) {
                inst.latestTag = latest.value.tag;
                boolean installedVersionKnown = !inst.version.isEmpty();
                if (installedVersionKnown && Core.Version.compare(latest.value.tag, inst.version) > 0) {
                    updates++;
                }
            }
            Store.putInstalled(inst);
        }
        Core.Logs.d("update check: " + updates + " updates / " + installed.size() + " tracked");
        if (updates > 0) Notify.postUpdate(c, updates);
        return updates;
    }

    public static void checkAllAsync(final Context c, final Core.Call<Integer> done) {
        Core.back(new Runnable() {
            @Override
            public void run() {
                int n = 0;
                try {
                    n = checkAll(c);
                } catch (Throwable t) {
                    Core.Logs.e("update check failed " + t);
                }
                final int result = n;
                Core.run(new Runnable() {
                    @Override
                    public void run() {
                        if (done != null) done.on(result);
                    }
                });
            }
        });
    }

    public static List<Store.Installed> withUpdates() {
        List<Store.Installed> out = new ArrayList<>();
        for (Store.Installed i : Store.installed().values()) {
            if (i.hasUpdate()) out.add(i);
        }
        return out;
    }
}

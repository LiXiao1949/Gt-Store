package app.sumi.store;

import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.util.LruCache;

/** Loads icons of installed packages. */
public final class IconLoader {

    private static final LruCache<String, Drawable> CACHE = new LruCache<String, Drawable>(64);

    private IconLoader() {
    }

    public static Drawable load(Context c, String pkg) {
        if (pkg == null || pkg.isEmpty()) return null;
        Drawable hit = CACHE.get(pkg);
        if (hit != null) return hit;
        try {
            Drawable d = c.getPackageManager().getApplicationIcon(pkg);
            if (d != null) CACHE.put(pkg, d);
            return d;
        } catch (Throwable t) {
            return null;
        }
    }

    public static boolean hasLauncher(Context c, String pkg) {
        try {
            return c.getPackageManager().getLaunchIntentForPackage(pkg) != null;
        } catch (Throwable t) {
            return false;
        }
    }

    public static String appLabel(Context c, String pkg) {
        try {
            PackageManager pm = c.getPackageManager();
            return String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)));
        } catch (Throwable t) {
            return pkg;
        }
    }
}

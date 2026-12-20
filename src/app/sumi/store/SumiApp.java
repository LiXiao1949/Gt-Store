package app.sumi.store;

import android.app.Application;
import android.content.Context;

public class SumiApp extends Application {

    private static SumiApp instance;

    public static SumiApp get() {
        return instance;
    }

    public static Context ctx() {
        return instance;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        Core.Logs.init(this);
        Core.Logs.d("Gt Store start, version " + Build.VERSION_STRING);
        Theme.load();
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(Thread t, Throwable e) {
                try {
                    Core.Logs.e("crash on " + t.getName() + ": " + android.util.Log.getStackTraceString(e));
                    java.io.File f = new java.io.File(getFilesDir(), "last_crash.txt");
                    java.io.FileOutputStream fos = new java.io.FileOutputStream(f, false);
                    fos.write((e.toString() + "\n" + android.util.Log.getStackTraceString(e)).getBytes(Core.UTF8));
                    fos.close();
                } catch (Throwable ignored) {
                }
                if (prev != null) prev.uncaughtException(t, e);
            }
        });
    }

    public static final class Build {
        public static final String VERSION_STRING = "1.1.0";
        public static final int VERSION_CODE = 207;
        public static final String CHANNEL = "stable";
    }
}

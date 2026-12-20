package app.sumi.store;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;

import java.io.File;

/** Receives PackageInstaller session results. */
public class InstallReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context c, Intent intent) {
        int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -1000);
        String pkg = intent.getStringExtra("pkg");
        String path = intent.getStringExtra("path");
        if (status == -1000 && intent.hasExtra(Intent.EXTRA_INTENT)) {
            Intent inner = intent.getParcelableExtra(Intent.EXTRA_INTENT);
            if (inner != null) {
                status = inner.getIntExtra(PackageInstaller.EXTRA_STATUS, -1000);
                pkg = inner.getStringExtra("pkg");
            }
        }
        String message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
        Core.Logs.d("install status=" + status + " pkg=" + pkg + " msg=" + message);
        switch (status) {
            case PackageInstaller.STATUS_PENDING_USER_ACTION: {
                Intent confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT);
                if (confirm != null) {
                    confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    try {
                        c.startActivity(confirm);
                    } catch (Throwable t) {
                        Core.Logs.e("cannot show install dialog " + t);
                    }
                }
                break;
            }
            case PackageInstaller.STATUS_SUCCESS: {
                if (pkg != null) {
                    Store.Installed inst = Store.installedFor(pkg);
                    if (inst != null) {
                        inst.apkPath = path == null ? inst.apkPath : path;
                        inst.installedAt = System.currentTimeMillis();
                        inst.version = Installer.installedVersion(c, pkg);
                        inst.sig = Installer.installedSignature(c, pkg);
                        Store.putInstalled(inst);
                    }
                }
                Core.toast(c, "安装完成");
                if (Installer.statusListener != null) Installer.statusListener.on("success");
                break;
            }
            case PackageInstaller.STATUS_FAILURE_ABORTED:
            case PackageInstaller.STATUS_FAILURE_BLOCKED:
            case PackageInstaller.STATUS_FAILURE_CONFLICT:
            case PackageInstaller.STATUS_FAILURE_INCOMPATIBLE:
            case PackageInstaller.STATUS_FAILURE_INVALID:
            case PackageInstaller.STATUS_FAILURE_STORAGE:
            default: {
                Core.toast(c, "安装失败：" + (message == null ? ("code " + status) : message));
                if (Installer.statusListener != null)
                    Installer.statusListener.on(message == null ? "failed" : message);
                break;
            }
        }
    }

    /** Cleans up leftover partial files when the system asks for space. */
    public static void pruneOld(Context c) {
        File dir = new File(c.getExternalFilesDir(null), "apk");
        File[] files = dir.listFiles();
        if (files == null) return;
        long now = System.currentTimeMillis();
        for (File f : files) {
            if (f.getName().endsWith(".part") && now - f.lastModified() > 3L * 86400_000L) {
                //noinspection ResultOfMethodCallIgnored
                f.delete();
            }
        }
    }
}

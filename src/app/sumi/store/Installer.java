package app.sumi.store;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.content.pm.SigningInfo;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;

/** APK inspection, session based installs, signature comparison. */
public final class Installer {

    public static final String ACTION_STATUS = "app.sumi.store.INSTALL_STATUS";
    public static Core.Call<String> statusListener;

    private Installer() {
    }

    public static boolean canInstall(Context c) {
        if (Build.VERSION.SDK_INT >= 26) {
            return c.getPackageManager().canRequestPackageInstalls();
        }
        return true;
    }

    public static void openInstallPermission(Activity a) {
        try {
            Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + a.getPackageName()));
            a.startActivity(i);
        } catch (Exception e) {
            try {
                a.startActivity(new Intent(Settings.ACTION_SECURITY_SETTINGS));
            } catch (Exception ignored) {
            }
        }
    }

    /** Installs an APK through a PackageInstaller session (system confirmation sheet). */
    public static void install(Context c, File apk) {
        try {
            PackageManager pm = c.getPackageManager();
            PackageInstaller installer = pm.getPackageInstaller();
            PackageInstaller.SessionParams params =
                    new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            long size = apk.length();
            params.setSize(size);
            String pkg = null;
            PackageInfo info = archiveInfo(c, apk);
            if (info != null) pkg = info.packageName;
            if (pkg != null && !pkg.isEmpty()) params.setAppPackageName(pkg);
            int sessionId = installer.createSession(params);
            PackageInstaller.Session session = installer.openSession(sessionId);
            InputStream in = new FileInputStream(apk);
            OutputStream out = session.openWrite("base.apk", 0, size);
            byte[] buf = new byte[64 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            session.fsync(out);
            out.close();
            in.close();
            Intent status = new Intent(c, InstallReceiver.class);
            status.setAction(ACTION_STATUS);
            status.putExtra("pkg", pkg);
            status.putExtra("path", apk.getAbsolutePath());
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 31) flags |= PendingIntent.FLAG_MUTABLE;
            PendingIntent pi = PendingIntent.getBroadcast(c, sessionId, status, flags);
            session.commit(pi.getIntentSender());
            Core.Logs.d("install session committed for " + pkg);
        } catch (Throwable t) {
            Core.Logs.e("install failed: " + t);
            Core.toast(c, "安装启动失败：" + t.getMessage());
        }
    }

    public static PackageInfo archiveInfo(Context c, File apk) {
        try {
            int flags = (Build.VERSION.SDK_INT >= 28 ? PackageManager.GET_SIGNING_CERTIFICATES : 0);
            return c.getPackageManager().getPackageArchiveInfo(apk.getAbsolutePath(), flags);
        } catch (Throwable t) {
            return null;
        }
    }

    public static String archivePackageName(Context c, File apk) {
        PackageInfo i = archiveInfo(c, apk);
        return i == null ? null : i.packageName;
    }

    public static String archiveVersion(Context c, File apk) {
        PackageInfo i = archiveInfo(c, apk);
        if (i == null) return "";
        if (i.versionName != null) return i.versionName;
        return Build.VERSION.SDK_INT >= 28 ? String.valueOf(i.getLongVersionCode())
                : String.valueOf(i.versionCode);
    }

    public static boolean isInstalled(Context c, String pkg) {
        if (pkg == null || pkg.isEmpty()) return false;
        try {
            c.getPackageManager().getPackageInfo(pkg, 0);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static String installedVersion(Context c, String pkg) {
        try {
            PackageInfo i = c.getPackageManager().getPackageInfo(pkg, 0);
            if (i.versionName != null) return i.versionName;
        return Build.VERSION.SDK_INT >= 28 ? String.valueOf(i.getLongVersionCode())
                : String.valueOf(i.versionCode);
        } catch (Throwable t) {
            return "";
        }
    }

    public static long firstInstallTime(Context c, String pkg) {
        try {
            return c.getPackageManager().getPackageInfo(pkg, 0).firstInstallTime;
        } catch (Throwable t) {
            return 0;
        }
    }

    public static void uninstall(Activity a, String pkg) {
        try {
            a.startActivity(new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + pkg)));
        } catch (Throwable t) {
            Core.toast(a, "无法调用卸载：" + t.getMessage());
        }
    }

    public static boolean openApp(Context c, String pkg) {
        try {
            Intent i = c.getPackageManager().getLaunchIntentForPackage(pkg);
            if (i == null) return false;
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static void openUrl(Context c, String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Throwable t) {
            Core.toast(c, "没有可用的浏览器");
        }
    }

    // ----------------------------------------------------------- signatures ---
    public static String sha256(byte[] data) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(data);
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    public static String installedSignature(Context c, String pkg) {
        try {
            Signature[] sigs;
            if (Build.VERSION.SDK_INT >= 28) {
                SigningInfo info = c.getPackageManager().getPackageInfo(pkg,
                        PackageManager.GET_SIGNING_CERTIFICATES).signingInfo;
                if (info == null) return "";
                sigs = info.hasMultipleSigners() ? info.getApkContentsSigners()
                        : info.getSigningCertificateHistory();
            } else {
                sigs = c.getPackageManager().getPackageInfo(pkg, PackageManager.GET_SIGNATURES).signatures;
            }
            return sigs == null || sigs.length == 0 ? "" : sha256(sigs[0].toByteArray());
        } catch (Throwable t) {
            return "";
        }
    }

    public static String apkSignature(Context c, File apk) {
        try {
            PackageInfo info = archiveInfo(c, apk);
            if (info == null) return "";
            Signature[] sigs;
            if (Build.VERSION.SDK_INT >= 28) {
                SigningInfo si = info.signingInfo;
                if (si == null) return "";
                sigs = si.hasMultipleSigners() ? si.getApkContentsSigners() : si.getSigningCertificateHistory();
            } else {
                sigs = info.signatures;
            }
            return sigs == null || sigs.length == 0 ? "" : sha256(sigs[0].toByteArray());
        } catch (Throwable t) {
            return "";
        }
    }

    /** True when the APK can replace the installed package without a signature clash. */
    public static boolean signatureMatches(Context c, String pkg, File apk) {
        if (!isInstalled(c, pkg)) return true;
        String a = installedSignature(c, pkg);
        String b = apkSignature(c, apk);
        return a.isEmpty() || b.isEmpty() || a.equals(b);
    }

    public static String describeSize(long bytes) {
        return Core.fmtBytes(bytes);
    }

    public static void copy(InputStream in, OutputStream out) throws IOException {
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
    }
}

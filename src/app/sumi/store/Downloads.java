package app.sumi.store;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Download queue: multi mirror, resumable, one worker, foreground service driven. */
public final class Downloads {

    public static final int QUEUED = 0;
    public static final int RUNNING = 1;
    public static final int DONE = 2;
    public static final int FAILED = 3;
    public static final int CANCELED = 4;

    public static final class Item {
        public long id;
        public String title = "";
        public String assetName = "";
        public String version = "";
        public String forge = Api.GITHUB;
        public String owner = "";
        public String name = "";
        public String pkg = "";
        public String iconUrl = "";
        public String url = "";
        public String path = "";
        public String error = "";
        public long total;
        public long done;
        public int state = QUEUED;
        public String savedPath = "";

        public float progress() {
            if (total <= 0) return 0f;
            return Math.max(0f, Math.min(1f, (float) done / (float) total));
        }
    }

    private static final LinkedHashMap<Long, Item> ITEMS = new LinkedHashMap<>();
    private static final List<Core.Act> LISTENERS = new ArrayList<>();
    private static volatile boolean workerRunning;
    private static long nextId = System.currentTimeMillis() % 100000;
    private static long lastNotify;

    private Downloads() {
    }

    public static synchronized long nextId() {
        return ++nextId;
    }

    public static synchronized List<Item> snapshot() {
        return new ArrayList<>(ITEMS.values());
    }

    public static synchronized List<Item> active() {
        List<Item> out = new ArrayList<>();
        for (Item i : ITEMS.values()) {
            if (i.state == QUEUED || i.state == RUNNING) out.add(i);
        }
        return out;
    }

    public static synchronized Item get(long id) {
        return ITEMS.get(id);
    }

    public static synchronized void clearFinished() {
        List<Long> drop = new ArrayList<>();
        for (Map.Entry<Long, Item> e : ITEMS.entrySet()) {
            if (e.getValue().state == DONE || e.getValue().state == FAILED
                    || e.getValue().state == CANCELED) drop.add(e.getKey());
        }
        for (Long id : drop) ITEMS.remove(id);
        changed();
    }

    public static void addListener(Core.Act a) {
        synchronized (LISTENERS) {
            if (!LISTENERS.contains(a)) LISTENERS.add(a);
        }
    }

    public static void removeListener(Core.Act a) {
        synchronized (LISTENERS) {
            LISTENERS.remove(a);
        }
    }

    private static void changed() {
        List<Core.Act> copy;
        synchronized (LISTENERS) {
            copy = new ArrayList<>(LISTENERS);
        }
        for (final Core.Act a : copy) {
            Core.run(new Runnable() {
                @Override
                public void run() {
                    a.run();
                }
            });
        }
    }

    // ------------------------------------------------------------- enqueue ---
    public static Item create(String title, Api.Repo repo, Api.Release release, Api.Asset asset) {
        Item it = new Item();
        it.id = nextId();
        it.title = title == null ? repo.name : title;
        it.assetName = asset.name;
        it.url = asset.url;
        it.total = asset.size;
        it.version = release != null ? release.tag : "";
        it.forge = repo.forge;
        it.owner = repo.owner;
        it.name = repo.name;
        it.iconUrl = repo.avatarUrl;
        return it;
    }

    public static void enqueue(Context c, Item item) {
        synchronized (Downloads.class) {
            ITEMS.put(item.id, item);
        }
        changed();
        Intent0.start(c);
        startWorker(c.getApplicationContext());
    }

    public static void cancel(long id) {
        Item it;
        synchronized (Downloads.class) {
            it = ITEMS.get(id);
        }
        if (it == null) return;
        if (it.state == QUEUED) {
            it.state = CANCELED;
            it.error = "已取消";
            changed();
        } else if (it.state == RUNNING) {
            it.state = CANCELED;
            it.error = "已取消";
            changed();
        }
    }

    public static void retry(Context c, long id) {
        Item it = get(id);
        if (it == null) return;
        it.state = QUEUED;
        it.done = 0;
        it.error = "";
        changed();
        Intent0.start(c);
        startWorker(c.getApplicationContext());
    }

    /** Tiny indirection so this file does not need the service import twice. */
    private static final class Intent0 {
        static void start(Context c) {
            try {
                android.content.Intent i = new android.content.Intent(c, DownloadService.class);
                i.setAction(DownloadService.ACTION_START);
                if (android.os.Build.VERSION.SDK_INT >= 26) c.startForegroundService(i);
                else c.startService(i);
            } catch (Throwable t) {
                Core.Logs.w("cannot start download service: " + t);
            }
        }
    }

    // -------------------------------------------------------------- worker ---
    private static void startWorker(final Context app) {
        if (workerRunning) return;
        workerRunning = true;
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    while (true) {
                        Item next = null;
                        synchronized (Downloads.class) {
                            for (Item i : ITEMS.values()) {
                                if (i.state == QUEUED) {
                                    next = i;
                                    break;
                                }
                            }
                        }
                        if (next == null) break;
                        runOne(app, next);
                    }
                } catch (Throwable t) {
                    Core.Logs.e("worker crashed " + t);
                } finally {
                    workerRunning = false;
                    DownloadService.stopIfIdle(app);
                }
            }
        }, "sumi-download");
        t.start();
    }

    private static void runOne(Context app, Item item) {
        if (!networkAllowed(app)) {
            item.state = FAILED;
            item.error = "已开启仅 Wi-Fi 下载，当前不是 Wi-Fi";
            changed();
            Notify.postFailed(app, item.title, item.error);
            return;
        }
        item.state = RUNNING;
        item.error = "";
        changed();
        File dir = new File(app.getExternalFilesDir(null), "apk");
        if (!dir.exists()) //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        String safe = item.assetName.replaceAll("[^A-Za-z0-9._-]", "_");
        File part = new File(dir, safe + ".part");
        File target = new File(dir, safe);
        List<String> chain = Api.mirrorChain(item.url);
        long already = part.exists() ? part.length() : 0;
        boolean ok = false;
        String lastError = "";
        for (String url : chain) {
            if (item.state == CANCELED) break;
            try {
                ok = fetch(app, item, url, part, already);
                if (ok) break;
            } catch (Exception e) {
                lastError = String.valueOf(e);
                Core.Logs.w("mirror failed " + url + " " + e);
                already = part.exists() ? part.length() : 0;
            }
        }
        if (item.state == CANCELED) {
            changed();
            return;
        }
        if (ok) {
            if (target.exists()) //noinspection ResultOfMethodCallIgnored
                target.delete();
            boolean moved = part.renameTo(target);
            if (!moved) {
                try {
                    Installer.copy(new java.io.FileInputStream(part),
                            new FileOutputStream(target));
                    //noinspection ResultOfMethodCallIgnored
                    part.delete();
                } catch (Exception e) {
                    lastError = "保存失败 " + e;
                    ok = false;
                }
            }
        }
        if (ok) {
            item.state = DONE;
            item.path = target.getAbsolutePath();
            item.done = target.length();
            item.total = target.length();
            String saved = Storage.save(app, target, item.assetName);
            item.savedPath = saved == null ? target.getAbsolutePath() : saved;
            Store.addHistory(item.title, item.assetName, item.total, item.savedPath);
            if (!item.pkg.isEmpty()) {
                Store.Installed inst = new Store.Installed();
                inst.pkg = item.pkg;
                inst.title = item.title;
                inst.repoKey = item.forge + ":" + item.owner + "/" + item.name;
                inst.forge = item.forge;
                inst.owner = item.owner;
                inst.name = item.name;
                inst.version = item.version;
                inst.assetName = item.assetName;
                inst.apkPath = item.path;
                inst.iconUrl = item.iconUrl;
                inst.sig = Installer.apkSignature(app, target);
                inst.installedAt = System.currentTimeMillis();
                Store.putInstalled(inst);
            }
            changed();
            Notify.cancel(app, item.id);
            Notify.postDone(app, item);
            String pkgFromFile = Installer.archivePackageName(app, target);
            if (pkgFromFile != null && (item.pkg == null || item.pkg.isEmpty())) {
                item.pkg = pkgFromFile;
            }
            boolean auto = Core.prefs(app).getBoolean("auto_install", true);
            boolean mismatch = item.pkg != null && !item.pkg.isEmpty()
                    && !Installer.signatureMatches(app, item.pkg, target);
            if (mismatch) {
                item.error = "签名与已安装版本不一致，需要先卸载旧版本";
                Notify.postFailed(app, item.title + " 无法覆盖安装", item.error);
                changed();
                return;
            }
            if (auto && Installer.canInstall(app)) {
                Installer.install(app, target);
            }
        } else {
            item.state = FAILED;
            item.error = lastError.isEmpty() ? "下载失败" : lastError;
            changed();
            Notify.postFailed(app, item.title + " 下载失败", item.error);
        }
    }

    private static boolean networkAllowed(Context c) {
        boolean wifiOnly = Core.prefs(c).getBoolean("wifi_only", false);
        if (!wifiOnly) return true;
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return true;
            NetworkInfo ni = cm.getActiveNetworkInfo();
            return ni != null && ni.isConnected() && ni.getType() == ConnectivityManager.TYPE_WIFI;
        } catch (Throwable t) {
            return true;
        }
    }

    private static boolean fetch(Context app, Item item, String url, File part, long already)
            throws Exception {
        HttpURLConnection conn = null;
        RandomAccessFile raf = null;
        InputStream in = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(20000);
            conn.setReadTimeout(30000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent", Core.Http.UA);
            if (already > 0) conn.setRequestProperty("Range", "bytes=" + already + "-");
            int code = conn.getResponseCode();
            if (code == 416) {
                // already complete
                return part.length() > 0 && item.total > 0 && part.length() >= item.total;
            }
            if (code >= 400) throw new java.io.IOException("HTTP " + code);
            long len = conn.getContentLength();
            long start = already;
            boolean append = code == 206;
            if (!append) {
                start = 0;
                if (part.exists()) //noinspection ResultOfMethodCallIgnored
                    part.delete();
            }
            if (start == 0) {
                item.done = 0;
                item.total = len > 0 ? len : item.total;
            } else if (len > 0) {
                item.total = start + len;
            }
            raf = new RandomAccessFile(part, "rw");
            raf.seek(start);
            in = conn.getInputStream();
            byte[] buf = new byte[64 * 1024];
            int n;
            long lastEmit = 0;
            while ((n = in.read(buf)) > 0) {
                if (item.state == CANCELED) return false;
                raf.write(buf, 0, n);
                item.done = raf.getFilePointer();
                long now = System.currentTimeMillis();
                if (now - lastEmit > 320) {
                    lastEmit = now;
                    changed();
                    Notify.post(app, item.id, Notify.progress(app, item));
                }
            }
            item.done = part.length();
            changed();
            return true;
        } finally {
            try {
                if (in != null) in.close();
            } catch (Exception ignored) {
            }
            try {
                if (raf != null) raf.close();
            } catch (Exception ignored) {
            }
            if (conn != null) conn.disconnect();
        }
    }
}

package app.sumi.store;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

/**
 * Platform labels for a repository.
 *
 * <p>The mapping follows Komi Store's asset rules: the platform is derived from the file
 * names in the newest release, and Alpine Linux packages are excluded from "Android"
 * even though they also end in {@code .apk}.</p>
 */
public final class Platforms {

    /** Alpine apk packages carry a linux/arch marker in the file name. */
    private static final Pattern ALPINE_APK = Pattern.compile(
            "(^|[^a-z0-9])(linux|amd64|386|armhf|armel|armv7l|armv6l|arm32|riscv64|riscv|"
                    + "s390x|ppc64le|ppc64|powerpc|mips64|mips|loong64|loongarch|sparc64|sparc)"
                    + "([^a-z0-9]|$)");

    private static final java.util.HashMap<String, List<String>> MEM = new java.util.HashMap<>();
    private static final Set<String> INFLIGHT = Collections.synchronizedSet(new HashSet<String>());
    /** Keys whose labels came from real release assets (not the keyword guess). */
    private static final Set<String> RESOLVED = Collections.synchronizedSet(new HashSet<String>());
    private static final ExecutorService POOL = Executors.newFixedThreadPool(2);
    private static final AtomicInteger BUDGET = new AtomicInteger(16);
    private static volatile boolean rateLimited;

    private Platforms() {
    }

    public static void invalidate(String key) {
        synchronized (MEM) {
            MEM.remove(key);
        }
        RESOLVED.remove(key);
    }

    // ------------------------------------------------------------- mapping ---
    public static boolean isAndroidApk(String assetName) {
        String lower = assetName.toLowerCase(Locale.US);
        if (!lower.endsWith(".apk")) return false;
        return !ALPINE_APK.matcher(lower).find();
    }

    /** Mirrors Komi Store's assetPlatformOf(). */
    public static String platformOfAsset(String assetName) {
        String lower = assetName.toLowerCase(Locale.US);
        if (lower.endsWith(".apk")) return isAndroidApk(assetName) ? "Android" : "Linux";
        if (lower.endsWith(".aab")) return "Android";
        if (lower.endsWith(".ipa")) return "iOS";
        if (lower.endsWith(".exe") || lower.endsWith(".msi")) return "Windows";
        if (lower.endsWith(".dmg") || lower.endsWith(".pkg")) return "macOS";
        if (lower.endsWith(".deb") || lower.endsWith(".rpm") || lower.endsWith(".appimage")
                || lower.endsWith(".pkg.tar.zst") || lower.endsWith(".snap")
                || lower.endsWith(".flatpakref")) return "Linux";
        return null;
    }

    public static List<String> fromAssets(List<Api.Asset> assets) {
        List<String> out = new ArrayList<>();
        if (assets == null) return out;
        for (Api.Asset a : assets) {
            String label = platformOfAsset(a.name == null ? "" : a.name);
            if (label != null && !out.contains(label)) out.add(label);
        }
        return out;
    }

    /** Cheap guess shown until the real release data arrives. */
    public static List<String> guess(Api.Repo repo) {
        List<String> out = new ArrayList<>();
        StringBuilder hay = new StringBuilder();
        hay.append(repo.name == null ? "" : repo.name).append(' ');
        hay.append(repo.desc == null ? "" : repo.desc).append(' ');
        if (repo.topics != null) {
            for (String t : repo.topics) hay.append(t).append(' ');
        }
        String s = hay.toString().toLowerCase(Locale.US);
        if (s.contains("android") || s.contains("apk") || "kotlin".equalsIgnoreCase(repo.lang)) {
            out.add("Android");
        }
        if (s.contains("windows") || s.contains("win32")) out.add("Windows");
        if (s.contains("macos") || s.contains("mac os") || s.contains("osx")) out.add("macOS");
        if (s.contains("linux") || s.contains("appimage")) out.add("Linux");
        if (s.contains("ios") || s.contains("iphone")) out.add("iOS");
        return out;
    }

    public static List<String> forRepo(Api.Repo repo) {
        String key = repo.key();
        synchronized (MEM) {
            List<String> hit = MEM.get(key);
            if (hit != null) return hit;
        }
        List<String> known = Store.platforms(key);
        if (!known.isEmpty()) RESOLVED.add(key);
        List<String> out = !known.isEmpty() ? known : guess(repo);
        synchronized (MEM) {
            MEM.put(key, out);
        }
        return out;
    }

    // -------------------------------------------------------- async lookup ---
    /**
     * Resolves the exact platforms from the newest release in the background.
     * Calls back on the main thread only when something new was found.
     */
    public static void resolve(final Api.Repo repo, final Core.Call<List<String>> cb) {
        final String key = repo.key();
        if (RESOLVED.contains(key)) return;
        if (rateLimited) return;
        if (!INFLIGHT.add(key)) return;
        if (BUDGET.decrementAndGet() < 0) {
            INFLIGHT.remove(key);
            return;
        }
        POOL.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    Api.Result<Api.Release> latest = Api.latest(repo.forge, repo.owner, repo.name);
                    if (!latest.isOk() || latest.value == null) {
                        if (latest.rateLimited) rateLimited = true;
                        return;
                    }
                    List<String> labels = fromAssets(latest.value.assets);
                    if (labels.isEmpty()) return;
                    Store.putPlatforms(key, labels);
                    RESOLVED.add(key);
                    synchronized (MEM) {
                        MEM.put(key, labels);
                    }
                    final List<String> out = labels;
                    Core.run(new Runnable() {
                        @Override
                        public void run() {
                            if (cb != null) cb.on(out);
                        }
                    });
                } catch (Throwable t) {
                    Core.Logs.w("platform lookup failed " + key + " " + t);
                } finally {
                    INFLIGHT.remove(key);
                }
            }
        });
    }
}

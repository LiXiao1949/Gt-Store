package app.sumi.store;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Local persistence: favourites, recents, installed apps, download history, settings. */
public final class Store {

    private static final String K_FAV = "favorites";
    private static final String K_RECENT = "recents";
    private static final String K_INSTALLED = "installed";
    private static final String K_HISTORY = "download_history";

    private Store() {
    }

    private static SharedPreferences p() {
        return Core.prefs(SumiApp.ctx());
    }

    // ---------------------------------------------------------- favourites ---
    public static List<String> favorites() {
        return toList(p().getString(K_FAV, "[]"));
    }

    public static boolean isFavorite(String key) {
        return favorites().contains(key);
    }

    public static boolean toggleFavorite(String key) {
        List<String> favs = favorites();
        boolean added;
        if (favs.contains(key)) {
            favs.remove(key);
            added = false;
        } else {
            favs.add(0, key);
            added = true;
        }
        p().edit().putString(K_FAV, toJson(favs)).apply();
        return added;
    }

    // ------------------------------------------------------------- recents ---
    public static List<String> recents() {
        return toList(p().getString(K_RECENT, "[]"));
    }

    public static void pushRecent(String key) {
        List<String> r = recents();
        r.remove(key);
        r.add(0, key);
        while (r.size() > 24) r.remove(r.size() - 1);
        p().edit().putString(K_RECENT, toJson(r)).apply();
    }

    // ----------------------------------------------------------- installed ---
    public static final class Installed {
        public String pkg = "";
        public String title = "";
        public String repoKey = "";
        public String forge = Api.GITHUB;
        public String owner = "";
        public String name = "";
        public String version = "";
        public String assetName = "";
        public String apkPath = "";
        public String iconUrl = "";
        public String sig = "";
        public String latestTag = "";
        public long installedAt;
        public long checkedAt;

        public JSONObject toJson() {
            JSONObject o = new JSONObject();
            try {
                o.put("pkg", pkg);
                o.put("title", title);
                o.put("repoKey", repoKey);
                o.put("forge", forge);
                o.put("owner", owner);
                o.put("name", name);
                o.put("version", version);
                o.put("assetName", assetName);
                o.put("apkPath", apkPath);
                o.put("iconUrl", iconUrl);
                o.put("sig", sig);
                o.put("latestTag", latestTag);
                o.put("installedAt", installedAt);
                o.put("checkedAt", checkedAt);
            } catch (Exception ignored) {
            }
            return o;
        }

        public static Installed from(JSONObject o) {
            Installed i = new Installed();
            i.pkg = Core.J.s(o, "pkg");
            i.title = Core.J.s(o, "title");
            i.repoKey = Core.J.s(o, "repoKey");
            i.forge = Core.J.s(o, "forge");
            i.owner = Core.J.s(o, "owner");
            i.name = Core.J.s(o, "name");
            i.version = Core.J.s(o, "version");
            i.assetName = Core.J.s(o, "assetName");
            i.apkPath = Core.J.s(o, "apkPath");
            i.iconUrl = Core.J.s(o, "iconUrl");
            i.sig = Core.J.s(o, "sig");
            i.latestTag = Core.J.s(o, "latestTag");
            i.installedAt = Core.J.l(o, "installedAt");
            i.checkedAt = Core.J.l(o, "checkedAt");
            return i;
        }

        public boolean hasUpdate() {
            return !latestTag.isEmpty() && !version.isEmpty() && Core.Version.compare(latestTag, version) > 0;
        }
    }

    public static Map<String, Installed> installed() {
        Map<String, Installed> out = new LinkedHashMap<>();
        try {
            JSONObject o = new JSONObject(p().getString(K_INSTALLED, "{}"));
            java.util.Iterator<String> it = o.keys();
            while (it.hasNext()) {
                String k = it.next();
                Installed i = Installed.from(o.optJSONObject(k));
                if (i.pkg == null || i.pkg.isEmpty()) i.pkg = k;
                out.put(k, i);
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    public static Installed installedFor(String pkg) {
        return installed().get(pkg);
    }

    public static void putInstalled(Installed item) {
        Map<String, Installed> all = installed();
        all.put(item.pkg, item);
        saveInstalled(all);
    }

    public static void removeInstalled(String pkg) {
        Map<String, Installed> all = installed();
        all.remove(pkg);
        saveInstalled(all);
    }

    public static void saveInstalled(Map<String, Installed> items) {
        JSONObject o = new JSONObject();
        try {
            for (Map.Entry<String, Installed> e : items.entrySet()) {
                o.put(e.getKey(), e.getValue().toJson());
            }
        } catch (Exception ignored) {
        }
        p().edit().putString(K_INSTALLED, o.toString()).apply();
    }

    // ------------------------------------------------------ recent search ---
    private static final String K_RECENT_SEARCH = "recent_searches";

    public static List<String> recentSearches() {
        return toList(p().getString(K_RECENT_SEARCH, "[]"));
    }

    public static void pushRecentSearch(String query) {
        String q = query == null ? "" : query.trim();
        if (q.isEmpty()) return;
        List<String> list = recentSearches();
        list.remove(q);
        list.add(0, q);
        while (list.size() > 10) list.remove(list.size() - 1);
        p().edit().putString(K_RECENT_SEARCH, toJson(list)).apply();
    }

    public static void clearRecentSearches() {
        p().edit().putString(K_RECENT_SEARCH, "[]").apply();
    }

    // ----------------------------------------------------------- platforms ---
    private static final String K_PLATFORMS = "platforms";

    public static List<String> platforms(String key) {
        List<String> out = new ArrayList<>();
        try {
            JSONObject all = new JSONObject(p().getString(K_PLATFORMS, "{}"));
            JSONArray arr = all.optJSONArray(key);
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    String v = arr.optString(i, "");
                    if (!v.isEmpty()) out.add(v);
                }
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    public static void putPlatforms(String key, List<String> values) {
        if (key == null || values == null || values.isEmpty()) return;
        Platforms.invalidate(key);
        try {
            JSONObject all = new JSONObject(p().getString(K_PLATFORMS, "{}"));
            JSONArray arr = new JSONArray();
            for (String v : values) arr.put(v);
            all.put(key, arr);
            p().edit().putString(K_PLATFORMS, all.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    // ------------------------------------------------------------- history ---
    public static void addHistory(String title, String asset, long size, String path) {
        try {
            JSONArray arr = new JSONArray(p().getString(K_HISTORY, "[]"));
            JSONObject o = new JSONObject();
            o.put("title", title);
            o.put("asset", asset);
            o.put("size", size);
            o.put("path", path);
            o.put("time", System.currentTimeMillis());
            JSONArray out = new JSONArray();
            out.put(o);
            for (int i = 0; i < arr.length() && i < 49; i++) out.put(arr.opt(i));
            p().edit().putString(K_HISTORY, out.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    public static JSONArray history() {
        try {
            return new JSONArray(p().getString(K_HISTORY, "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    // ------------------------------------------------------------- helpers ---
    private static List<String> toList(String json) {
        List<String> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                String s = arr.optString(i, "");
                if (!s.isEmpty()) out.add(s);
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private static String toJson(Collection<String> items) {
        JSONArray arr = new JSONArray();
        for (String s : items) arr.put(s);
        return arr.toString();
    }

    // -------------------------------------------------------------- export ---
    public static String backup() {
        JSONObject o = new JSONObject();
        try {
            o.put("format", "sumi-backup");
            o.put("version", 1);
            o.put("exportedAt", System.currentTimeMillis());
            o.put("favorites", new JSONArray(favorites()));
            o.put("recents", new JSONArray(recents()));
            JSONObject inst = new JSONObject();
            for (Map.Entry<String, Installed> e : installed().entrySet()) {
                inst.put(e.getKey(), e.getValue().toJson());
            }
            o.put("installed", inst);
            o.put("settings", new JSONObject()
                    .put("accent", Theme.accentId)
                    .put("expressive", Theme.expressive)
                    .put("follow_system_dark", Theme.followSystemDark)
                    .put("force_dark", Theme.forceDark)
                    .put("mirror_order", p().getString("mirror_order", "direct,ghfast,ghproxy,moeyy,ghps"))
                    .put("auto_check", p().getBoolean("auto_check", true))
                    .put("translate", p().getBoolean("translate", false))
                    .put("wifi_only", p().getBoolean("wifi_only", false))
                    .put("auto_install", p().getBoolean("auto_install", true))
                    .put("gh_token", p().getString("gh_token", "")));
        } catch (Exception ignored) {
        }
        return o.toString();
    }

    public static String restore(String json) {
        try {
            JSONObject o = new JSONObject(json);
            if (!"sumi-backup".equals(Core.J.s(o, "format"))) return "不是 Sumi 备份文件";
            JSONArray favs = Core.J.arr(o, "favorites");
            List<String> fl = new ArrayList<>();
            for (int i = 0; i < favs.length(); i++) fl.add(favs.optString(i));
            p().edit().putString(K_FAV, toJson(fl)).apply();
            JSONArray rec = Core.J.arr(o, "recents");
            List<String> rl = new ArrayList<>();
            for (int i = 0; i < rec.length(); i++) rl.add(rec.optString(i));
            p().edit().putString(K_RECENT, toJson(rl)).apply();
            JSONObject inst = Core.J.obj(o, "installed");
            if (inst != null) {
                Map<String, Installed> map = new LinkedHashMap<>();
                java.util.Iterator<String> it = inst.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    map.put(k, Installed.from(inst.optJSONObject(k)));
                }
                saveInstalled(map);
            }
            JSONObject s = Core.J.obj(o, "settings");
            if (s != null) {
                SharedPreferences.Editor e = p().edit();
                if (s.has("accent")) e.putString("accent", Core.J.s(s, "accent"));
                if (s.has("expressive")) e.putBoolean("expressive", Core.J.b(s, "expressive"));
                if (s.has("follow_system_dark")) e.putBoolean("follow_system_dark", Core.J.b(s, "follow_system_dark"));
                if (s.has("force_dark")) e.putBoolean("force_dark", Core.J.b(s, "force_dark"));
                if (s.has("mirror_order")) e.putString("mirror_order", Core.J.s(s, "mirror_order"));
                if (s.has("auto_check")) e.putBoolean("auto_check", Core.J.b(s, "auto_check"));
                if (s.has("translate")) e.putBoolean("translate", Core.J.b(s, "translate"));
                if (s.has("wifi_only")) e.putBoolean("wifi_only", Core.J.b(s, "wifi_only"));
                if (s.has("auto_install")) e.putBoolean("auto_install", Core.J.b(s, "auto_install"));
                if (s.has("gh_token")) e.putString("gh_token", Core.J.s(s, "gh_token"));
                e.apply();
                Theme.load();
            }
            return "已导入备份";
        } catch (Exception e) {
            return "备份解析失败：" + e;
        }
    }
}

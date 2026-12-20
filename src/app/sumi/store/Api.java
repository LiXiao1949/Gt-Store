package app.sumi.store;

import android.content.Context;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Forge clients: GitHub REST v3 and Gitea/Forgejo (Codeberg + custom hosts).
 * Everything is normalised into the small DTOs at the bottom of this file.
 */
public final class Api {

    public static final String GITHUB = "github";
    public static final String CODEBERG = "codeberg";

    private Api() {
    }

    // ------------------------------------------------------------- models ---
    public static final class Repo {
        public String forge = GITHUB;
        public String owner = "";
        public String name = "";
        public String fullName = "";
        public String desc = "";
        public String branch = "main";
        public String htmlUrl = "";
        public String avatarUrl = "";
        public String lang = "";
        public String license = "";
        public String homepage = "";
        public String updatedAt = "";
        public String pushedAt = "";
        public String createdAt = "";
        public int stars;
        public int forks;
        public int issues;
        public boolean archived;
        public boolean fork;
        public List<String> topics = new ArrayList<>();

        public String key() {
            return forge + ":" + owner + "/" + name;
        }

        public String rawBase() {
            if (GITHUB.equals(forge)) {
                return "https://raw.githubusercontent.com/" + owner + "/" + name + "/" + branch + "/";
            }
            String host = Gitea.hostFor(forge);
            return host + "/" + owner + "/" + name + "/raw/branch/" + branch + "/";
        }

        public String webUrl() {
            return "https://" + (GITHUB.equals(forge) ? "github.com" : Gitea.hostFor(forge)) + "/" + owner + "/" + name;
        }
    }

    public static final class Asset {
        public long id;
        public String name = "";
        public String url = "";
        public String contentType = "";
        public String digest = "";
        public long size;
        public int downloads;
        public String arch;   // arm64 / arm / x86_64 / x86 / universal / null
        public String kind;   // apk / exe / dmg / zip / deb / rpm / appimage / jar / other

        public boolean isAndroid() {
            return "apk".equals(kind);
        }
    }

    public static final class Release {
        public String tag = "";
        public String name = "";
        public String body = "";
        public String htmlUrl = "";
        public String publishedAt = "";
        public boolean prerelease;
        public boolean draft;
        public List<Asset> assets = new ArrayList<>();

        public String title() {
            return name == null || name.isEmpty() ? tag : name;
        }
    }

    public static final class Result<T> {
        public T value;
        public String error;
        public boolean rateLimited;

        static <T> Result<T> ok(T v) {
            Result<T> r = new Result<>();
            r.value = v;
            return r;
        }

        static <T> Result<T> err(String msg, boolean limited) {
            Result<T> r = new Result<>();
            r.error = msg;
            r.rateLimited = limited;
            return r;
        }

        public boolean isOk() {
            return value != null;
        }
    }

    // -------------------------------------------------------------- forges ---
    public static final class Gitea {
        public static String hostFor(String forge) {
            if (forge == null) return "codeberg.org";
            if (forge.startsWith("gitea:")) return forge.substring("gitea:".length());
            return "codeberg.org";
        }

        public static String idFor(String host) {
            return "gitea:" + host;
        }
    }

    // ------------------------------------------------------------ requests ---
    private static Map<String, String> ghHeaders() {
        Map<String, String> h = new HashMap<>();
        h.put("Accept", "application/vnd.github+json");
        h.put("X-GitHub-Api-Version", "2022-11-28");
        String token = Core.prefs(SumiApp.ctx()).getString("gh_token", "");
        if (token != null && !token.isEmpty()) h.put("Authorization", "Bearer " + token);
        return h;
    }

    private static String ghBase() {
        String b = Core.prefs(SumiApp.ctx()).getString("gh_api_base", "");
        if (b == null || b.isEmpty()) b = "https://api.github.com";
        if (b.endsWith("/")) b = b.substring(0, b.length() - 1);
        return b;
    }

    // -------------------------------------------------------------- search ---
    public static Result<List<Repo>> search(String forge, String query, String sort, int page) {
        String cacheKey = "search:" + forge + ":" + query + ":" + sort + ":" + page;
        Object cached = Core.Cache.get(cacheKey, 3 * 60 * 1000L);
        if (cached != null) //noinspection unchecked
            return Result.ok((List<Repo>) cached);
        String url;
        if (GITHUB.equals(forge)) {
            String q = Core.Http.urlEncode(query) + "&sort=" + sort + "&order=desc&per_page=24&page=" + page;
            url = ghBase() + "/search/repositories?q=" + q;
        } else {
            String host = Gitea.hostFor(forge);
            url = "https://" + host + "/api/v1/repos/search?q=" + Core.Http.urlEncode(query)
                    + "&sort=" + ("stars".equals(sort) ? "stars" : "updated") + "&order=desc&limit=24&page=" + page;
        }
        Core.Resp r = GITHUB.equals(forge) ? Core.Http.get(url, ghHeaders()) : Core.Http.get(url);
        if (r.code == 403 || r.code == 429) {
            return Result.err("GitHub 接口触发限流，请在设置里填入 Token 或稍后再试", true);
        }
        if (!r.ok()) return Result.err("搜索失败（HTTP " + r.code + "）", false);
        List<Repo> out = new ArrayList<>();
        if (GITHUB.equals(forge)) {
            JSONArray items = r.jsonArray();
            JSONObject o = r.json();
            JSONArray arr = o != null ? Core.J.arr(o, "items") : (items != null ? items : new JSONArray());
            for (int i = 0; i < arr.length(); i++) {
                Repo repo = parseGithubRepo(arr.optJSONObject(i));
                if (repo != null) out.add(repo);
            }
        } else {
            JSONObject o = r.json();
            JSONArray arr = o != null ? Core.J.arr(o, "data") : new JSONArray();
            for (int i = 0; i < arr.length(); i++) {
                Repo repo = parseGiteaRepo(arr.optJSONObject(i), Gitea.hostFor(forge));
                if (repo != null) out.add(repo);
            }
        }
        Core.Cache.put(cacheKey, out);
        return Result.ok(out);
    }

    /** Trending = stars in the last window, approximated with a push-date filter. */
    public static Result<List<Repo>> trending(String forge, String topic, String createdSince, int page) {
        StringBuilder q = new StringBuilder();
        if (createdSince != null && !createdSince.isEmpty()) {
            q.append("pushed:>").append(createdSince).append(' ');
        }
        q.append("stars:>200 ");
        q.append("fork:false ");
        if (topic != null && !topic.isEmpty()) q.append("topic:").append(topic).append(' ');
        if (GITHUB.equals(forge)) q.append("topic:android ");
        return search(forge, q.toString().trim(), "stars", page);
    }

    public static Result<List<Repo>> byTopic(String forge, String topic, int page) {
        if (GITHUB.equals(forge)) {
            return search(forge, "topic:" + topic + " stars:>50", "stars", page);
        }
        return search(forge, topic, "stars", page);
    }

    // ---------------------------------------------------------------- repo ---
    public static Result<Repo> repo(String forge, String owner, String name) {
        String cacheKey = "repo:" + forge + ":" + owner + "/" + name;
        Object cached = Core.Cache.get(cacheKey, 5 * 60 * 1000L);
        if (cached != null) return Result.ok((Repo) cached);
        Core.Resp r;
        if (GITHUB.equals(forge)) {
            r = Core.Http.get(ghBase() + "/repos/" + owner + "/" + name, ghHeaders());
            if (r.code == 403 || r.code == 429) return Result.err("GitHub 限流", true);
            if (!r.ok()) return Result.err("无法加载仓库（HTTP " + r.code + "）", false);
            Repo repo = parseGithubRepo(r.json());
            if (repo != null) Core.Cache.put(cacheKey, repo);
            return repo == null ? Result.<Repo>err("仓库数据异常", false) : Result.ok(repo);
        }
        String host = Gitea.hostFor(forge);
        r = Core.Http.get("https://" + host + "/api/v1/repos/" + owner + "/" + name);
        if (!r.ok()) return Result.err("无法加载仓库（HTTP " + r.code + "）", false);
        Repo repo = parseGiteaRepo(r.json(), host);
        if (repo != null) Core.Cache.put(cacheKey, repo);
        return repo == null ? Result.<Repo>err("仓库数据异常", false) : Result.ok(repo);
    }

    // ------------------------------------------------------------ releases ---
    public static Result<List<Release>> releases(String forge, String owner, String name) {
        String cacheKey = "releases:" + forge + ":" + owner + "/" + name;
        Object cached = Core.Cache.get(cacheKey, 4 * 60 * 1000L);
        if (cached != null) //noinspection unchecked
            return Result.ok((List<Release>) cached);
        Core.Resp r;
        if (GITHUB.equals(forge)) {
            r = Core.Http.get(ghBase() + "/repos/" + owner + "/" + name + "/releases?per_page=30", ghHeaders());
            if (r.code == 403 || r.code == 429) return Result.err("GitHub 限流", true);
            if (r.code == 404) return Result.ok(new ArrayList<Release>());
            if (!r.ok()) return Result.err("无法加载版本（HTTP " + r.code + "）", false);
            JSONArray arr = r.jsonArray();
            List<Release> out = new ArrayList<>();
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    Release rel = parseGithubRelease(arr.optJSONObject(i));
                    if (rel != null) out.add(rel);
                }
            }
            Core.Cache.put(cacheKey, out);
            return Result.ok(out);
        }
        String host = Gitea.hostFor(forge);
        r = Core.Http.get("https://" + host + "/api/v1/repos/" + owner + "/" + name + "/releases?limit=30&draft=false");
        if (!r.ok()) return Result.ok(new ArrayList<Release>());
        JSONArray arr = r.jsonArray();
        List<Release> out = new ArrayList<>();
        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                Release rel = parseGiteaRelease(arr.optJSONObject(i), host, owner, name);
                if (rel != null) out.add(rel);
            }
        }
        Core.Cache.put(cacheKey, out);
        return Result.ok(out);
    }

    public static Result<Release> latest(String forge, String owner, String name) {
        Result<List<Release>> all = releases(forge, owner, name);
        if (!all.isOk()) return Result.err(all.error, all.rateLimited);
        for (Release r : all.value) {
            if (!r.draft && !r.prerelease) return Result.ok(r);
        }
        return all.value.isEmpty() ? Result.<Release>err("暂无发布", false) : Result.ok(all.value.get(0));
    }

    // -------------------------------------------------------------- readme ---
    public static Result<String> readme(Repo repo) {
        String cacheKey = "readme:" + repo.key();
        Object cached = Core.Cache.get(cacheKey, 10 * 60 * 1000L);
        if (cached != null) return Result.ok((String) cached);
        String markdown = null;
        if (GITHUB.equals(repo.forge)) {
            Core.Resp r = Core.Http.get(ghBase() + "/repos/" + repo.owner + "/" + repo.name + "/readme", ghHeaders());
            if (r.ok()) {
                JSONObject o = r.json();
                String content = Core.J.s(o, "content");
                if (!content.isEmpty()) {
                    try {
                        byte[] raw = android.util.Base64.decode(content.replace("\n", ""), android.util.Base64.DEFAULT);
                        markdown = new String(raw, Core.UTF8);
                    } catch (Throwable ignored) {
                    }
                }
            }
        } else {
            String host = Gitea.hostFor(repo.forge);
            Core.Resp r = Core.Http.get("https://" + host + "/api/v1/repos/" + repo.owner + "/" + repo.name + "/readme");
            if (r.ok()) {
                JSONObject o = r.json();
                String content = Core.J.s(o, "content");
                if (!content.isEmpty()) {
                    try {
                        byte[] raw = android.util.Base64.decode(content, android.util.Base64.DEFAULT);
                        markdown = new String(raw, Core.UTF8);
                    } catch (Throwable ignored) {
                    }
                }
            }
        }
        if (markdown == null) {
            // fall back to well known file names through the raw host
            String[] names = {"README.md", "readme.md", "README.markdown", "README"};
            for (String n : names) {
                Core.Resp r = Core.Http.get(repo.rawBase() + n);
                if (r.ok() && r.body != null && !r.body.trim().isEmpty()) {
                    markdown = r.body;
                    break;
                }
            }
        }
        if (markdown == null) return Result.err("没有 README", false);
        Core.Cache.put(cacheKey, markdown);
        return Result.ok(markdown);
    }

    // -------------------------------------------------------------- assets ---
    public static String deviceAbi() {
        String[] abis = Build.SUPPORTED_ABIS;
        if (abis != null && abis.length > 0) return abis[0];
        return "arm64-v8a";
    }

    public static String archOf(String assetName) {
        String n = assetName.toLowerCase(Locale.US).replace('_', '-');
        if (containsWord(n, "universal") || containsWord(n, "noarch") || containsWord(n, "all-arch")
                || containsWord(n, "fat")) return "universal";
        if (containsWord(n, "aarch64") || containsWord(n, "arm64") || has(n, "arm64-v8a")
                || containsWord(n, "armv8") || containsWord(n, "v8a")) return "arm64";
        if (containsWord(n, "arm") || has(n, "armeabi-v7a") || containsWord(n, "armv7")
                || has(n, "v7a") || containsWord(n, "armhf")) return "arm";
        if (has(n, "x86-64") || containsWord(n, "amd64") || containsWord(n, "x64")
                || has(n, "x86-64")) return "x86_64";
        if (containsWord(n, "x86") || containsWord(n, "i386") || containsWord(n, "i686")
                || containsWord(n, "ia32") || containsWord(n, "386")) return "x86";
        if (containsWord(n, "riscv") || containsWord(n, "ppc") || containsWord(n, "mips")
                || containsWord(n, "sparc") || containsWord(n, "loong")) return "other";
        return null;
    }

    private static boolean has(String s, String sub) {
        return s.contains(sub);
    }

    private static boolean containsWord(String s, String w) {
        int idx = s.indexOf(w);
        while (idx >= 0) {
            boolean leftOk = idx == 0 || !Character.isLetterOrDigit(s.charAt(idx - 1));
            int end = idx + w.length();
            boolean rightOk = end >= s.length() || !Character.isLetterOrDigit(s.charAt(end));
            if (leftOk && rightOk) return true;
            idx = s.indexOf(w, idx + 1);
        }
        return false;
    }

    public static String kindOf(String name) {
        String n = name.toLowerCase(Locale.US);
        if (n.endsWith(".apk")) return "apk";
        if (n.endsWith(".aab")) return "aab";
        if (n.endsWith(".exe")) return "exe";
        if (n.endsWith(".msi")) return "msi";
        if (n.endsWith(".dmg")) return "dmg";
        if (n.endsWith(".pkg")) return "pkg";
        if (n.endsWith(".deb")) return "deb";
        if (n.endsWith(".rpm")) return "rpm";
        if (n.endsWith(".appimage")) return "appimage";
        if (n.endsWith(".jar")) return "jar";
        if (n.endsWith(".ipa")) return "ipa";
        if (n.endsWith(".zst") || n.endsWith(".tar.zst")) return "pkgtar";
        if (n.endsWith(".zip") || n.endsWith(".tar.gz") || n.endsWith(".tgz") || n.endsWith(".tar.xz"))
            return "zip";
        return "other";
    }

    /** Ordered candidates for this device, best first. */
    public static List<Asset> pickAssets(List<Asset> all, boolean androidOnly) {
        List<Asset> apks = new ArrayList<>();
        List<Asset> other = new ArrayList<>();
        String abi = deviceAbi();
        String arch = "arm64-v8a".equals(abi) ? "arm64" : abi.startsWith("armeabi") ? "arm" :
                "x86_64".equals(abi) ? "x86_64" : "x86";
        for (Asset a : all) {
            if (a.arch == null) a.arch = archOf(a.name);
            if (a.kind == null) a.kind = kindOf(a.name);
            if ("apk".equals(a.kind)) apks.add(a);
            else other.add(a);
        }
        final String want = arch;
        java.util.Collections.sort(apks, new java.util.Comparator<Asset>() {
            @Override
            public int compare(Asset a, Asset b) {
                return score(b, want) - score(a, want);
            }

            private int score(Asset a, String want) {
                int s = 0;
                if (a.arch == null) s += 5;
                else if ("universal".equals(a.arch)) s += 4;
                else if (want.equals(a.arch)) s += 6;
                if (a.name.toLowerCase(Locale.US).contains("release")) s += 1;
                if (a.name.toLowerCase(Locale.US).contains("debug")) s -= 3;
                return s;
            }
        });
        if (androidOnly) return apks;
        List<Asset> out = new ArrayList<>(apks);
        out.addAll(other);
        return out;
    }

    // -------------------------------------------------------------- parsing ---
    private static Repo parseGithubRepo(JSONObject o) {
        if (o == null) return null;
        Repo r = new Repo();
        r.forge = GITHUB;
        r.owner = Core.J.s(Core.J.obj(o, "owner"), "login");
        r.name = Core.J.s(o, "name");
        if (r.owner.isEmpty() || r.name.isEmpty()) return null;
        r.fullName = Core.J.s(o, "full_name");
        r.desc = Core.J.s(o, "description");
        r.branch = Core.J.s(o, "default_branch");
        if (r.branch.isEmpty()) r.branch = "main";
        r.htmlUrl = Core.J.s(o, "html_url");
        r.avatarUrl = Core.J.s(Core.J.obj(o, "owner"), "avatar_url");
        r.lang = Core.J.s(o, "language");
        JSONObject lic = Core.J.obj(o, "license");
        r.license = lic == null ? "" : Core.J.s(lic, "spdx_id");
        r.homepage = Core.J.s(o, "homepage");
        r.updatedAt = Core.J.s(o, "updated_at");
        r.pushedAt = Core.J.s(o, "pushed_at");
        r.createdAt = Core.J.s(o, "created_at");
        r.stars = Core.J.i(o, "stargazers_count");
        r.forks = Core.J.i(o, "forks_count");
        r.issues = Core.J.i(o, "open_issues_count");
        r.archived = Core.J.b(o, "archived");
        r.fork = Core.J.b(o, "fork");
        JSONArray topics = Core.J.arr(o, "topics");
        for (int i = 0; i < topics.length(); i++) r.topics.add(topics.optString(i));
        return r;
    }

    private static Repo parseGiteaRepo(JSONObject o, String host) {
        if (o == null) return null;
        Repo r = new Repo();
        r.forge = "codeberg.org".equals(host) ? CODEBERG : Gitea.idFor(host);
        r.owner = Core.J.s(Core.J.obj(o, "owner"), "login");
        r.name = Core.J.s(o, "name");
        if (r.owner.isEmpty() || r.name.isEmpty()) return null;
        r.fullName = Core.J.s(o, "full_name");
        r.desc = Core.J.s(o, "description");
        r.branch = Core.J.s(o, "default_branch");
        if (r.branch.isEmpty()) r.branch = "main";
        r.htmlUrl = Core.J.s(o, "html_url");
        r.avatarUrl = Core.J.s(Core.J.obj(o, "owner"), "avatar_url");
        r.lang = Core.J.s(o, "language");
        r.homepage = Core.J.s(o, "website");
        r.updatedAt = Core.J.s(o, "updated_at");
        r.pushedAt = r.updatedAt;
        r.createdAt = Core.J.s(o, "created_at");
        r.stars = Core.J.i(o, "stars_count");
        r.forks = Core.J.i(o, "forks_count");
        r.issues = Core.J.i(o, "open_issues_count");
        r.archived = Core.J.b(o, "archived");
        JSONArray topics = Core.J.arr(o, "topics");
        for (int i = 0; i < topics.length(); i++) r.topics.add(topics.optString(i));
        return r;
    }

    private static Release parseGithubRelease(JSONObject o) {
        if (o == null) return null;
        Release rel = new Release();
        rel.tag = Core.J.s(o, "tag_name");
        rel.name = Core.J.s(o, "name");
        rel.body = Core.J.s(o, "body");
        rel.htmlUrl = Core.J.s(o, "html_url");
        rel.publishedAt = Core.J.s(o, "published_at");
        rel.prerelease = Core.J.b(o, "prerelease");
        rel.draft = Core.J.b(o, "draft");
        JSONArray assets = Core.J.arr(o, "assets");
        for (int i = 0; i < assets.length(); i++) {
            JSONObject a = assets.optJSONObject(i);
            if (a == null) continue;
            Asset asset = new Asset();
            asset.id = Core.J.l(a, "id");
            asset.name = Core.J.s(a, "name");
            asset.url = Core.J.s(a, "browser_download_url");
            asset.contentType = Core.J.s(a, "content_type");
            asset.digest = Core.J.s(a, "digest");
            asset.size = Core.J.l(a, "size");
            asset.downloads = Core.J.i(a, "download_count");
            asset.arch = archOf(asset.name);
            asset.kind = kindOf(asset.name);
            rel.assets.add(asset);
        }
        return rel;
    }

    private static Release parseGiteaRelease(JSONObject o, String host, String owner, String name) {
        if (o == null) return null;
        Release rel = new Release();
        rel.tag = Core.J.s(o, "tag_name");
        rel.name = Core.J.s(o, "name");
        rel.body = Core.J.s(o, "body");
        rel.htmlUrl = Core.J.s(o, "html_url");
        rel.publishedAt = Core.J.s(o, "published_at");
        rel.prerelease = Core.J.b(o, "prerelease");
        rel.draft = Core.J.b(o, "draft");
        JSONArray assets = Core.J.arr(o, "assets");
        for (int i = 0; i < assets.length(); i++) {
            JSONObject a = assets.optJSONObject(i);
            if (a == null) continue;
            Asset asset = new Asset();
            asset.id = Core.J.l(a, "id");
            asset.name = Core.J.s(a, "name");
            asset.url = Core.J.s(a, "browser_download_url");
            if (asset.url.isEmpty()) {
                asset.url = "https://" + host + "/" + owner + "/" + name + "/releases/download/"
                        + rel.tag + "/" + asset.name;
            }
            asset.size = Core.J.l(a, "size");
            asset.downloads = Core.J.i(a, "download_count");
            asset.arch = archOf(asset.name);
            asset.kind = kindOf(asset.name);
            rel.assets.add(asset);
        }
        return rel;
    }

    // --------------------------------------------------------------- star ---
    public static boolean hasToken() {
        Context c = SumiApp.ctx();
        if (c == null) return false;
        String t = Core.prefs(c).getString("gh_token", "");
        return t != null && !t.trim().isEmpty();
    }

    private static String starUrl(Api.Repo repo) {
        if (GITHUB.equals(repo.forge)) {
            return ghBase() + "/user/starred/" + repo.owner + "/" + repo.name;
        }
        return "https://" + Gitea.hostFor(repo.forge) + "/api/v1/user/starred/"
                + repo.owner + "/" + repo.name;
    }

    private static Map<String, String> starHeaders(Api.Repo repo) {
        if (GITHUB.equals(repo.forge)) return ghHeaders();
        Map<String, String> h = new HashMap<>();
        h.put("Accept", "application/json");
        String token = Core.prefs(SumiApp.ctx()).getString("gh_token", "");
        if (token != null && !token.isEmpty()) h.put("Authorization", "token " + token);
        return h;
    }

    /** true = starred, false = not starred, error when the token is missing/invalid. */
    public static Result<Boolean> starState(Api.Repo repo) {
        if (!hasToken()) return Result.err("未登录", false);
        Core.Resp r = Core.Http.get(starUrl(repo), starHeaders(repo));
        if (r.code == 204) return Result.ok(true);
        if (r.code == 404) return Result.ok(false);
        if (r.code == 401) return Result.err("Token 无效", false);
        return Result.err("HTTP " + r.code, r.code == 403);
    }

    public static Result<Boolean> setStar(Api.Repo repo, boolean star) {
        if (!hasToken()) return Result.err("未登录", false);
        Core.Resp r = Core.Http.request(star ? "PUT" : "DELETE", starUrl(repo),
                starHeaders(repo), star ? "{}" : null);
        if (r.code == 204 || r.code == 200 || r.code == 205) return Result.ok(star);
        if (r.code == 401) return Result.err("Token 无效", false);
        if (r.code == 403) return Result.err("没有权限或触发限流", true);
        if (r.code == 404) return Result.err("找不到仓库", false);
        return Result.err("HTTP " + r.code, false);
    }

    // ------------------------------------------------------------ mirrors ---
    public static final class Mirror {
        public final String id;
        public final String name;
        public final String template; // null = direct

        public Mirror(String id, String name, String template) {
            this.id = id;
            this.name = name;
            this.template = template;
        }

        public String rewrite(String url) {
            if (template == null) return url;
            return template.replace("{url}", url);
        }
    }

    public static final List<Mirror> MIRRORS = java.util.Arrays.asList(
            new Mirror("direct", "直连 GitHub", null),
            new Mirror("ghfast", "ghfast.top", "https://ghfast.top/{url}"),
            new Mirror("ghproxy", "gh-proxy.com", "https://gh-proxy.com/{url}"),
            new Mirror("moeyy", "github.moeyy.xyz", "https://github.moeyy.xyz/{url}"),
            new Mirror("ghps", "ghps.cc", "https://ghps.cc/{url}"),
            new Mirror("99988866", "gh.api.99988866.xyz", "https://gh.api.99988866.xyz/{url}")
    );

    public static List<String> mirrorChain(String url) {
        List<String> out = new ArrayList<>();
        android.content.SharedPreferences p = Core.prefs(SumiApp.ctx());
        String pref = p.getString("mirror_order", "direct,ghfast,ghproxy,moeyy,ghps");
        java.util.Set<String> enabled = new java.util.HashSet<>();
        for (String s : pref.split(",")) enabled.add(s.trim());
        for (Mirror m : MIRRORS) {
            if (m.template == null || enabled.contains(m.id)) out.add(m.rewrite(url));
        }
        if (!out.contains(url)) out.add(url);
        return out;
    }
}

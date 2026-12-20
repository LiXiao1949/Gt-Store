package app.sumi.store;

import org.json.JSONArray;

/** Release-note translation through the public translate endpoint, cached per release. */
public final class Translate {

    private Translate() {
    }

    public static boolean enabled() {
        return Core.prefs(SumiApp.ctx()).getBoolean("translate", false);
    }

    public static String cached(String key) {
        Object o = Core.Cache.get("tr:" + key, 24L * 3600_000L);
        return o == null ? null : (String) o;
    }

    /** Blocking call; run it off the main thread. */
    public static String translate(String text, String key) {
        if (text == null || text.trim().isEmpty()) return "";
        String hit = cached(key);
        if (hit != null) return hit;
        StringBuilder out = new StringBuilder();
        int i = 0;
        int chunk = 1600;
        while (i < text.length()) {
            int end = Math.min(text.length(), i + chunk);
            if (end < text.length()) {
                int br = text.lastIndexOf('\n', end);
                if (br > i + 400) end = br;
            }
            String part = text.substring(i, end);
            String tr = one(part);
            out.append(tr == null ? part : tr);
            i = end;
        }
        String result = out.toString();
        Core.Cache.put("tr:" + key, result);
        return result;
    }

    private static String one(String q) {
        try {
            String url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=zh-CN&dt=t&q="
                    + Core.Http.urlEncode(q);
            Core.Resp r = Core.Http.get(url);
            if (!r.ok()) return null;
            JSONArray arr = r.jsonArray();
            if (arr == null || arr.length() == 0) return null;
            JSONArray sentences = arr.optJSONArray(0);
            if (sentences == null) return null;
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < sentences.length(); i++) {
                JSONArray s = sentences.optJSONArray(i);
                if (s != null && s.length() > 0) {
                    String piece = s.optString(0, "");
                    sb.append(piece);
                }
            }
            return sb.length() == 0 ? null : sb.toString();
        } catch (Throwable t) {
            Core.Logs.w("translate failed " + t);
            return null;
        }
    }
}

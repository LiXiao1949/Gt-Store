package app.sumi.store;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Interpolator;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/** Shared helpers: ui thread, metrics, colours, prefs, logging, http, json, versioning. */
public final class Core {

    public static final Charset UTF8 = Charset.forName("UTF-8");

    private Core() {
    }

    // ------------------------------------------------------------- thread ---
    public static final Handler MAIN = new Handler(Looper.getMainLooper());

    public static void run(Runnable r) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            r.run();
        } else {
            MAIN.post(r);
        }
    }

    public static void post(Runnable r) {
        MAIN.post(r);
    }

    public static void postDelayed(Runnable r, long ms) {
        MAIN.postDelayed(r, ms);
    }

    public static void back(Runnable r) {
        new Thread(r, "sumi-bg").start();
    }

    public interface Call<T> {
        void on(T value);
    }

    public interface Fn<T, R> {
        R apply(T value);
    }

    public interface Act {
        void run();
    }

    // ------------------------------------------------------------ metrics ---
    public static float dp(Context c, float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics());
    }

    public static int dpi(Context c, float v) {
        return Math.round(dp(c, v));
    }

    public static int sp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, c.getResources().getDisplayMetrics()));
    }

    public static int screenWidth(Context c) {
        DisplayMetrics m = c.getResources().getDisplayMetrics();
        return m.widthPixels;
    }

    public static boolean isDark(Context c) {
        int mode = c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return mode == Configuration.UI_MODE_NIGHT_YES;
    }

    // ------------------------------------------------------------ colours ---
    public static int alpha(int color, float a) {
        return (color & 0x00FFFFFF) | (Math.round(255 * Math.max(0f, Math.min(1f, a))) << 24);
    }

    public static int mix(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int aa = (a >>> 24), ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int ba = (b >>> 24), br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        return (Math.round(aa + (ba - aa) * t) << 24)
                | (Math.round(ar + (br - ar) * t) << 16)
                | (Math.round(ag + (bg - ag) * t) << 8)
                | Math.round(ab + (bb - ab) * t);
    }

    public static int darken(int color, float amount) {
        return mix(color, 0xFF000000, amount);
    }

    public static int lighten(int color, float amount) {
        return mix(color, 0xFFFFFFFF, amount);
    }

    public static int tone(int base, float luminance) {
        // crude tonal mapping: pull a hue toward black/white to reach a target lightness
        float[] hsv = new float[3];
        Color.colorToHSV(base, hsv);
        hsv[2] = Math.max(0f, Math.min(1f, luminance));
        int out = Color.HSVToColor(hsv);
        // soften saturation for very light tones like Material tonal palettes
        float sat = hsv[1] * (luminance > 0.8f ? 0.35f : luminance > 0.6f ? 0.55f : 0.9f);
        float[] hsv2 = new float[3];
        Color.colorToHSV(out, hsv2);
        hsv2[1] = Math.min(1f, sat);
        return Color.HSVToColor(hsv2);
    }

    public static int blendOver(int fg, int bg) {
        float a = ((fg >>> 24) & 0xFF) / 255f;
        if (a >= 0.999f) return fg;
        int r = Math.round(((fg >> 16) & 0xFF) * a + ((bg >> 16) & 0xFF) * (1 - a));
        int g = Math.round(((fg >> 8) & 0xFF) * a + ((bg >> 8) & 0xFF) * (1 - a));
        int b = Math.round((fg & 0xFF) * a + (bg & 0xFF) * (1 - a));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    public static boolean isLight(int color) {
        double lum = (0.299 * ((color >> 16) & 0xFF) + 0.587 * ((color >> 8) & 0xFF) + 0.114 * (color & 0xFF)) / 255.0;
        return lum > 0.6;
    }

    // ----------------------------------------------------------- drawables ---
    public static GradientDrawable roundRect(int color, float radiusDp, Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(color);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static GradientDrawable roundRectCorners(int color, Context c, float topLeft, float topRight,
                                                    float bottomRight, float bottomLeft) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(color);
        d.setCornerRadii(new float[]{
                dp(c, topLeft), dp(c, topLeft),
                dp(c, topRight), dp(c, topRight),
                dp(c, bottomRight), dp(c, bottomRight),
                dp(c, bottomLeft), dp(c, bottomLeft)});
        return d;
    }

    public static GradientDrawable roundedStroke(int fill, int strokeColor, float radiusDp, int strokeDp, Context c) {
        GradientDrawable d = roundRect(fill, radiusDp, c);
        d.setStroke(dpi(c, strokeDp), strokeColor);
        return d;
    }

    public static void ripple(View v, int color) {
        Drawable content = v.getBackground();
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(0xFFFFFFFF);
        if (content instanceof GradientDrawable) {
            GradientDrawable g = (GradientDrawable) content;
            mask.setCornerRadius(dp(v.getContext(), 24));
        }
        RippleDrawable r = new RippleDrawable(ColorStateList.valueOf(alpha(color, 0.16f)), content, mask);
        v.setBackground(r);
    }

    public static void rippleRounded(View v, int color, float radiusDp) {
        Drawable content = v.getBackground();
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(0xFFFFFFFF);
        mask.setCornerRadius(dp(v.getContext(), radiusDp));
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(alpha(color, 0.16f)), content, mask));
    }

    public static void pressable(final View v, final float scale) {
        v.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, android.view.MotionEvent e) {
                switch (e.getActionMasked()) {
                    case android.view.MotionEvent.ACTION_DOWN:
                        view.animate().scaleX(scale).scaleY(scale).setDuration(120)
                                .setInterpolator(Motion.standardSpatial()).start();
                        break;
                    case android.view.MotionEvent.ACTION_UP:
                    case android.view.MotionEvent.ACTION_CANCEL:
                        view.animate().scaleX(1f).scaleY(1f).setDuration(240)
                                .setInterpolator(Motion.spring(0.34f)).start();
                        break;
                }
                return false;
            }
        });
    }

    // -------------------------------------------------------------- text ----
    public static Typeface font(String family) {
        return Typeface.create(family, Typeface.NORMAL);
    }

    public static Typeface medium() {
        return Typeface.create("sans-serif-medium", Typeface.NORMAL);
    }

    public static Typeface bold() {
        return Typeface.create("sans-serif", Typeface.BOLD);
    }

    public static CharSequence join(CharSequence sep, List<?> items) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append(sep);
            sb.append(items.get(i));
        }
        return sb;
    }

    public static String fmtBytes(long bytes) {
        if (bytes <= 0) return "--";
        String[] u = {"B", "KB", "MB", "GB"};
        double v = bytes;
        int i = 0;
        while (v >= 1024 && i < u.length - 1) {
            v /= 1024;
            i++;
        }
        return String.format(Locale.US, i == 0 ? "%.0f %s" : "%.1f %s", v, u[i]);
    }

    public static String fmtCount(int n) {
        if (n >= 1000000) return String.format(Locale.US, "%.1fM", n / 1000000f);
        if (n >= 1000) return String.format(Locale.US, "%.1fk", n / 1000f);
        return String.valueOf(n);
    }

    public static String ago(String iso) {
        long t = parseTime(iso);
        if (t <= 0) return "";
        long d = (System.currentTimeMillis() - t) / 1000L;
        if (d < 60) return "刚刚";
        if (d < 3600) return (d / 60) + " 分钟前";
        if (d < 86400) return (d / 3600) + " 小时前";
        if (d < 86400 * 30) return (d / 86400) + " 天前";
        if (d < 86400 * 365) return (d / (86400 * 30)) + " 个月前";
        return (d / (86400 * 365)) + " 年前";
    }

    public static long parseTime(String iso) {
        if (iso == null || iso.length() < 10) return 0;
        try {
            java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
            f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
            return f.parse(iso.substring(0, 19)).getTime();
        } catch (Exception e) {
            try {
                java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US);
                return f.parse(iso.substring(0, 10)).getTime();
            } catch (Exception e2) {
                return 0;
            }
        }
    }

    public static String date(String iso) {
        long t = parseTime(iso);
        if (t <= 0) return "";
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        return f.format(new java.util.Date(t));
    }

    // ------------------------------------------------------------- prefs ----
    public static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("sumi", Context.MODE_PRIVATE);
    }

    // -------------------------------------------------------------- logs ----
    public static final class Logs {
        private static final List<String> LINES = Collections.synchronizedList(new ArrayList<String>());
        private static final int MAX = 600;
        private static File file;

        public static void init(Context c) {
            file = new File(c.getFilesDir(), "sumi.log");
        }

        public static void add(String level, String msg) {
            String line = new java.text.SimpleDateFormat("HH:mm:ss", Locale.US).format(new java.util.Date())
                    + " " + level + " " + msg;
            LINES.add(line);
            while (LINES.size() > MAX) LINES.remove(0);
            if (file != null && (level.equals("E") || level.equals("W"))) {
                try {
                    if (file.length() > 256 * 1024) {
                        //noinspection ResultOfMethodCallIgnored
                        file.delete();
                    }
                    OutputStream os = new FileOutputStream(file, true);
                    os.write((line + "\n").getBytes(UTF8));
                    os.close();
                } catch (IOException ignored) {
                }
            }
        }

        public static void d(String m) {
            add("D", m);
        }

        public static void w(String m) {
            add("W", m);
        }

        public static void e(String m) {
            add("E", m);
        }

        public static String dump() {
            synchronized (LINES) {
                StringBuilder sb = new StringBuilder();
                for (String l : LINES) sb.append(l).append('\n');
                return sb.toString();
            }
        }

        public static void clear() {
            LINES.clear();
            if (file != null) //noinspection ResultOfMethodCallIgnored
                file.delete();
        }
    }

    // --------------------------------------------------------------- http ---
    public static final class Resp {
        public final int code;
        public final String body;
        public final Map<String, List<String>> headers;

        Resp(int code, String body, Map<String, List<String>> headers) {
            this.code = code;
            this.body = body;
            this.headers = headers;
        }

        public boolean ok() {
            return code >= 200 && code < 400;
        }

        public JSONObject json() {
            try {
                return new JSONObject(body);
            } catch (Exception e) {
                return null;
            }
        }

        public JSONArray jsonArray() {
            try {
                return new JSONArray(body);
            } catch (Exception e) {
                return null;
            }
        }
    }

    public static final class Http {
        public static String UA = "GtStore/1.1.0 (Android)";

        public static Resp get(String url, Map<String, String> headers) {
            return request("GET", url, headers, null);
        }

        public static Resp get(String url) {
            return get(url, null);
        }

        public static Resp request(String method, String url, Map<String, String> headers, String body) {
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(url).openConnection();
                conn.setRequestMethod(method);
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(25000);
                conn.setInstanceFollowRedirects(true);
                conn.setRequestProperty("User-Agent", UA);
                conn.setRequestProperty("Accept-Encoding", "gzip");
                if (headers != null) {
                    for (Map.Entry<String, String> e : headers.entrySet()) {
                        conn.setRequestProperty(e.getKey(), e.getValue());
                    }
                }
                if (body != null) {
                    conn.setDoOutput(true);
                    conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                    OutputStream os = conn.getOutputStream();
                    os.write(body.getBytes(UTF8));
                    os.close();
                }
                int code = conn.getResponseCode();
                InputStream is = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
                String text = "";
                if (is != null) {
                    String enc = conn.getContentEncoding();
                    if ("gzip".equalsIgnoreCase(enc)) is = new GZIPInputStream(is);
                    text = readAll(is);
                }
                Logs.d(method + " " + url + " -> " + code);
                return new Resp(code, text, conn.getHeaderFields());
            } catch (Exception e) {
                Logs.w(method + " " + url + " failed: " + e);
                return new Resp(-1, "", null);
            } finally {
                if (conn != null) conn.disconnect();
            }
        }

        public static String readAll(InputStream is) throws IOException {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
            is.close();
            return new String(bos.toByteArray(), UTF8);
        }

        public static String urlEncode(String s) {
            try {
                return URLEncoder.encode(s, "UTF-8");
            } catch (Exception e) {
                return s;
            }
        }
    }

    // -------------------------------------------------------------- cache ---
    public static final class Cache {
        private static final java.util.HashMap<String, Object[]> MEM = new java.util.HashMap<>();

        public static Object get(String key, long ttlMs) {
            synchronized (MEM) {
                Object[] v = MEM.get(key);
                if (v == null) return null;
                if (System.currentTimeMillis() - (Long) v[1] > ttlMs) {
                    MEM.remove(key);
                    return null;
                }
                return v[0];
            }
        }

        public static void put(String key, Object value) {
            synchronized (MEM) {
                MEM.put(key, new Object[]{value, System.currentTimeMillis()});
            }
        }

        public static void clear() {
            synchronized (MEM) {
                MEM.clear();
            }
        }
    }

    // ------------------------------------------------------------ version ---
    public static final class Version {
        public static int[] parts(String s) {
            if (s == null) return new int[]{0};
            s = s.trim();
            if (s.startsWith("v") || s.startsWith("V")) s = s.substring(1);
            StringBuilder num = new StringBuilder();
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                if (Character.isDigit(c) || c == '.') num.append(c);
                else break;
            }
            String[] bits = num.toString().split("\\.");
            int[] out = new int[Math.max(1, bits.length)];
            for (int i = 0; i < bits.length; i++) {
                try {
                    out[i] = Integer.parseInt(bits[i]);
                } catch (Exception e) {
                    out[i] = 0;
                }
            }
            return out;
        }

        /** >0 when a is newer than b. */
        public static int compare(String a, String b) {
            int[] x = parts(a), y = parts(b);
            int n = Math.max(x.length, y.length);
            for (int i = 0; i < n; i++) {
                int xi = i < x.length ? x[i] : 0;
                int yi = i < y.length ? y[i] : 0;
                if (xi != yi) return xi > yi ? 1 : -1;
            }
            return 0;
        }
    }

    // -------------------------------------------------------------- json ----
    public static final class J {
        public static String s(JSONObject o, String k) {
            String v = o == null ? null : o.optString(k, null);
            return v == null || "null".equals(v) ? "" : v;
        }

        public static int i(JSONObject o, String k) {
            return o == null ? 0 : o.optInt(k, 0);
        }

        public static long l(JSONObject o, String k) {
            return o == null ? 0 : o.optLong(k, 0);
        }

        public static boolean b(JSONObject o, String k) {
            return o != null && o.optBoolean(k, false);
        }

        public static JSONObject obj(JSONObject o, String k) {
            return o == null ? null : o.optJSONObject(k);
        }

        public static JSONArray arr(JSONObject o, String k) {
            JSONArray a = o == null ? null : o.optJSONArray(k);
            return a == null ? new JSONArray() : a;
        }
    }

    // --------------------------------------------------------------- misc ---
    public static void toast(final Context c, final String msg) {
        run(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(c, msg, Toast.LENGTH_SHORT).show();
            }
        });
    }

    public static int statusBarHeight(Context c) {
        int id = c.getResources().getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? c.getResources().getDimensionPixelSize(id) : dpi(c, 24);
    }

    public static int navBarHeight(Context c) {
        int id = c.getResources().getIdentifier("navigation_bar_height", "dimen", "android");
        return id > 0 ? c.getResources().getDimensionPixelSize(id) : dpi(c, 48);
    }
}

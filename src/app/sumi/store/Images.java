package app.sumi.store;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.util.LruCache;
import android.widget.ImageView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Tiny async image loader with memory + disk cache. */
public final class Images {

    private static final ExecutorService POOL = Executors.newFixedThreadPool(4);
    private static final LruCache<String, Bitmap> MEM = new LruCache<String, Bitmap>(24 * 1024 * 1024) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount();
        }
    };
    private static File dir;

    private Images() {
    }

    public static void init(Context c) {
        dir = new File(c.getCacheDir(), "img");
        if (!dir.exists()) //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
    }

    public static Bitmap cached(String url) {
        if (url == null) return null;
        return MEM.get(url);
    }

    public static void load(final String url, final int targetPx, final Core.Call<Bitmap> cb) {
        if (url == null || url.isEmpty()) {
            cb.on(null);
            return;
        }
        Bitmap mem = MEM.get(url);
        if (mem != null) {
            cb.on(mem);
            return;
        }
        POOL.execute(new Runnable() {
            @Override
            public void run() {
                Bitmap bmp = null;
                try {
                    File f = fileFor(url);
                    if (f.exists()) {
                        bmp = decode(f, targetPx);
                    }
                    if (bmp == null) {
                        bmp = download(url, targetPx);
                        if (bmp != null) {
                            save(bmp, url);
                        }
                    }
                } catch (Throwable t) {
                    Core.Logs.w("image load failed " + url + " " + t);
                }
                final Bitmap out = bmp;
                if (out != null) MEM.put(url, out);
                Core.run(new Runnable() {
                    @Override
                    public void run() {
                        cb.on(out);
                    }
                });
            }
        });
    }

    private static File fileFor(String url) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] d = md.digest(url.getBytes(Core.UTF8));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return new File(dir, sb.toString() + ".img");
        } catch (Exception e) {
            return new File(dir, "x" + Math.abs(url.hashCode()) + ".img");
        }
    }

    private static void save(Bitmap bmp, String url) {
        try {
            trimCache();
            FileOutputStream fos = new FileOutputStream(fileFor(url));
            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.close();
        } catch (Exception ignored) {
        }
    }

    /** Drops the oldest cached images once the folder grows past ~60 MB. */
    private static void trimCache() {
        if (dir == null) return;
        File[] files = dir.listFiles();
        if (files == null || files.length < 200) return;
        long total = 0;
        for (File f : files) total += f.length();
        if (total < 60L * 1024 * 1024) return;
        java.util.Arrays.sort(files, new java.util.Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                return Long.compare(a.lastModified(), b.lastModified());
            }
        });
        for (int i = 0; i < files.length / 2; i++) {
            //noinspection ResultOfMethodCallIgnored
            files[i].delete();
        }
    }

    private static Bitmap decode(File f, int targetPx) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getAbsolutePath(), o);
            int scale = 1;
            if (targetPx > 0) {
                while (o.outWidth / (scale * 2) >= targetPx) scale *= 2;
            }
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = scale;
            return BitmapFactory.decodeFile(f.getAbsolutePath(), o2);
        } catch (Throwable t) {
            return null;
        }
    }

    private static Bitmap download(String url, int targetPx) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(25000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent", Core.Http.UA);
            InputStream is = conn.getInputStream();
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = 1;
            Bitmap bmp = BitmapFactory.decodeStream(is, null, o);
            is.close();
            if (bmp != null && targetPx > 0 && bmp.getWidth() > targetPx * 2) {
                Bitmap scaled = Bitmap.createScaledBitmap(bmp, targetPx * 2,
                        Math.max(1, bmp.getHeight() * targetPx * 2 / Math.max(1, bmp.getWidth())), true);
                return scaled;
            }
            return bmp;
        } catch (Throwable t) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /** Image view that loads a remote bitmap into itself. */
    public static final class AsyncImage extends ImageView {
        private String current;
        private boolean circle;

        public AsyncImage(Context c) {
            super(c);
            setScaleType(ScaleType.CENTER_CROP);
        }

        public void circle(boolean b) {
            circle = b;
            if (!b) {
                setClipToOutline(false);
                setOutlineProvider(android.view.ViewOutlineProvider.BACKGROUND);
                return;
            }
            setClipToOutline(true);
            setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override
                public void getOutline(android.view.View v, android.graphics.Outline outline) {
                    outline.setOval(0, 0, v.getWidth(), v.getHeight());
                }
            });
        }

        public void placeholder(Drawable d) {
            setImageDrawable(d);
        }

        public void load(String url, int targetPx) {
            current = url;
            setAlpha(0.25f);
            Images.load(url, targetPx, new Core.Call<Bitmap>() {
                @Override
                public void on(Bitmap bmp) {
                    if (bmp == null) return;
                    if (current == null || !current.equals(url)) return;
                    setImageBitmap(bmp);
                    animate().alpha(1f).setDuration(260).start();
                }
            });
        }

        public void clear() {
            current = null;
            setImageDrawable(null);
        }
    }
}

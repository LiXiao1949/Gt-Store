package app.sumi.store;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.DocumentsContract;
import android.provider.MediaStore;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Where finished APKs are stored: the system Download folder by default, or a folder
 * the user picked through the system document picker.
 */
public final class Storage {

    public static final String PREF_KEY = "download_dir";
    public static final String PREFIX_TREE = "tree:";
    public static final String MIME_APK = "application/vnd.android.package-archive";

    private Storage() {
    }

    public static String defaultLabel() {
        return "Download（系统下载目录）";
    }

    public static String currentLabel(Context c) {
        String v = Core.prefs(c).getString(PREF_KEY, "");
        if (v == null || v.isEmpty()) return defaultLabel();
        if (v.startsWith(PREFIX_TREE)) {
            String name = treeName(c, Uri.parse(v.substring(PREFIX_TREE.length())));
            return name.isEmpty() ? "自选文件夹" : "自选文件夹 · " + name;
        }
        return v;
    }

    public static boolean isCustom(Context c) {
        String v = Core.prefs(c).getString(PREF_KEY, "");
        return v != null && !v.isEmpty();
    }

    public static void setCustomTree(Context c, Uri tree) {
        Core.prefs(c).edit().putString(PREF_KEY, PREFIX_TREE + tree.toString()).apply();
    }

    public static void resetDefault(Context c) {
        Core.prefs(c).edit().remove(PREF_KEY).apply();
    }

    private static String treeName(Context c, Uri tree) {
        try {
            Uri doc = DocumentsContract.buildDocumentUriUsingTree(
                    tree, DocumentsContract.getTreeDocumentId(tree));
            String[] cols = {DocumentsContract.Document.COLUMN_DISPLAY_NAME};
            android.database.Cursor cur = c.getContentResolver().query(doc, cols, null, null, null);
            if (cur != null) {
                try {
                    if (cur.moveToFirst()) {
                        String n = cur.getString(0);
                        if (n != null && !n.isEmpty()) return n;
                    }
                } finally {
                    cur.close();
                }
            }
        } catch (Throwable ignored) {
        }
        String id = DocumentsContract.getTreeDocumentId(tree);
        int i = id.lastIndexOf(':');
        return i >= 0 ? id.substring(i + 1) : id;
    }

    /** Copies {@code src} into the configured folder. Returns a readable location or null. */
    public static String save(Context c, File src, String displayName) {
        try {
            String pref = Core.prefs(c).getString(PREF_KEY, "");
            if (pref != null && pref.startsWith(PREFIX_TREE)) {
                return saveToTree(c, Uri.parse(pref.substring(PREFIX_TREE.length())), src, displayName);
            }
            return saveToDownloads(c, src, displayName);
        } catch (Throwable t) {
            Core.Logs.w("save to storage failed: " + t);
            return null;
        }
    }

    private static String saveToDownloads(Context c, File src, String name) throws Exception {
        if (Build.VERSION.SDK_INT >= 29) {
            ContentResolver res = c.getContentResolver();
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.Downloads.DISPLAY_NAME, name);
            cv.put(MediaStore.Downloads.MIME_TYPE, MIME_APK);
            cv.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
            cv.put(MediaStore.Downloads.IS_PENDING, 1);
            Uri uri = res.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
            if (uri == null) throw new java.io.IOException("无法创建下载文件");
            try (InputStream in = new FileInputStream(src);
                 OutputStream out = res.openOutputStream(uri)) {
                if (out == null) throw new java.io.IOException("无法写入下载文件");
                copy(in, out);
            }
            ContentValues done = new ContentValues();
            done.put(MediaStore.Downloads.IS_PENDING, 0);
            res.update(uri, done, null, null);
            return "Download/" + name;
        }
        // Legacy storage (Android 6-9)
        File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        if (dir != null) {
            if (!dir.exists()) //noinspection ResultOfMethodCallIgnored
                dir.mkdirs();
            File dst = new File(dir, name);
            try (InputStream in = new FileInputStream(src);
                 OutputStream out = new FileOutputStream(dst)) {
                copy(in, out);
            }
            return "Download/" + name;
        }
        return null;
    }

    private static String saveToTree(Context c, Uri tree, File src, String name) throws Exception {
        ContentResolver res = c.getContentResolver();
        Uri doc = DocumentsContract.createDocument(res, tree, MIME_APK, name);
        if (doc == null) throw new java.io.IOException("无法在所选文件夹创建文件");
        try (InputStream in = new FileInputStream(src);
             OutputStream out = res.openOutputStream(doc)) {
            if (out == null) throw new java.io.IOException("无法写入所选文件夹");
            copy(in, out);
        }
        return treeName(c, tree) + "/" + name;
    }

    private static void copy(InputStream in, OutputStream out) throws Exception {
        byte[] buf = new byte[64 * 1024];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        out.flush();
    }

    public static Intent pickFolderIntent() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        return i;
    }
}

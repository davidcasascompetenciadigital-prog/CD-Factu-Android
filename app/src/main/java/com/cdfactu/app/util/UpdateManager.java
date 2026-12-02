package com.cdfactu.app.util;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Comprueba en GitHub si existe una versión más reciente de CD Factu y
 * descarga el APK de actualización.
 */
public final class UpdateManager {

    public static final String RELEASES_URL =
            "https://api.github.com/repos/davidcasascompetenciadigital-prog/CD-Factu-Android/releases/latest";
    public static final String UPDATE_APK_NAME = "CD-Factu-update.apk";

    private UpdateManager() {}

    public interface Callback {
        void onResult(UpdateInfo info); // null si no hay actualización o error
    }

    public static class UpdateInfo {
        public String version;
        public String downloadUrl;
        public String releaseNotes;
        public long size;
    }

    public interface ProgressListener {
        void onProgress(int total, int done);
    }

    /** Comprueba si hay actualización en un hilo en segundo plano. */
    public static void check(Context ctx, Callback cb) {
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(RELEASES_URL).openConnection();
                c.setRequestProperty("Accept", "application/vnd.github+json");
                c.setRequestProperty("User-Agent", "CD-Factu-Android");
                c.setConnectTimeout(15000);
                c.setReadTimeout(15000);
                if (c.getResponseCode() != 200) {
                    post(cb, null);
                    return;
                }
                String body = readStream(c.getInputStream());
                c.disconnect();

                JSONObject json = new JSONObject(body);
                String tag = json.optString("tag_name", "").trim();
                String version = tag.startsWith("v") || tag.startsWith("V") ? tag.substring(1) : tag;

                String apkUrl = null;
                long size = 0;
                JSONArray assets = json.optJSONArray("assets");
                if (assets != null) {
                    for (int i = 0; i < assets.length(); i++) {
                        JSONObject a = assets.getJSONObject(i);
                        String name = a.optString("name", "");
                        if (name.toLowerCase().endsWith(".apk")) {
                            apkUrl = a.optString("browser_download_url", null);
                            size = a.optLong("size", 0);
                            // Preferir el APK de release si está disponible
                            if (name.toLowerCase().contains("release")) break;
                        }
                    }
                }
                if (apkUrl == null) {
                    post(cb, null);
                    return;
                }

                String current = ctx.getPackageManager()
                        .getPackageInfo(ctx.getPackageName(), 0).versionName;
                if (compareVersions(version, current) > 0) {
                    UpdateInfo info = new UpdateInfo();
                    info.version = version;
                    info.downloadUrl = apkUrl;
                    info.releaseNotes = json.optString("body", "");
                    info.size = size;
                    post(cb, info);
                } else {
                    post(cb, null);
                }
            } catch (Exception e) {
                post(cb, null);
            }
        }).start();
    }

    /** Descarga el APK de actualización a la caché de la app. */
    public static File download(Context ctx, String url, ProgressListener listener) throws Exception {
        File dir = ctx.getExternalCacheDir();
        if (dir == null) dir = ctx.getCacheDir();
        File out = new File(dir, UPDATE_APK_NAME);
        if (out.exists()) out.delete();

        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setRequestProperty("User-Agent", "CD-Factu-Android");
        c.setConnectTimeout(30000);
        c.setReadTimeout(60000);
        int total = c.getContentLength();
        try (InputStream in = c.getInputStream();
             FileOutputStream fos = new FileOutputStream(out)) {
            byte[] buf = new byte[8192];
            int n;
            long done = 0;
            while ((n = in.read(buf)) > 0) {
                fos.write(buf, 0, n);
                done += n;
                if (listener != null) listener.onProgress(total, (int) done);
            }
            fos.flush();
        }
        c.disconnect();
        return out;
    }

    public static int compareVersions(String a, String b) {
        String[] pa = a == null ? new String[0] : a.split("\\.");
        String[] pb = b == null ? new String[0] : b.split("\\.");
        int n = Math.max(pa.length, pb.length);
        for (int i = 0; i < n; i++) {
            int va = i < pa.length ? parseInt(pa[i]) : 0;
            int vb = i < pb.length ? parseInt(pb[i]) : 0;
            if (va != vb) return Integer.compare(va, vb);
        }
        return 0;
    }

    private static int parseInt(String s) {
        StringBuilder sb = new StringBuilder();
        for (char ch : s.toCharArray()) if (Character.isDigit(ch)) sb.append(ch);
        if (sb.length() == 0) return 0;
        try {
            return Integer.parseInt(sb.toString());
        } catch (Exception e) {
            return 0;
        }
    }

    private static String readStream(InputStream in) throws Exception {
        StringBuilder sb = new StringBuilder();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) sb.append(new String(buf, 0, n, "UTF-8"));
        in.close();
        return sb.toString();
    }

    private static void post(Callback cb, UpdateInfo info) {
        new Handler(Looper.getMainLooper()).post(() -> cb.onResult(info));
    }
}

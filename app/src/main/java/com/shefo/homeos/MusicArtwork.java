package com.shefo.homeos;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.widget.ImageView;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.security.MessageDigest;

/** Small disk-backed artwork loader. Never performs image IO or decoding on the UI thread. */
public final class MusicArtwork {
    private MusicArtwork() {}
    public static void load(Activity activity, String server, String token, String path,
                            ImageView target, int fallback) {
        if (path == null || path.length() == 0) { target.setImageResource(fallback); return; }
        target.setTag(path);
        File dir = new File(activity.getCacheDir(), "music-art");
        if (!dir.exists()) dir.mkdirs();
        final File cached = new File(dir, key(path) + ".img");
        new Thread(() -> {
            Bitmap bitmap = decode(cached);
            if (bitmap != null) {
                final Bitmap ready = bitmap;
                activity.runOnUiThread(() -> { if (path.equals(target.getTag())) target.setImageBitmap(ready); });
                return;
            }
            HttpURLConnection connection = null;
            File temp = new File(dir, key(path) + ".tmp");
            try {
                String url = server + "/api/audio/art?path=" + URLEncoder.encode(path, "UTF-8");
                connection = (HttpURLConnection) new URL(url).openConnection();
                connection.setConnectTimeout(4000);
                connection.setReadTimeout(7000);
                connection.setRequestProperty("X-API-Token", token == null ? "" : token);
                connection.setRequestProperty("Accept", "image/*");
                int code = connection.getResponseCode();
                if (code < 200 || code >= 300) throw new Exception("HTTP " + code);
                InputStream in = connection.getInputStream();
                FileOutputStream out = new FileOutputStream(temp);
                byte[] buffer = new byte[8192]; int count; long total = 0;
                while ((count = in.read(buffer)) > 0) {
                    total += count; if (total > 12L * 1024L * 1024L) throw new Exception("Artwork too large");
                    out.write(buffer, 0, count);
                }
                out.flush(); out.close(); in.close();
                if (temp.length() > 0) {
                    if (cached.exists()) cached.delete();
                    if (!temp.renameTo(cached)) throw new Exception("Artwork cache write failed");
                }
                final Bitmap loaded = decode(cached);
                activity.runOnUiThread(() -> {
                    if (path.equals(target.getTag())) {
                        if (loaded != null) target.setImageBitmap(loaded);
                        else target.setImageResource(fallback);
                    }
                });
            } catch (Exception error) {
                temp.delete();
                activity.runOnUiThread(() -> { if (path.equals(target.getTag())) target.setImageResource(fallback); });
            } finally { if (connection != null) connection.disconnect(); }
        }, "shefo-artwork-cache").start();
    }
    private static Bitmap decode(File file) {
        if (file == null || !file.isFile() || file.length() == 0) return null;
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true; BitmapFactory.decodeFile(file.getAbsolutePath(), bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
        int sample = 1;
        while (bounds.outWidth / sample > 640 || bounds.outHeight / sample > 640) sample *= 2;
        BitmapFactory.Options options = new BitmapFactory.Options(); options.inSampleSize = sample;
        return BitmapFactory.decodeFile(file.getAbsolutePath(), options);
    }
    private static String key(String value) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-1").digest(value.getBytes("UTF-8"));
            StringBuilder result = new StringBuilder();
            for (byte b : bytes) result.append(String.format("%02x", b & 255));
            return result.toString();
        } catch (Exception e) { return Integer.toHexString(value.hashCode()); }
    }
}

package com.shefo.homeos;

import android.content.Context;
import android.os.SystemClock;
import org.conscrypt.Conscrypt;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.Security;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Internet-backed UTC clock plus the current Africa/Cairo UTC offset.
 * Uses elapsedRealtime after synchronization, so device clock edits do not move alarms.
 */
public final class InternetClock {
    private static final String PREFS = "shefo_internet_clock";
    private static final String UTC_URL = "https://timeapi.io/api/Time/current/zone?timeZone=UTC";
    private static final String CAIRO_URL = "https://timeapi.io/api/Time/current/zone?timeZone=Africa%2FCairo";
    private InternetClock() {}

    public static long now(Context context) {
        android.content.SharedPreferences p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        long base = p.getLong("epoch", 0L);
        long elapsed = p.getLong("elapsed", 0L);
        if (base > 0L && elapsed > 0L && SystemClock.elapsedRealtime() >= elapsed)
            return base + (SystemClock.elapsedRealtime() - elapsed);
        return System.currentTimeMillis();
    }

    public static long cairoOffset(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getLong("cairo_offset", TimeZone.getTimeZone("Africa/Cairo").getOffset(System.currentTimeMillis()));
    }

    public static boolean isSynchronized(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong("epoch", 0L) > 0L;
    }

    public static void sync(Context context, Runnable completion) {
        final Context app = context.getApplicationContext();
        new Thread(() -> {
            try {
                if (Security.getProvider("Conscrypt") == null)
                    Security.insertProviderAt(Conscrypt.newProvider(), 1);
                long utcBefore = SystemClock.elapsedRealtime();
                long utc = readEpoch(UTC_URL);
                long utcAfter = SystemClock.elapsedRealtime();
                long cairoBefore = SystemClock.elapsedRealtime();
                long cairoPseudo = readEpoch(CAIRO_URL);
                long cairoAfter = SystemClock.elapsedRealtime();
                long utcMid = utcBefore + (utcAfter - utcBefore) / 2L;
                long cairoMid = cairoBefore + (cairoAfter - cairoBefore) / 2L;
                long offset = cairoPseudo - utc - (cairoMid - utcMid);
                app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                        .putLong("epoch", utc)
                        .putLong("elapsed", utcMid)
                        .putLong("cairo_offset", offset)
                        .putLong("synced_at_elapsed", cairoAfter)
                        .apply();
            } catch (Exception ignored) {
                // Keep the last known good internet clock. The app remains usable offline.
            } finally {
                if (completion != null) completion.run();
            }
        }, "shefo-internet-clock").start();
    }

    private static long readEpoch(String endpoint) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(endpoint).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(8000);
        c.setUseCaches(false);
        c.setRequestProperty("Accept", "application/json");
        try {
            int code = c.getResponseCode();
            if (code < 200 || code >= 300) throw new Exception("Time service HTTP " + code);
            java.io.BufferedReader r = new java.io.BufferedReader(
                    new java.io.InputStreamReader(c.getInputStream(), "UTF-8"));
            StringBuilder body = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) body.append(line);
            r.close();
            String value = new JSONObject(body.toString()).getString("dateTime");
            if (value.length() < 19) throw new Exception("Invalid time response");
            SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
            f.setLenient(false);
            f.setTimeZone(TimeZone.getTimeZone("UTC"));
            Date parsed = f.parse(value.substring(0, 19));
            if (parsed == null) throw new Exception("Invalid time value");
            return parsed.getTime();
        } finally {
            c.disconnect();
        }
    }
}

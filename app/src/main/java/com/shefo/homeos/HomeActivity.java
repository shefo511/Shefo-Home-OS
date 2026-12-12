package com.shefo.homeos;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.Handler;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.graphics.BitmapFactory;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import org.conscrypt.Conscrypt;
import java.security.Security;
import java.security.KeyStore;
import java.security.cert.CertificateFactory;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.io.ByteArrayInputStream;
import android.util.Base64;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.File;
import java.io.FileOutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.Socket;
import java.net.InetAddress;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.SSLContext;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class HomeActivity extends Activity {
    // Additional public roots for legacy Android trust stores. These are official CA roots;
    // normal platform trust remains enabled and hostname verification is still performed by HTTPS.
    private static final String[] LEGACY_CA_ROOTS = new String[] {
        "MIICjzCCAhWgAwIBAgIQXIuZxVqUxdJxVt7NiYDMJjAKBggqhkjOPQQDAzCBiDELMAkGA1UEBhMCVVMxEzARBgNVBAgTCk5ldyBKZXJzZXkxFDASBgNVBAcTC0plcnNleSBDaXR5MR4wHAYDVQQKExVUaGUgVVNFUlRSVVNUIE5ldHdvcmsxLjAsBgNVBAMTJVVTRVJUcnVzdCBFQ0MgQ2VydGlmaWNhdGlvbiBBdXRob3JpdHkwHhcNMTAwMjAxMDAwMDAwWhcNMzgwMTE4MjM1OTU5WjCBiDELMAkGA1UEBhMCVVMxEzARBgNVBAgTCk5ldyBKZXJzZXkxFDASBgNVBAcTC0plcnNleSBDaXR5MR4wHAYDVQQKExVUaGUgVVNFUlRSVVNUIE5ldHdvcmsxLjAsBgNVBAMTJVVTRVJUcnVzdCBFQ0MgQ2VydGlmaWNhdGlvbiBBdXRob3JpdHkwdjAQBgcqhkjOPQIBBgUrgQQAIgNiAAQarFRaqfloI+d61SRvU8Za2EurxtW20eZzca7dnNYMYf3boIkDuAUU7FfO7l0/4iGzzvfUinngo4N+LZfQYcTxmdwlkWOrfzCjtHDix6EznPO/LlxTsV+zfTJ/ijTjeXmjQjBAMB0GA1UdDgQWBBQ64QmG1M8ZwpZ2dEl23OA1xmNjmjAOBgNVHQ8BAf8EBAMCAQYwDwYDVR0TAQH/BAUwAwEB/zAKBggqhkjOPQQDAwNoADBlAjA2Z6EWCNzklwBBHU6+4WMBzzuqQhFkoJ2UOQIReVx7Hfpkue4WQrO/isIJxOzksU0CMQDpKmFHjFJKS04YcPbWRNZu9YO6bVi9JNlWSOrvxKJGgYhqOkbRqZtNyWHa0V1Xahg=",
        "MIICOjCCAcGgAwIBAgIQQvLM2htpN0RfFf51KBC49DAKBggqhkjOPQQDAzBfMQswCQYDVQQGEwJHQjEYMBYGA1UEChMPU2VjdGlnbyBMaW1pdGVkMTYwNAYDVQQDEy1TZWN0aWdvIFB1YmxpYyBTZXJ2ZXIgQXV0aGVudGljYXRpb24gUm9vdCBFNDYwHhcNMjEwMzIyMDAwMDAwWhcNNDYwMzIxMjM1OTU5WjBfMQswCQYDVQQGEwJHQjEYMBYGA1UEChMPU2VjdGlnbyBMaW1pdGVkMTYwNAYDVQQDEy1TZWN0aWdvIFB1YmxpYyBTZXJ2ZXIgQXV0aGVudGljYXRpb24gUm9vdCBFNDYwdjAQBgcqhkjOPQIBBgUrgQQAIgNiAAR2+pmpbiDt+dd34wc7qNs9Xzjoq1WmVk/WSOrsfy2qw7LFeeyZYX8QeccCWvkEN/U0NSt3zn8gj1KjAIns1aeibVvjS5KToID1AZTc8GgHHs3u/iVStSBDHBv+6xnOQ6OjQjBAMB0GA1UdDgQWBBTRItpMWfFLXyY4qp3W7usNw/upYTAOBgNVHQ8BAf8EBAMCAYYwDwYDVR0TAQH/BAUwAwEB/zAKBggqhkjOPQQDAwNnADBkAjAn7qRaqCG76UeXlImldCBteU/IvZNeWBj7LRoAasm4PdCkT0RHlAFWovgzJQxC36oCMB3q4S6ILuH5px0CMk7yn2xVdOOurvulGu7t0vzCAxHrRVxgED1cf5kDW21USAGKcw==",
        "MIIFazCCA1OgAwIBAgIRAIIQz7DSQONZRGPgu2OCiwAwDQYJKoZIhvcNAQELBQAwTzELMAkGA1UEBhMCVVMxKTAnBgNVBAoTIEludGVybmV0IFNlY3VyaXR5IFJlc2VhcmNoIEdyb3VwMRUwEwYDVQQDEwxJU1JHIFJvb3QgWDEwHhcNMTUwNjA0MTEwNDM4WhcNMzUwNjA0MTEwNDM4WjBPMQswCQYDVQQGEwJVUzEpMCcGA1UEChMgSW50ZXJuZXQgU2VjdXJpdHkgUmVzZWFyY2ggR3JvdXAxFTATBgNVBAMTDElTUkcgUm9vdCBYMTCCAiIwDQYJKoZIhvcNAQEBBQADggIPADCCAgoCggIBAK3oJHP0FDfzm54rVygch77ct984kIxuPOZXoHj3dcKi/vVqbvYATyjb3miGbESTtrFj/RQSa78f0uoxmyF+0TM8ukj13Xnfs7j/EvEhmkvBioZxaUpmZmyPfjxwv60pIgbz5MDmgK7iS4+3mX6UA5/TR5d8mUgjU+g4rk8Kb4Mu0UlXjIB0ttov0DiNewNwIRt18jA8+o+u3dpjq+sWT8KOEUt+zwvo/7V3LvSye0rgTBIlDHCNAymg4VMk7BPZ7hm/ELNKjD+Jo2FR3qyHB5T0Y3HsLuJvW5iB4YlcNHlsdu87kGJ55tukmi8mxdAQ4Q7e2RCOFvu396j3x+UCB5iPNgiV5+I3lg02dZ77DnKxHZu8A/lJBdiB3QW0KtZB6awBdpUKD9jf1b0SHzUvKBds0pjBqAlkd25HN7rOrFleaJ1/ctaJxQZBKT5ZPt0m9STJEadao0xAH0ahmbWnOlFuhjuefXKnEgV4We0+UXgVCwOPjdAvBbI+e0ocS3MFEvzG6uBQE3xDk3SzynTnjh8BCNAw1FtxNrQHusEwMFxIt4I7mKZ9YIqioymCzLq9gwQbooMDQaHWBfEbwrbwqHyGO0aoSCqI3Haadr8faqU9GY/rOPNk3sgrDQoo//fb4hVC1CLQJ13hef4Y53CIrU7m2Ys6xt0nUW7/vGT1M0NPAgMBAAGjQjBAMA4GA1UdDwEB/wQEAwIBBjAPBgNVHRMBAf8EBTADAQH/MB0GA1UdDgQWBBR5tFnme7bl5AFzgAiIyBpY9umbbjANBgkqhkiG9w0BAQsFAAOCAgEAVR9YqbyyqFDQDLHYGmkgJykIrGF1XIpu+ILlaS/V9lZLubhzEFnTIZd+50xx+7LSYK05qAvqFyFWhfFQDlnrzuBZ6brJFe+GnY+EgPbk6ZGQ3BebYhtF8GaV0nxvwuo77x/Py9auJ/GpsMiu/X1+mvoiBOv/2X/qkSsisRcOj/KKNFtY2PwByVS5uCbMiogziUwthDyC3+6WVwW6LLv3xLfHTjuCvjHIInNzktHCgKQ5ORAzI4JMPJ+GslWYHb4phowim57iaztXOoJwTdwJx4nLCgdNbOhdjsnvzqvHu7UrTkXWStAmzOVyyghqpZXjFaH3pO3JLF+l+/+sKAIuvtd7u+Nxe5AW0wdeRlN8NwdCjNPElpzVmbUq4JUagEiuTDkHzsxHpFKVK7q4+63SM1N95R1NbdWhscdCb+ZAJzVcoyi3B43njTOQ5yOf+1CceWxG1bQVs5ZufpsMljq4Ui0/1lvh+wjChP4kqKOJ2qxq4RgqsahDYVvTH9w7jXbyLeiNdd8XM2w9U/t7y0Ff/9yi0GE44Za4rF2LN9d11TPAmRGunUHBcnWEvgJBQl9nJEiU0Zsnvgc/ubhPgXRR4Xq37Z0j4r7g1SgEEzwxA57demyPxgcYxn/eR44/KJ4EBs+lVDR3veyJm+kXQ99b21/+jh5Xos1AnX5iItreGCc="
    };

    private SSLSocketFactory tls12SocketFactory() throws Exception {
        TrustManagerFactory platformFactory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        platformFactory.init((KeyStore) null);
        X509TrustManager platformTrust = findX509TrustManager(platformFactory.getTrustManagers());

        KeyStore extraStore = KeyStore.getInstance(KeyStore.getDefaultType());
        extraStore.load(null, null);
        CertificateFactory certificates = CertificateFactory.getInstance("X.509");
        for (int i = 0; i < LEGACY_CA_ROOTS.length; i++) {
            byte[] der = Base64.decode(LEGACY_CA_ROOTS[i], Base64.DEFAULT);
            X509Certificate certificate = (X509Certificate) certificates.generateCertificate(new ByteArrayInputStream(der));
            extraStore.setCertificateEntry("shefo-extra-root-" + i, certificate);
        }
        TrustManagerFactory extraFactory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        extraFactory.init(extraStore);
        X509TrustManager extraTrust = findX509TrustManager(extraFactory.getTrustManagers());

        SSLContext context = SSLContext.getInstance("TLSv1.2");
        context.init(null, new TrustManager[] { new CompositeTrustManager(platformTrust, extraTrust) }, null);
        return new Tls12SocketFactory(context.getSocketFactory());
    }

    private static X509TrustManager findX509TrustManager(TrustManager[] managers) throws Exception {
        for (TrustManager manager : managers) {
            if (manager instanceof X509TrustManager) return (X509TrustManager) manager;
        }
        throw new Exception("No X509 trust manager available");
    }

    private static class CompositeTrustManager implements X509TrustManager {
        private final X509TrustManager platform;
        private final X509TrustManager additional;
        CompositeTrustManager(X509TrustManager platform, X509TrustManager additional) {
            this.platform = platform;
            this.additional = additional;
        }
        @Override public void checkClientTrusted(X509Certificate[] chain, String authType) throws CertificateException {
            try { platform.checkClientTrusted(chain, authType); }
            catch (CertificateException e) { additional.checkClientTrusted(chain, authType); }
        }
        @Override public void checkServerTrusted(X509Certificate[] chain, String authType) throws CertificateException {
            try { platform.checkServerTrusted(chain, authType); }
            catch (CertificateException e) { additional.checkServerTrusted(chain, authType); }
        }
        @Override public X509Certificate[] getAcceptedIssuers() {
            X509Certificate[] a = platform.getAcceptedIssuers();
            X509Certificate[] b = additional.getAcceptedIssuers();
            X509Certificate[] all = new X509Certificate[a.length + b.length];
            System.arraycopy(a, 0, all, 0, a.length);
            System.arraycopy(b, 0, all, a.length, b.length);
            return all;
        }
    }

    private static class Tls12SocketFactory extends SSLSocketFactory {
        private final SSLSocketFactory delegate;
        Tls12SocketFactory(SSLSocketFactory delegate) { this.delegate = delegate; }
        private Socket enable(Socket socket) {
            if (socket instanceof SSLSocket) {
                ((SSLSocket) socket).setEnabledProtocols(new String[] {"TLSv1.2"});
            }
            return socket;
        }
        @Override public String[] getDefaultCipherSuites() { return delegate.getDefaultCipherSuites(); }
        @Override public String[] getSupportedCipherSuites() { return delegate.getSupportedCipherSuites(); }
        @Override public Socket createSocket(Socket s, String h, int p, boolean a) throws java.io.IOException { return enable(delegate.createSocket(s, h, p, a)); }
        @Override public Socket createSocket(String h, int p) throws java.io.IOException { return enable(delegate.createSocket(h, p)); }
        @Override public Socket createSocket(String h, int p, InetAddress l, int lp) throws java.io.IOException { return enable(delegate.createSocket(h, p, l, lp)); }
        @Override public Socket createSocket(InetAddress h, int p) throws java.io.IOException { return enable(delegate.createSocket(h, p)); }
        @Override public Socket createSocket(InetAddress h, int p, InetAddress l, int lp) throws java.io.IOException { return enable(delegate.createSocket(h, p, l, lp)); }
        @Override public Socket createSocket() throws java.io.IOException { return enable(delegate.createSocket()); }
    }
    private void installModernTlsProvider() {
        try {
            if (Security.getProvider("Conscrypt") == null) {
                Security.insertProviderAt(Conscrypt.newProvider(), 1);
            }
        } catch (Exception ignored) {
            // The normal platform provider remains available as a fallback.
        }
    }

    private static final String DEFAULT_SERVER = "http://192.168.100.5:8001";
    private static final long REFRESH_MS = 30000L;
    private static int BG = Color.rgb(8, 12, 11);
    private static int PANEL = Color.argb(224, 19, 25, 22);
    private static int PANEL_ALT = Color.argb(224, 24, 32, 27);
    private static int GREEN = Color.rgb(174, 255, 75);
    private static int MUTED = Color.rgb(139, 151, 142);
    private static int WHITE = Color.rgb(239, 245, 239);

    private final Handler handler = new Handler();
    private TextView connectionText, espText, devicesText, timersText;
    private TextView clockText, dateText, deviceCountText, timerCountText, deviceListText, infoText;
    private TextView homeTrackName, homeTrackArtist, homeVolumeText, homePlayButton, homeVolumeLabel;
    private ImageView homeAlbumArt;
    private SeekBar homeVolumeSlider, homeTrackProgress;
    private String lastHomeArtPath = "";
    private TextView weatherCityText, weatherTempText, weatherConditionText;
    private long lastWeatherRefresh = 0;

    private LinearLayout deviceGrid;
    private TextView appleClimateCount,appleLightsCount,appleSecurityCount,appleSpeakersCount;
    private String serverUrl, apiToken;
    private long lastInteraction;
    private boolean ambient = false;
    private JSONArray homeLibrary = new JSONArray();
    private volatile boolean homeLibraryLoading = false;
    private volatile boolean homeLibraryLoaded = false;
    private int pendingHomeTrackDelta = 0;
    private final Runnable idleRunnable = () -> { if (!isFinishing()) enterAod(); };
    private volatile boolean refreshing = false;
    private long lastHomeVolumeRefresh = 0;
    private long homeSeekPendingUntil = 0;

    private final Runnable homeAudioTicker = new Runnable() {
        @Override public void run() { refreshHomeAudio(); refreshMasterVolume(); handler.postDelayed(this, 1000); }
    };

    private final Runnable internetClockSyncRunnable = new Runnable() {
        @Override public void run() {
            AlarmReceiver.scheduleClockSync(HomeActivity.this);
            InternetClock.sync(HomeActivity.this, () -> runOnUiThread(() -> {
                updateClock();
                AlarmReceiver.rescheduleAll(HomeActivity.this);
            }));
        }
    };

    private final Runnable refreshRunnable = new Runnable() {
        @Override public void run() {
            updateClock();
            refreshCore();
            refreshHomeAudio();
            refreshMasterVolume();
            refreshWeather();
            handler.postDelayed(this, REFRESH_MS);
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        installModernTlsProvider();
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        serverUrl = getPreferences(MODE_PRIVATE).getString("server", DEFAULT_SERVER);
        apiToken = getPreferences(MODE_PRIVATE).getString("api_token", "");
        lastInteraction = System.currentTimeMillis();
        GREEN = getSharedPreferences("shefo_ui_prefs", MODE_PRIVATE).getInt("accent", Color.rgb(174,255,75));
        applyThemeColors();
        buildUi();
        handler.post(refreshRunnable);
        handler.post(homeAudioTicker);
        loadHomeLibrary();
        handler.postDelayed(idleRunnable, 180000L);
        handler.postDelayed(() -> checkForUpdates(true), 20000L);
    }

    private void applyThemeColors(){int[] c=ShefoTheme.colors(this);BG=c[0];PANEL=c[1];PANEL_ALT=c[2];WHITE=c[3];MUTED=c[4];GREEN=c[5];}
    private int dp(float value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable surface(int color, int strokeColor, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(ShefoTheme.cornerRadius(getSharedPreferences("shefo_ui_prefs",MODE_PRIVATE).getInt("theme",0),radius)));
        if (strokeColor != Color.TRANSPARENT) d.setStroke(dp(1), strokeColor);
        return d;
    }

    private TextView text(String value, int size, int color) {
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setIncludeFontPadding(false);
        v.setTypeface(ShefoTypography.get(this, Typeface.NORMAL));
        return v;
    }

    private TextView eyebrow(String value) {
        TextView v = text(value, 10, MUTED);
        v.setTypeface(ShefoTypography.get(this, Typeface.BOLD));
        return v;
    }

    private LinearLayout vertical() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout horizontal() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    private void buildUi() {
        int selectedTheme=getSharedPreferences("shefo_ui_prefs",MODE_PRIVATE).getInt("theme",0);
        if(ShefoTheme.isApple(selectedTheme)){buildAppleHomeUi();return;}
        LinearLayout root = vertical();
        applyHomeBackground(root);
        LinearLayout content = vertical();
        content.setPadding(dp(20), dp(10), dp(20), dp(12));

        LinearLayout header = horizontal();
        LinearLayout brandBlock = vertical();
        TextView brand = text("shefo", 27, WHITE);
        brand.setTypeface(ShefoTypography.get(this, Typeface.BOLD));
        TextView subtitle = eyebrow("HOME  /  LOCAL DISPLAY");
        subtitle.setPadding(0, dp(4), 0, 0);
        brandBlock.addView(brand);
        brandBlock.addView(subtitle);
        header.addView(brandBlock, new LinearLayout.LayoutParams(0, -2, 1));

        LinearLayout timeBlock = vertical();
        timeBlock.setGravity(Gravity.RIGHT);
        clockText = text("--:--", 52, WHITE);
        clockText.setTypeface(ShefoTypography.get(this, Typeface.NORMAL));
        dateText = text("--", 11, MUTED);
        dateText.setGravity(Gravity.RIGHT);
        dateText.setPadding(0, dp(3), 0, 0);
        timeBlock.addView(clockText);
        timeBlock.addView(dateText);
        header.addView(timeBlock);
        ImageView moon=new ImageView(this);moon.setImageResource(android.R.drawable.ic_menu_recent_history);moon.setColorFilter(GREEN);moon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);moon.setBackground(surface(PANEL,ShefoTheme.surfaceStroke(getSharedPreferences("shefo_ui_prefs",MODE_PRIVATE).getInt("theme",0)),18));
        LinearLayout.LayoutParams moonParams=new LinearLayout.LayoutParams(dp(48),dp(48));moonParams.leftMargin=dp(12);header.addView(moon,moonParams);moon.setOnClickListener(v->enterAod());
        ImageView settings=new ImageView(this);settings.setImageResource(android.R.drawable.ic_menu_preferences);settings.setColorFilter(GREEN);settings.setScaleType(ImageView.ScaleType.CENTER_INSIDE);settings.setBackground(surface(PANEL,ShefoTheme.surfaceStroke(getSharedPreferences("shefo_ui_prefs",MODE_PRIVATE).getInt("theme",0)),18));
        LinearLayout.LayoutParams settingsParams=new LinearLayout.LayoutParams(dp(48),dp(48));settingsParams.leftMargin=dp(8);header.addView(settings,settingsParams);settings.setOnClickListener(v->showSettingsDialog());content.addView(header);

        View line = new View(this);
        line.setBackgroundColor(Color.rgb(37, 48, 40));
        LinearLayout.LayoutParams lineParams = new LinearLayout.LayoutParams(-1, dp(1));
        lineParams.topMargin = dp(15);
        lineParams.bottomMargin = dp(15);
        content.addView(line, lineParams);

        LinearLayout statusRow = horizontal();
        statusRow.addView(statusCard("CORE SERVER", "CHECKING…", true), new LinearLayout.LayoutParams(0, dp(82), 1));
        View gap = new View(this);
        statusRow.addView(gap, new LinearLayout.LayoutParams(dp(10), 1));
        statusRow.addView(statusCard("ESP8266", "WAITING…", false), new LinearLayout.LayoutParams(0, dp(82), 1));
        content.addView(statusRow);
        addHomeWidgets(content);

        LinearLayout summary = horizontal();
        summary.setPadding(0, dp(17), 0, dp(13));
        LinearLayout deviceSummary = vertical();
        deviceSummary.addView(eyebrow("CONNECTED DEVICES"));
        deviceCountText = text("—", 25, WHITE);
        deviceCountText.setTypeface(ShefoTypography.get(this, Typeface.BOLD));
        deviceSummary.addView(deviceCountText);
        summary.addView(deviceSummary, new LinearLayout.LayoutParams(0, -2, 1));

        LinearLayout timerSummary = vertical();
        timerSummary.addView(eyebrow("ACTIVE TIMERS"));
        timerCountText = text("—", 25, WHITE);
        timerCountText.setTypeface(ShefoTypography.get(this, Typeface.BOLD));
        timerSummary.addView(timerCountText);
        summary.addView(timerSummary, new LinearLayout.LayoutParams(0, -2, 1));
        content.addView(summary);

        LinearLayout sectionHeader = horizontal();
        TextView section = text("Your home", 19, WHITE);
        section.setTypeface(ShefoTypography.get(this, Typeface.BOLD));
        sectionHeader.addView(section, new LinearLayout.LayoutParams(0, -2, 1));
        TextView live = text("LIVE OVERVIEW", 9, GREEN);
        live.setTypeface(ShefoTypography.get(this, Typeface.BOLD));
        live.setPadding(dp(9), dp(6), dp(9), dp(6));
        live.setBackground(surface(Color.rgb(25, 43, 24), Color.rgb(55, 85, 39), 20));
        sectionHeader.addView(live);
        LinearLayout.LayoutParams sectionParams = new LinearLayout.LayoutParams(-1, -2);
        sectionParams.bottomMargin = dp(10);
        content.addView(sectionHeader, sectionParams);

        deviceGrid = vertical();
        deviceGrid.setPadding(0, 0, 0, dp(4));
        deviceListText = text("Connecting to your home…", 13, MUTED);
        deviceListText.setPadding(dp(15), dp(18), dp(15), dp(18));
        deviceListText.setBackground(surface(PANEL, Color.rgb(35, 45, 38), 17));
        deviceGrid.addView(deviceListText);
        content.addView(deviceGrid, new LinearLayout.LayoutParams(-1, -2));

        infoText = text("LOCAL NETWORK  •  AUTO REFRESH 30 SEC", 9, Color.rgb(91, 105, 94));
        infoText.setGravity(Gravity.CENTER);
        infoText.setPadding(0, dp(12), 0, 0);
        content.addView(infoText);
        ScrollView pageScroll = new ScrollView(this);
        pageScroll.setBackgroundColor(Color.TRANSPARENT);
        pageScroll.setFillViewport(false);
        pageScroll.setVerticalScrollBarEnabled(false);
        pageScroll.addView(content, new ScrollView.LayoutParams(-1, -2));
        root.addView(pageScroll, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(createBottomNavigation());
        setContentView(root);root.setAlpha(0f);root.animate().alpha(1f).setDuration(180).start();
        updateClock();
    }

    // ---- Apple Home-style dashboard, tuned for the 7" 1280x800 tablet (about 960x600 dp) ----
    private int themeIndex() {
        return getSharedPreferences("shefo_ui_prefs", MODE_PRIVATE).getInt("theme", 0);
    }

    private boolean appleTheme() {
        return ShefoTheme.isApple(themeIndex());
    }

    private GradientDrawable circle(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(color);
        return d;
    }

    private TextView boldText(String value, int size, int color) {
        TextView v = text(value, size, color);
        v.setTypeface(ShefoTypography.get(this, Typeface.BOLD));
        return v;
    }

    private LinearLayout.LayoutParams cell(int heightDp, boolean last) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(heightDp), 1);
        if (!last) p.rightMargin = dp(8);
        return p;
    }

    private void buildAppleHomeUi() {
        final int stroke = ShefoTheme.surfaceStroke(themeIndex());
        LinearLayout root = horizontal();
        applyHomeBackground(root);

        LinearLayout sidebar = vertical();
        sidebar.setPadding(dp(14), dp(20), dp(12), dp(14));
        sidebar.setBackground(surface(Color.argb(218, Color.red(PANEL), Color.green(PANEL), Color.blue(PANEL)), stroke, 26));
        LinearLayout.LayoutParams sideParams = new LinearLayout.LayoutParams(dp(176), -1);
        sideParams.setMargins(dp(12), dp(12), dp(8), dp(12));
        root.addView(sidebar, sideParams);
        sidebar.addView(boldText("⌂  SHEFO", 21, WHITE));
        TextView homeLabel = boldText("MY HOME", 11, MUTED);
        homeLabel.setPadding(dp(6), dp(22), 0, dp(8));
        sidebar.addView(homeLabel);
        addAppleNav(sidebar, "⌂", "Home", null, true);
        addAppleNav(sidebar, "▦", "Devices", DevicesActivity.class, false);
        addAppleNav(sidebar, "♫", "Music", AudioActivity.class, false);
        addAppleNav(sidebar, "◷", "Alarms", AlarmActivity.class, false);
        sidebar.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1));
        addAppleNav(sidebar, "⚙", "Appearance", UiSettingsActivity.class, false);
        TextView local = text("LOCAL NETWORK\nSHEFO CORE V2", 10, MUTED);
        local.setPadding(dp(6), dp(12), 0, 0);
        sidebar.addView(local);

        LinearLayout main = vertical();
        LinearLayout.LayoutParams mainParams = new LinearLayout.LayoutParams(0, -1, 1);
        mainParams.setMargins(0, dp(12), dp(14), dp(12));
        root.addView(main, mainParams);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.TRANSPARENT);
        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout content = vertical();
        content.setPadding(dp(12), dp(6), dp(12), dp(14));
        scroll.addView(content);

        LinearLayout header = horizontal();
        LinearLayout heading = vertical();
        heading.addView(boldText("Home", 34, WHITE));
        TextView subtitle = text("Your home, at a glance.", 13, MUTED);
        subtitle.setPadding(0, dp(4), 0, 0);
        heading.addView(subtitle);
        header.addView(heading, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout clock = vertical();
        clock.setGravity(Gravity.RIGHT);
        clockText = text("--:--", 32, WHITE);
        dateText = text("--", 12, MUTED);
        dateText.setGravity(Gravity.RIGHT);
        dateText.setPadding(0, dp(3), 0, 0);
        clock.addView(clockText);
        clock.addView(dateText);
        header.addView(clock);
        ImageView settings = new ImageView(this);
        settings.setImageResource(android.R.drawable.ic_menu_preferences);
        settings.setColorFilter(GREEN);
        settings.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        settings.setPadding(dp(11), dp(11), dp(11), dp(11));
        settings.setBackground(circle(PANEL));
        LinearLayout.LayoutParams setP = new LinearLayout.LayoutParams(dp(46), dp(46));
        setP.leftMargin = dp(14);
        header.addView(settings, setP);
        settings.setOnClickListener(v -> showSettingsDialog());
        content.addView(header);

        LinearLayout pills = horizontal();
        pills.addView(applePill("CORE SERVER", "CHECKING…", 0), cell(62, false));
        pills.addView(applePill("ESP8266", "WAITING…", 1), cell(62, false));
        pills.addView(applePill("DEVICES", "—", 2), cell(62, true));
        LinearLayout.LayoutParams pillsParams = new LinearLayout.LayoutParams(-1, -2);
        pillsParams.topMargin = dp(16);
        pillsParams.bottomMargin = dp(12);
        content.addView(pills, pillsParams);

        LinearLayout categoryRow = horizontal();
        categoryRow.addView(appleCategory("Climate", "❄", 0), cell(66, false));
        categoryRow.addView(appleCategory("Lights", "☼", 1), cell(66, false));
        categoryRow.addView(appleCategory("Security", "⌑", 2), cell(66, false));
        categoryRow.addView(appleCategory("Speakers", "♫", 3), cell(66, true));
        content.addView(categoryRow);

        addHomeWidgets(content);

        LinearLayout section = horizontal();
        section.addView(boldText("Favorites", 22, WHITE), new LinearLayout.LayoutParams(0, -2, 1));
        TextView live = boldText("LIVE", 10, GREEN);
        live.setPadding(dp(11), dp(6), dp(11), dp(6));
        live.setBackground(surface(PANEL, stroke, 20));
        section.addView(live);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = dp(16);
        slp.bottomMargin = dp(10);
        content.addView(section, slp);

        deviceGrid = vertical();
        deviceGrid.setPadding(0, 0, 0, dp(4));
        deviceListText = text("Connecting to your home…", 14, MUTED);
        deviceListText.setPadding(dp(16), dp(20), dp(16), dp(20));
        deviceListText.setBackground(surface(PANEL, stroke, 22));
        deviceGrid.addView(deviceListText);
        content.addView(deviceGrid);

        infoText = text("LOCAL NETWORK  •  AUTO REFRESH 30 SEC", 10, MUTED);
        infoText.setGravity(Gravity.CENTER);
        infoText.setPadding(0, dp(12), 0, 0);
        content.addView(infoText);

        main.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        root.setAlpha(0f);
        root.animate().alpha(1f).setDuration(180).start();
        updateClock();
    }

    private View applePill(String title, String initial, int kind) {
        LinearLayout pill = vertical();
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(dp(16), dp(8), dp(14), dp(8));
        pill.setBackground(surface(PANEL, ShefoTheme.surfaceStroke(themeIndex()), 20));
        pill.addView(boldText(title, 11, MUTED));
        TextView value = boldText(initial, 17, WHITE);
        value.setPadding(0, dp(3), 0, 0);
        pill.addView(value);
        if (kind == 0) connectionText = value;
        else if (kind == 1) espText = value;
        else deviceCountText = value;
        return pill;
    }

    private View appleCategory(String label, String glyph, int type) {
        LinearLayout tile = horizontal();
        tile.setPadding(dp(12), dp(8), dp(10), dp(8));
        tile.setBackground(surface(PANEL, ShefoTheme.surfaceStroke(themeIndex()), 20));
        TextView icon = text(glyph, 18, GREEN);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(circle(Color.argb(46, Color.red(GREEN), Color.green(GREEN), Color.blue(GREEN))));
        tile.addView(icon, new LinearLayout.LayoutParams(dp(38), dp(38)));
        LinearLayout labels = vertical();
        labels.setPadding(dp(10), 0, 0, 0);
        labels.addView(boldText(label, 14, WHITE));
        TextView count = text("—", 12, MUTED);
        count.setPadding(0, dp(2), 0, 0);
        labels.addView(count);
        tile.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
        if (type == 0) appleClimateCount = count;
        else if (type == 1) appleLightsCount = count;
        else if (type == 2) appleSecurityCount = count;
        else appleSpeakersCount = count;
        tile.setOnClickListener(v -> startActivity(new Intent(this, DevicesActivity.class)));
        return tile;
    }

    private void updateAppleCategories(JSONArray devices) {
        if (appleClimateCount == null || appleLightsCount == null
                || appleSecurityCount == null || appleSpeakersCount == null) return;
        int[] counts = new int[4];
        for (int i = 0; i < devices.length(); i++) {
            JSONObject d = devices.optJSONObject(i);
            if (d == null) continue;
            String k = (d.optString("icon", "") + " " + d.optString("name", "")).toLowerCase(Locale.US);
            if (k.matches(".*\\b(ac|a/c)\\b.*") || k.contains("air") || k.contains("climate") || k.contains("fan") || k.contains("temp")) counts[0]++;
            else if (k.contains("light") || k.contains("bulb") || k.contains("lamp")) counts[1]++;
            else if (k.contains("door") || k.contains("lock") || k.contains("camera") || k.contains("security") || k.contains("motion") || k.contains("pir")) counts[2]++;
            else if (k.contains("speaker") || k.contains("audio") || k.contains("tv") || k.contains("music")) counts[3]++;
        }
        appleClimateCount.setText(counts[0] + (counts[0] == 1 ? " item" : " items"));
        appleLightsCount.setText(counts[1] + (counts[1] == 1 ? " item" : " items"));
        appleSecurityCount.setText(counts[2] + (counts[2] == 1 ? " item" : " items"));
        appleSpeakersCount.setText(counts[3] + (counts[3] == 1 ? " item" : " items"));
    }

    private void addAppleNav(LinearLayout parent, String glyph, String label, final Class<?> target, boolean selected) {
        LinearLayout item = horizontal();
        item.setPadding(dp(10), 0, dp(8), 0);
        int fill = selected ? Color.argb(48, Color.red(GREEN), Color.green(GREEN), Color.blue(GREEN)) : Color.TRANSPARENT;
        item.setBackground(surface(fill, selected ? ShefoTheme.surfaceStroke(themeIndex()) : Color.TRANSPARENT, 14));
        TextView icon = text(glyph, 18, selected ? GREEN : MUTED);
        icon.setGravity(Gravity.CENTER);
        item.addView(icon, new LinearLayout.LayoutParams(dp(28), -2));
        TextView name = text(label, 14, selected ? WHITE : MUTED);
        name.setTypeface(ShefoTypography.get(this, selected ? Typeface.BOLD : Typeface.NORMAL));
        name.setPadding(dp(4), 0, 0, 0);
        item.addView(name);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(46));
        lp.topMargin = dp(4);
        parent.addView(item, lp);
        if (target != null) {
            item.setOnClickListener(v -> {
                if (target == UiSettingsActivity.class) startActivityForResult(new Intent(this, target), 77);
                else startActivity(new Intent(this, target));
            });
        }
    }

    // Apple Home accessory tile: icon top-left, name and state bottom-left, tap anywhere to toggle.
    private View appleDeviceCard(JSONObject device) {
        final boolean dark = ShefoTheme.isDark(themeIndex());
        final String deviceId = device.optString("id", "");
        final boolean linked = isTruthy(device.opt("relay_enabled")) && deviceId.length() > 0;
        final boolean on = linked && currentDeviceState(device);

        final int onFill = Color.argb(245, 255, 255, 255);
        final int onText = Color.rgb(28, 28, 30);
        final int onSub = Color.rgb(99, 99, 106);
        final int iconOn = Color.rgb(255, 159, 10);
        final int iconOff = dark ? Color.argb(40, 255, 255, 255) : Color.argb(30, 0, 0, 0);

        LinearLayout tile = vertical();
        tile.setPadding(dp(14), dp(12), dp(14), dp(12));
        tile.setBackground(on
                ? surface(onFill, Color.TRANSPARENT, 22)
                : surface(PANEL_ALT, ShefoTheme.surfaceStroke(themeIndex()), 22));

        TextView icon = text(deviceGlyph(device.optString("icon", "")), 19, on ? Color.WHITE : WHITE);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(circle(on ? iconOn : iconOff));
        tile.addView(icon, new LinearLayout.LayoutParams(dp(38), dp(38)));
        tile.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1));

        TextView name = boldText(device.optString("name", "Unnamed device"), 15, on ? onText : WHITE);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tile.addView(name);

        String room = device.optString("room", "");
        String stateWord = !linked ? "Not linked" : (on ? "On" : "Off");
        String detail = (room.length() > 0 && !"Unassigned".equalsIgnoreCase(room) && !"null".equals(room))
                ? room + "  ·  " + stateWord : stateWord;
        final TextView sub = text(detail, 12, on ? onSub : MUTED);
        sub.setSingleLine(true);
        sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        sub.setPadding(0, dp(3), 0, 0);
        sub.setTag("apple");
        tile.addView(sub);

        if (linked) {
            tile.setOnClickListener(v -> {
                sub.setText("Sending…");
                setDeviceState(deviceId, !on, sub);
            });
        }
        return tile;
    }

    private View statusCard(String title, String initial, boolean server) {
        LinearLayout card = vertical();
        card.setPadding(dp(15), dp(12), dp(15), dp(11));
        card.setBackground(surface(PANEL, ShefoTheme.surfaceStroke(getSharedPreferences("shefo_ui_prefs",MODE_PRIVATE).getInt("theme",0)), 15));
        card.addView(eyebrow(title));
        TextView value = text(initial, 17, WHITE);
        value.setTypeface(ShefoTypography.get(this, Typeface.BOLD));
        value.setPadding(0, dp(8), 0, 0);
        card.addView(value);
        if (server) connectionText = value; else espText = value;
        return card;
    }

    private void showSettingsDialog() {
        LinearLayout panel = vertical();
        panel.setPadding(dp(8), dp(4), dp(8), 0);
        final EditText urlInput = new EditText(this);
        urlInput.setSingleLine(true);
        urlInput.setHint("http://192.168.100.5:8001");
        urlInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        urlInput.setText(serverUrl);
        panel.addView(urlInput);
        final EditText tokenInput = new EditText(this);
        tokenInput.setSingleLine(true);
        tokenInput.setHint("Core Admin API token");
        tokenInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        tokenInput.setText(apiToken);
        panel.addView(tokenInput);
        Button appearanceButton = new Button(this);
        appearanceButton.setText("Customize Home appearance");
        panel.addView(appearanceButton);
        final AlertDialog[] settingsDialog = new AlertDialog[1];
        appearanceButton.setOnClickListener(v -> {
            if (settingsDialog[0] != null) settingsDialog[0].dismiss();
            startActivityForResult(new Intent(HomeActivity.this, UiSettingsActivity.class), 77);
        });
        settingsDialog[0] = new AlertDialog.Builder(this)
            .setTitle("Shefo Home settings")
            .setMessage("Core connection details are stored locally on this tablet.")
            .setView(panel)
            .setNegativeButton("Cancel", null)
            .setNeutralButton("Check for updates", (dialog, which) -> checkForUpdates())
            .setPositiveButton("Save", (dialog, which) -> {
                String value = urlInput.getText().toString().trim();
                while (value.endsWith("/")) value = value.substring(0, value.length() - 1);
                if (value.length() > 0) serverUrl = value;
                apiToken = tokenInput.getText().toString().trim();
                getPreferences(MODE_PRIVATE).edit().putString("server", serverUrl)
                    .putString("api_token", apiToken).apply();
                lastInteraction = System.currentTimeMillis();
                setAmbient(false);
                refreshCore();
            }).create();
        settingsDialog[0].show();
    }


    private static final String RELEASE_API =
            "https://api.github.com/repos/shefo511/Shefo-Home-OS/releases?per_page=20";

    private void checkForUpdates() { checkForUpdates(false); }

    private void checkForUpdates(final boolean automatic) {
        if (!automatic) Toast.makeText(this, "Checking GitHub for updates…", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection)new URL(RELEASE_API).openConnection();
                if (connection instanceof javax.net.ssl.HttpsURLConnection) {
                    ((javax.net.ssl.HttpsURLConnection) connection).setSSLSocketFactory(tls12SocketFactory());
                }
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);
                connection.setRequestMethod("GET");
                connection.setRequestProperty("Accept", "application/vnd.github+json");
                connection.setRequestProperty("User-Agent", "Shefo-Home-OS");
                int code = connection.getResponseCode();
                if (code != 200) throw new Exception("GitHub returned HTTP " + code);
                StringBuilder body = new StringBuilder();
                BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), "UTF-8"));
                String line;
                while ((line = reader.readLine()) != null) body.append(line);
                reader.close();
                JSONArray releases = new JSONArray(body.toString());
                String currentVersion = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
                String remoteVersion = currentVersion;
                String apkUrl = null;
                for (int r = 0; r < releases.length(); r++) {
                    JSONObject release = releases.optJSONObject(r);
                    if (release == null || release.optBoolean("draft", false) || release.optBoolean("prerelease", false)) continue;
                    String tag = release.optString("tag_name", "");
                    String candidate = tag.startsWith("v") ? tag.substring(1) : tag;
                    JSONArray assets = release.optJSONArray("assets");
                    String candidateUrl = null;
                    if (assets != null) {
                        for (int i = 0; i < assets.length(); i++) {
                            JSONObject asset = assets.optJSONObject(i);
                            if (asset != null && "app-release.apk".equals(asset.optString("name"))) {
                                candidateUrl = asset.optString("browser_download_url", null);
                                break;
                            }
                        }
                    }
                    if (candidateUrl != null && isNewerVersion(candidate, remoteVersion)) {
                        remoteVersion = candidate;
                        apkUrl = candidateUrl;
                    }
                }
                if (apkUrl == null) {
                    for (int r = 0; r < releases.length(); r++) {
                        JSONObject release = releases.optJSONObject(r);
                        if (release == null || release.optBoolean("draft", false) || release.optBoolean("prerelease", false)) continue;
                        String tag = release.optString("tag_name", "");
                        String candidate = tag.startsWith("v") ? tag.substring(1) : tag;
                        if (!candidate.equals(remoteVersion)) continue;
                        JSONArray assets = release.optJSONArray("assets");
                        if (assets == null) continue;
                        for (int i = 0; i < assets.length(); i++) {
                            JSONObject asset = assets.optJSONObject(i);
                            if (asset != null && "app-release.apk".equals(asset.optString("name"))) {
                                apkUrl = asset.optString("browser_download_url", null);
                                break;
                            }
                        }
                        break;
                    }
                }
                final String downloadUrl = apkUrl;
                final String latest = remoteVersion;
                final String installed = currentVersion;
                runOnUiThread(() -> {
                    if (downloadUrl == null || downloadUrl.length() == 0) {
                        Toast.makeText(this, "Latest release has no APK asset.", Toast.LENGTH_LONG).show();
                    } else if (isNewerVersion(latest, installed)) {
                        new AlertDialog.Builder(this)
                            .setTitle("Shefo update available")
                            .setMessage("Installed: " + installed + "\nLatest: " + latest + "\n\nDownload and install the update?")
                            .setNegativeButton("Later", null)
                            .setPositiveButton("Download", (d, w) -> downloadUpdate(downloadUrl, latest))
                            .show();
                    } else if (!automatic) {
                        Toast.makeText(this, "Shefo Home is up to date (" + installed + ").", Toast.LENGTH_LONG).show();
                    }
                });
            } catch (Exception e) {
                final String message = e.getMessage() == null ? "Update check failed" : e.getMessage();
                if (!automatic) runOnUiThread(() -> Toast.makeText(this, message, Toast.LENGTH_LONG).show());
            } finally {
                if (connection != null) connection.disconnect();
            }
        }, "shefo-update-check").start();
    }

    private boolean isNewerVersion(String remote, String current) {
        try {
            String[] a = remote.split("\\.");
            String[] b = current.split("\\.");
            int count = Math.max(a.length, b.length);
            for (int i = 0; i < count; i++) {
                int av = i < a.length ? Integer.parseInt(a[i].replaceAll("[^0-9].*$", "")) : 0;
                int bv = i < b.length ? Integer.parseInt(b[i].replaceAll("[^0-9].*$", "")) : 0;
                if (av > bv) return true;
                if (av < bv) return false;
            }
        } catch (Exception ignored) { }
        return false;
    }

    private void downloadUpdate(final String apkUrl, final String version) {
        final ProgressDialog progress = new ProgressDialog(this);
        progress.setTitle("Downloading Shefo Home");
        progress.setMessage("Version " + version);
        progress.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
        progress.setIndeterminate(false);
        progress.setMax(100);
        progress.setProgress(0);
        progress.setCancelable(false);
        progress.show();

        new Thread(() -> {
            HttpURLConnection connection = null;
            FileOutputStream output = null;
            try {
                connection = (HttpURLConnection)new URL(apkUrl).openConnection();
                if (connection instanceof javax.net.ssl.HttpsURLConnection) {
                    ((javax.net.ssl.HttpsURLConnection) connection).setSSLSocketFactory(tls12SocketFactory());
                }
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(20000);
                connection.setRequestMethod("GET");
                connection.setRequestProperty("User-Agent", "Shefo-Home-OS");
                int code = connection.getResponseCode();
                if (code != 200) throw new Exception("APK download failed (HTTP " + code + ")");
                int total = connection.getContentLength();
                File cache = getExternalCacheDir();
                if (cache == null) cache = getCacheDir();
                File apk = new File(cache, "shefo-home-update.apk");
                InputStream input = connection.getInputStream();
                output = new FileOutputStream(apk);
                byte[] buffer = new byte[8192];
                int read;
                long done = 0;
                while ((read = input.read(buffer)) != -1) {
                    output.write(buffer, 0, read);
                    done += read;
                    if (total > 0) {
                        final int percent = (int)(done * 100L / total);
                        runOnUiThread(() -> progress.setProgress(percent));
                    }
                }
                output.flush();
                output.close();
                output = null;
                input.close();
                if (apk.length() < 1000000L) throw new Exception("Downloaded APK is too small; update cancelled.");
                final File downloaded = apk;
                runOnUiThread(() -> {
                    progress.dismiss();
                    try {
                        Intent install = new Intent(Intent.ACTION_VIEW);
                        install.setDataAndType(Uri.fromFile(downloaded), "application/vnd.android.package-archive");
                        install.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(install);
                    } catch (Exception e) {
                        Toast.makeText(this, "Can't open Android installer: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
            } catch (Exception e) {
                final String message = e.getMessage() == null ? "Download failed" : e.getMessage();
                runOnUiThread(() -> {
                    progress.dismiss();
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                });
            } finally {
                try { if (output != null) output.close(); } catch (Exception ignored) { }
                if (connection != null) connection.disconnect();
            }
        }, "shefo-update-download").start();
    }

    private static class ApiResult { int code; String body; }

    private ApiResult request(String path, String token) throws Exception {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection)new URL(serverUrl + path).openConnection();
            connection.setConnectTimeout(3500);
            connection.setReadTimeout(3500);
            connection.setRequestMethod("GET");
            connection.setUseCaches(false);
            if (token != null && token.length() > 0) connection.setRequestProperty("X-API-Token", token);
            ApiResult result = new ApiResult();
            result.code = connection.getResponseCode();
            InputStream stream = result.code >= 400 ? connection.getErrorStream() : connection.getInputStream();
            StringBuilder body = new StringBuilder();
            if (stream != null) {
                BufferedReader reader = new BufferedReader(new InputStreamReader(stream, "UTF-8"));
                String line;
                while ((line = reader.readLine()) != null) body.append(line);
                reader.close();
            }
            result.body = body.toString();
            return result;
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private void refreshCore() {
        if (refreshing) return;
        refreshing = true;
        final String token = apiToken;
        new Thread(() -> {
            try {
                ApiResult health = request("/api/health", "");
                if (health.code < 200 || health.code >= 300) { showOffline(); return; }
                ApiResult status = request("/api/status", token);
                if (status.code == 401 || status.code == 403) { showAuthRequired(); return; }
                if (status.code < 200 || status.code >= 300) { showApiError("API ERROR " + status.code); return; }
                JSONObject statusJson = new JSONObject(status.body);
                JSONObject esp = statusJson.optJSONObject("esp");
                final boolean espOnline = esp != null && isTruthy(esp.opt("online"));
                ApiResult devices = request("/api/devices", token);
                ApiResult timers = request("/api/timers", token);
                if (devices.code == 401 || devices.code == 403 || timers.code == 401 || timers.code == 403) {
                    showAuthRequired(); return;
                }
                if (devices.code < 200 || devices.code >= 300) { showApiError("DEVICES API ERROR " + devices.code); return; }
                final JSONArray deviceArray = new JSONArray(devices.body);
                int timerCount = timers.code >= 200 && timers.code < 300 ? new JSONArray(timers.body).length() : 0;
                final int finalTimerCount = timerCount;
                runOnUiThread(() -> {
                    connectionText.setText("●  ONLINE");
                    connectionText.setTextColor(GREEN);
                    espText.setText(espOnline ? "●  ONLINE" : "○  OFFLINE");
                    espText.setTextColor(espOnline ? GREEN : MUTED);
                    int deviceTotal = deviceArray.length();
                    deviceCountText.setText(appleTheme() ? (deviceTotal + (deviceTotal == 1 ? " device" : " devices")) : String.valueOf(deviceTotal));
                    if (timerCountText != null) timerCountText.setText(String.valueOf(finalTimerCount));
                    updateAppleCategories(deviceArray);
                    renderDevices(deviceArray);
                    infoText.setText("SHEFO CORE V2  •  " + serverUrl);
                });
            } catch (Exception e) {
                showOffline();
            } finally {
                refreshing = false;
            }
        }, "shefo-core-refresh").start();
    }

    private void renderDevices(JSONArray devices) {
        deviceGrid.removeAllViews();
        if (devices.length() == 0) {
            TextView empty = text("No devices yet. Add your first device in Shefo Core.", 13, MUTED);
            empty.setPadding(dp(16), dp(20), dp(16), dp(20));
            empty.setBackground(surface(PANEL, Color.rgb(35, 45, 38), 17));
            deviceGrid.addView(empty);
            return;
        }
        final boolean apple = appleTheme();
        final int cols = apple ? 3 : 2;
        final int tileHeight = apple ? dp(112) : dp(164);
        LinearLayout row = null;
        int placed = 0;
        for (int i = 0; i < devices.length(); i++) {
            JSONObject device = devices.optJSONObject(i);
            if (device == null) continue;
            int col = placed % cols;
            if (col == 0) {
                row = horizontal();
                LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
                if (placed > 0) rp.topMargin = dp(apple ? 12 : 10);
                deviceGrid.addView(row, rp);
            }
            View tile = apple ? appleDeviceCard(device) : deviceCard(device);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, tileHeight, 1);
            if (col > 0) tp.leftMargin = dp(apple ? 6 : 5);
            if (col < cols - 1) tp.rightMargin = dp(apple ? 6 : 5);
            row.addView(tile, tp);
            placed++;
        }
        if (row != null) {
            int filled = placed % cols;
            if (filled != 0) {
                for (int c = filled; c < cols; c++) {
                    View spacer = new View(this);
                    LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, 1, 1);
                    if (c > 0) sp.leftMargin = dp(apple ? 6 : 5);
                    if (c < cols - 1) sp.rightMargin = dp(apple ? 6 : 5);
                    row.addView(spacer, sp);
                }
            }
        }
    }

    private View deviceCard(JSONObject device) {
        LinearLayout tile = vertical();
        tile.setPadding(dp(14), dp(12), dp(14), dp(11));
        tile.setBackground(surface(PANEL_ALT, ShefoTheme.surfaceStroke(getSharedPreferences("shefo_ui_prefs",MODE_PRIVATE).getInt("theme",0)), ShefoTheme.radius(getSharedPreferences("shefo_ui_prefs",MODE_PRIVATE).getInt("theme",0))));

        LinearLayout top = horizontal();
        TextView icon = text(deviceGlyph(device.optString("icon", "")), 22, GREEN);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(surface(Color.rgb(34, 48, 32), Color.rgb(54, 75, 43), 12));
        top.addView(icon, new LinearLayout.LayoutParams(dp(40), dp(40)));
        TextView state = text(deviceState(device), 9, stateColor(device));
        state.setTypeface(ShefoTypography.get(this, Typeface.BOLD));
        state.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        top.addView(state, new LinearLayout.LayoutParams(0, -1, 1));
        tile.addView(top);

        TextView name = text(device.optString("name", "Unnamed device"), 15, WHITE);
        name.setTypeface(ShefoTypography.get(this, Typeface.BOLD));
        name.setSingleLine(true);
        name.setPadding(0, dp(10), 0, dp(3));
        tile.addView(name);

        String room = device.optString("room", "");
        String relay = device.optString("relay_name", "");
        String detail = room.length() > 0 && !"Unassigned".equalsIgnoreCase(room) ? room : "No room assigned";
        if (relay.length() > 0 && !"null".equals(relay)) detail += "  ·  " + relay;
        TextView sub = text(detail, 10, MUTED);
        sub.setSingleLine(true);
        tile.addView(sub);

        final String deviceId = device.optString("id", "");
        final boolean linked = isTruthy(device.opt("relay_enabled")) && deviceId.length() > 0;
        final boolean currentlyOn = currentDeviceState(device);
        TextView control = text(linked ? (currentlyOn ? "TURN OFF" : "TURN ON") : "NOT CONNECTED", 10,
                linked ? (currentlyOn ? WHITE : Color.rgb(8, 12, 11)) : MUTED);
        control.setGravity(Gravity.CENTER);
        control.setTypeface(ShefoTypography.get(this, Typeface.BOLD));
        control.setBackground(surface(linked ? (currentlyOn ? Color.rgb(75, 91, 77) : GREEN) : Color.rgb(34, 40, 36),
                linked ? (currentlyOn ? Color.rgb(100, 120, 100) : GREEN) : Color.rgb(50, 58, 52), 10));
        LinearLayout.LayoutParams controlParams = new LinearLayout.LayoutParams(-1, dp(31));
        controlParams.topMargin = dp(9);
        tile.addView(control, controlParams);
        control.setEnabled(linked);
        if (linked) {
            control.setOnClickListener(v -> {
                control.setEnabled(false);
                control.setText("SENDING…");
                setDeviceState(deviceId, !currentlyOn, control);
            });
        }
        return tile;
    }

    private String deviceGlyph(String value) {
        String v = value.toLowerCase(Locale.US);
        if (v.contains("light") || v.contains("bulb")) return "☼";
        if (v.contains("fan")) return "✳";
        if (v.matches(".*\\b(ac|a/c)\\b.*") || v.contains("air")) return "❄";
        if (v.contains("tv") || v.contains("screen")) return "▣";
        if (v.contains("door") || v.contains("lock")) return "⌑";
        if (v.contains("sensor")) return "◉";
        return "⌂";
    }

    private String deviceState(JSONObject device) {
        if (!isTruthy(device.opt("relay_enabled"))) return "NOT LINKED";
        Object reported = device.opt("reported_state");
        Object desired = device.opt("desired_state");
        if (reported != null && reported != JSONObject.NULL) return isTruthy(reported) ? "● ON" : "○ OFF";
        if (desired != null && desired != JSONObject.NULL) return isTruthy(desired) ? "● ON" : "○ OFF";
        return "READY";
    }

    private boolean currentDeviceState(JSONObject device) {
        Object reported = device.opt("reported_state");
        if (reported != null && reported != JSONObject.NULL) return isTruthy(reported);
        Object desired = device.opt("desired_state");
        if (desired != null && desired != JSONObject.NULL) return isTruthy(desired);
        return false;
    }

    private int stateColor(JSONObject device) {
        String state = deviceState(device);
        if (state.contains("ON")) return GREEN;
        if (state.contains("OFF")) return MUTED;
        return Color.rgb(210, 190, 112);
    }

    private boolean isTruthy(Object value) {
        if (value instanceof Boolean) return ((Boolean)value).booleanValue();
        if (value instanceof Number) return ((Number)value).intValue() != 0;
        if (value instanceof String) {
            String s = ((String)value).trim();
            return "true".equalsIgnoreCase(s) || "1".equals(s) || "on".equalsIgnoreCase(s);
        }
        return false;
    }


    private void setDeviceState(final String deviceId, final boolean targetState, final TextView control) {
        final String token = apiToken;
        new Thread(() -> {
            HttpURLConnection connection = null;
            int code = -1;
            String responseBody = "";
            try {
                String path = "/api/devices/" + deviceId + "/state";
                connection = (HttpURLConnection)new URL(serverUrl + path).openConnection();
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(5000);
                connection.setRequestMethod("POST");
                connection.setDoOutput(true);
                connection.setUseCaches(false);
                connection.setRequestProperty("X-API-Token", token);
                connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                byte[] payload = new JSONObject().put("state", targetState).toString().getBytes("UTF-8");
                connection.setFixedLengthStreamingMode(payload.length);
                connection.getOutputStream().write(payload);
                code = connection.getResponseCode();
                InputStream stream = code >= 400 ? connection.getErrorStream() : connection.getInputStream();
                if (stream != null) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(stream, "UTF-8"));
                    StringBuilder body = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) body.append(line);
                    reader.close();
                    responseBody = body.toString();
                }
            } catch (Exception e) {
                responseBody = e.getMessage() == null ? "Connection error" : e.getMessage();
            } finally {
                if (connection != null) connection.disconnect();
            }
            final int resultCode = code;
            final String resultBody = responseBody;
            runOnUiThread(() -> {
                control.setEnabled(true);
                if (resultCode >= 200 && resultCode < 300) {
                    Toast.makeText(HomeActivity.this, targetState ? "ON command queued" : "OFF command queued", Toast.LENGTH_SHORT).show();
                    control.setText(control.getTag() != null ? "Updating…" : "UPDATING…");
                    handler.postDelayed(() -> refreshCore(), 900);
                } else {
                    String message = resultCode < 0 ? resultBody : ("Command failed (" + resultCode + ")");
                    Toast.makeText(HomeActivity.this, message, Toast.LENGTH_LONG).show();
                    control.setText(control.getTag() != null ? "Failed - tap to retry" : (targetState ? "TURN ON" : "TURN OFF"));
                }
            });
        }, "shefo-device-command").start();
    }

    private void showOffline() {
        runOnUiThread(() -> {
            connectionText.setText("●  OFFLINE");
            connectionText.setTextColor(Color.rgb(255, 112, 105));
            espText.setText("—  UNKNOWN");
            espText.setTextColor(MUTED);
            deviceCountText.setText("—");
            if (timerCountText != null) timerCountText.setText("—");
            deviceGrid.removeAllViews();
            TextView message = text("Can't reach Shefo Core V2. Check the local network.", 13, MUTED);
            message.setPadding(dp(16), dp(20), dp(16), dp(20));
            message.setBackground(surface(PANEL, Color.rgb(35, 45, 38), 17));
            deviceGrid.addView(message);
        });
    }

    private void showAuthRequired() {
        runOnUiThread(() -> {
            connectionText.setText("●  ONLINE");
            connectionText.setTextColor(GREEN);
            espText.setText("TOKEN REQUIRED");
            espText.setTextColor(Color.rgb(220, 190, 105));
            deviceCountText.setText("—");
            if (timerCountText != null) timerCountText.setText("—");
            deviceGrid.removeAllViews();
            TextView message = text("Open settings and enter the Core Admin API token.", 13, MUTED);
            message.setPadding(dp(16), dp(20), dp(16), dp(20));
            message.setBackground(surface(PANEL, Color.rgb(35, 45, 38), 17));
            deviceGrid.addView(message);
        });
    }

    private void showApiError(final String message) {
        runOnUiThread(() -> {
            connectionText.setText("●  ONLINE");
            connectionText.setTextColor(GREEN);
            espText.setText("API ERROR");
            espText.setTextColor(Color.rgb(255, 190, 100));
            deviceGrid.removeAllViews();
            TextView error = text(message, 13, MUTED);
            error.setPadding(dp(16), dp(20), dp(16), dp(20));
            error.setBackground(surface(PANEL, Color.rgb(35, 45, 38), 17));
            deviceGrid.addView(error);
        });
    }


    private void addHomeWidgets(LinearLayout root){
 LinearLayout widgets=horizontal();widgets.setGravity(Gravity.TOP);
 LinearLayout music=vertical();music.setPadding(dp(14),dp(11),dp(14),dp(9));music.setBackground(surface(PANEL,ShefoTheme.surfaceStroke(getSharedPreferences("shefo_ui_prefs",MODE_PRIVATE).getInt("theme",0)),22));widgets.addView(music,new LinearLayout.LayoutParams(0,dp(180),1.42f));
 LinearLayout heading=horizontal();heading.addView(eyebrow("NOW PLAYING"),new LinearLayout.LayoutParams(0,-2,1));TextView open=text("OPEN MUSIC  ↗",9,GREEN);open.setGravity(Gravity.RIGHT);heading.addView(open);music.addView(heading);
 LinearLayout main=horizontal();main.setGravity(Gravity.CENTER_VERTICAL);main.setPadding(0,dp(7),0,dp(5));homeAlbumArt=new ImageView(this);homeAlbumArt.setScaleType(ImageView.ScaleType.CENTER_CROP);homeAlbumArt.setImageResource(android.R.drawable.ic_media_play);homeAlbumArt.setBackground(surface(PANEL_ALT,ShefoTheme.surfaceStroke(getSharedPreferences("shefo_ui_prefs",MODE_PRIVATE).getInt("theme",0)),15));main.addView(homeAlbumArt,new LinearLayout.LayoutParams(dp(66),dp(66)));
 LinearLayout info=vertical();info.setGravity(Gravity.CENTER_VERTICAL);info.setPadding(dp(10),0,dp(4),0);homeTrackName=text("Nothing playing",14,WHITE);homeTrackName.setTypeface(ShefoTypography.get(this, Typeface.BOLD));homeTrackName.setSingleLine(true);homeTrackName.setEllipsize(android.text.TextUtils.TruncateAt.END);homeTrackArtist=text("Your music will appear here",10,MUTED);homeTrackArtist.setSingleLine(true);homeTrackArtist.setEllipsize(android.text.TextUtils.TruncateAt.END);info.addView(homeTrackName);info.addView(homeTrackArtist);main.addView(info,new LinearLayout.LayoutParams(0,dp(66),1));music.addView(main,new LinearLayout.LayoutParams(-1,0,1));
 LinearLayout controls=horizontal();controls.setGravity(Gravity.CENTER);TextView previous=text("◀|",18,WHITE),next=text("|▶",18,WHITE);previous.setGravity(Gravity.CENTER);next.setGravity(Gravity.CENTER);previous.setBackground(surface(PANEL_ALT,ShefoTheme.surfaceStroke(getSharedPreferences("shefo_ui_prefs",MODE_PRIVATE).getInt("theme",0)),13));next.setBackground(surface(PANEL_ALT,ShefoTheme.surfaceStroke(getSharedPreferences("shefo_ui_prefs",MODE_PRIVATE).getInt("theme",0)),13));homePlayButton=text("▶",18,GREEN);homePlayButton.setGravity(Gravity.CENTER);homePlayButton.setBackground(surface(PANEL_ALT,ShefoTheme.surfaceStroke(getSharedPreferences("shefo_ui_prefs",MODE_PRIVATE).getInt("theme",0)),14));controls.addView(previous,new LinearLayout.LayoutParams(dp(46),dp(34)));LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(dp(48),dp(34));pp.leftMargin=dp(12);pp.rightMargin=dp(12);controls.addView(homePlayButton,pp);controls.addView(next,new LinearLayout.LayoutParams(dp(46),dp(34)));animateMusicControl(previous);animateMusicControl(homePlayButton);animateMusicControl(next);previous.setOnClickListener(v->changeHomeTrack(-1));next.setOnClickListener(v->changeHomeTrack(1));homePlayButton.setOnClickListener(v->toggleHomePlayback());open.setOnClickListener(v->startActivity(new Intent(HomeActivity.this,AudioActivity.class)));main.setOnClickListener(v->startActivity(new Intent(HomeActivity.this,AudioActivity.class)));music.addView(controls);
 homeTrackProgress=new SeekBar(this);homeTrackProgress.setMax(1000);homeTrackProgress.setPadding(dp(2),0,dp(2),0);homeTrackProgress.setMinimumHeight(dp(28));homeTrackProgress.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int x,boolean u){}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){int target=(int)(homeTrackDuration()*b.getProgress()/1000f);homeSeekPendingUntil=System.currentTimeMillis()+3500L;getSharedPreferences(AudioService.PREFS,MODE_PRIVATE).edit().putString("position",String.valueOf(target)).apply();Intent i=new Intent(HomeActivity.this,AudioService.class);i.setAction(AudioService.ACTION_SEEK);i.putExtra("position",target);startService(i);}});music.addView(homeTrackProgress,new LinearLayout.LayoutParams(-1,dp(30)));
 LinearLayout weather=vertical();weather.setPadding(dp(15),dp(12),dp(15),dp(12));weather.setBackground(surface(PANEL,ShefoTheme.surfaceStroke(getSharedPreferences("shefo_ui_prefs",MODE_PRIVATE).getInt("theme",0)),22));LinearLayout.LayoutParams wlp=new LinearLayout.LayoutParams(0,dp(180),1f);wlp.leftMargin=dp(10);widgets.addView(weather,wlp);LinearLayout wh=horizontal();wh.addView(eyebrow("LOCAL WEATHER"),new LinearLayout.LayoutParams(0,-2,1));ImageView weatherIcon=new ImageView(this);weatherIcon.setImageResource(android.R.drawable.ic_menu_compass);weatherIcon.setColorFilter(GREEN);wh.addView(weatherIcon,new LinearLayout.LayoutParams(dp(18),dp(18)));weather.addView(wh);weatherCityText=text("GIZA",10,MUTED);weatherCityText.setSingleLine(true);weatherCityText.setPadding(0,dp(6),0,0);weather.addView(weatherCityText);weatherTempText=text("—°",40,WHITE);weather.addView(weatherTempText);weatherConditionText=text("Set location in settings",10,MUTED);weatherConditionText.setSingleLine(true);weatherConditionText.setEllipsize(android.text.TextUtils.TruncateAt.END);weather.addView(weatherConditionText);weather.setOnClickListener(v->startActivityForResult(new Intent(HomeActivity.this,UiSettingsActivity.class),77));root.addView(widgets);
 LinearLayout volume=horizontal();volume.setPadding(dp(13),dp(5),dp(13),dp(5));volume.setBackground(surface(PANEL,ShefoTheme.surfaceStroke(getSharedPreferences("shefo_ui_prefs",MODE_PRIVATE).getInt("theme",0)),18));LinearLayout.LayoutParams vlp=new LinearLayout.LayoutParams(-1,dp(56));vlp.topMargin=dp(9);ImageView volumeIcon=new ImageView(this);volumeIcon.setImageResource(android.R.drawable.ic_lock_silent_mode_off);volumeIcon.setColorFilter(GREEN);volume.addView(volumeIcon,new LinearLayout.LayoutParams(dp(22),dp(22)));homeVolumeLabel=eyebrow("SERVER ALSA");volume.addView(homeVolumeLabel,new LinearLayout.LayoutParams(dp(105),-2));homeVolumeSlider=new SeekBar(this);homeVolumeSlider.setMax(100);volume.addView(homeVolumeSlider,new LinearLayout.LayoutParams(0,dp(42),1));homeVolumeText=text("—%",12,GREEN);homeVolumeText.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);volume.addView(homeVolumeText,new LinearLayout.LayoutParams(dp(48),-1));homeVolumeSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int x,boolean u){if(u)homeVolumeText.setText(x+"%");}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){setMasterVolume(b.getProgress());}});root.addView(volume);
}

    private void animateMusicControl(View control) {
        control.setOnTouchListener((v,event)->{
            if(event.getAction()==MotionEvent.ACTION_DOWN)
                v.animate().scaleX(0.92f).scaleY(0.92f).alpha(0.78f).setDuration(90).start();
            else if(event.getAction()==MotionEvent.ACTION_UP || event.getAction()==MotionEvent.ACTION_CANCEL)
                v.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(140).start();
            return false;
        });
    }

    private long homeTrackDuration() {
        try { return Long.parseLong(getSharedPreferences(AudioService.PREFS, MODE_PRIVATE).getString("duration", "0")); }
        catch (Exception e) { return 0; }
    }

    private void refreshHomeAudio(){try{android.content.SharedPreferences p=getSharedPreferences(AudioService.PREFS,MODE_PRIVATE);String name=p.getString("name",""),artist=p.getString("artist",""),path=p.getString("path","");long pos=parseLong(p.getString("position","0")),dur=parseLong(p.getString("duration","0"));boolean playing="true".equals(p.getString("playing","false"));homeTrackName.setText(name.length()==0?"Nothing playing":name);homeTrackArtist.setText(artist.length()==0?(playing?"NOW PLAYING":"LAST PLAYED"):artist);homePlayButton.setText(playing?"Ⅱ":"▶");if(System.currentTimeMillis()>homeSeekPendingUntil)homeTrackProgress.setProgress(dur>0?(int)Math.min(1000,pos*1000/dur):0);if(path.length()>0&&!path.equals(lastHomeArtPath)){lastHomeArtPath=path;homeAlbumArt.setImageResource(android.R.drawable.ic_media_play);loadHomeArtwork(path);}}catch(Exception ignored){}}
 private long parseLong(String v){try{return Long.parseLong(v);}catch(Exception e){return 0;}}
 private void loadHomeLibrary(){
        if(homeLibraryLoading)return;
        try{String cached=getSharedPreferences("shefo_music_cache",MODE_PRIVATE).getString("items","");if(cached.length()>2){homeLibrary=new JSONArray(cached);homeLibraryLoaded=true;}}catch(Exception ignored){}
        homeLibraryLoading=true;
        new Thread(()->{HttpURLConnection c=null;try{
            c=(HttpURLConnection)new URL(serverUrl+"/api/audio/library").openConnection();c.setConnectTimeout(5000);c.setReadTimeout(15000);c.setRequestProperty("X-API-Token",apiToken);
            BufferedReader reader=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"));StringBuilder body=new StringBuilder();String line;while((line=reader.readLine())!=null)body.append(line);reader.close();
            JSONArray loaded=new JSONArray(body.toString());
            getSharedPreferences("shefo_music_cache",MODE_PRIVATE).edit().putString("items",loaded.toString()).putLong("updated",System.currentTimeMillis()).apply();
            runOnUiThread(()->{homeLibrary=loaded;homeLibraryLoaded=true;homeLibraryLoading=false;if(pendingHomeTrackDelta!=0){int d=pendingHomeTrackDelta;pendingHomeTrackDelta=0;changeHomeTrackNow(d);}else{String current=getSharedPreferences(AudioService.PREFS,MODE_PRIVATE).getString("path","");int index=-1;for(int n=0;n<homeLibrary.length();n++){JSONObject item=homeLibrary.optJSONObject(n);if(item!=null&&current.equals(item.optString("path"))){index=n;break;}}preloadHomeNextTrack(index);}});
        }catch(Exception e){runOnUiThread(()->{homeLibraryLoading=false;if(!homeLibraryLoaded&&pendingHomeTrackDelta!=0){Toast.makeText(this,"Music library unavailable — check server",Toast.LENGTH_LONG).show();pendingHomeTrackDelta=0;}});}finally{if(c!=null)c.disconnect();}},"shefo-home-library").start();
    }
    private void preloadHomeNextTrack(int currentIndex){
  if(!homeLibraryLoaded||homeLibrary.length()==0)return;
  String selectedOutput=getSharedPreferences(AudioService.PREFS,MODE_PRIVATE).getString("output","tablet");
  if(!"tablet".equals(selectedOutput))return;
  int next=currentIndex<0?0:(currentIndex+1)%homeLibrary.length();
  JSONObject item=homeLibrary.optJSONObject(next);if(item==null)return;
  Intent warm=new Intent(this,AudioService.class);warm.setAction(AudioService.ACTION_PRELOAD);
  warm.putExtra("path",item.optString("path"));warm.putExtra("server",serverUrl);warm.putExtra("token",apiToken);
  startService(warm);
 }
 private void changeHomeTrack(int delta){
  if(!homeLibraryLoaded){pendingHomeTrackDelta+=delta;if(!homeLibraryLoading)loadHomeLibrary();return;}
  changeHomeTrackNow(delta);
 }
 private void changeHomeTrackNow(int delta){
  if(homeLibrary.length()==0){Toast.makeText(this,"No music found on server",Toast.LENGTH_SHORT).show();return;}
  String path=getSharedPreferences(AudioService.PREFS,MODE_PRIVATE).getString("path","");int index=-1;
  for(int n=0;n<homeLibrary.length();n++){JSONObject o=homeLibrary.optJSONObject(n);if(o!=null&&path.equals(o.optString("path"))){index=n;break;}}
  int next=index<0?(delta>=0?0:homeLibrary.length()-1):(index+delta%homeLibrary.length()+homeLibrary.length())%homeLibrary.length();
  JSONObject o=homeLibrary.optJSONObject(next);if(o==null)return;
  Intent i=new Intent(this,AudioService.class);i.setAction(AudioService.ACTION_PLAY);i.putExtra("path",o.optString("path"));i.putExtra("name",o.optString("title",o.optString("name")));i.putExtra("artist",o.optString("artist",""));i.putExtra("duration",o.optLong("duration",0)*1000L);i.putExtra("output",getSharedPreferences(AudioService.PREFS,MODE_PRIVATE).getString("output","tablet"));i.putExtra("server",serverUrl);i.putExtra("token",apiToken);startService(i);preloadHomeNextTrack(next);
 }

    private void loadHomeArtwork(String path) {
        MusicArtwork.load(this,serverUrl,apiToken,path,homeAlbumArt,android.R.drawable.ic_media_play);
    }

    private void toggleHomePlayback() {
        android.content.SharedPreferences p = getSharedPreferences(AudioService.PREFS, MODE_PRIVATE);
        String playing = p.getString("playing", "false");
        android.content.Intent i = new android.content.Intent(this, AudioService.class);
        i.setAction("true".equals(playing) ? AudioService.ACTION_PAUSE : AudioService.ACTION_RESUME);
        startService(i);
    }

    private void refreshMasterVolume(){
        if(System.currentTimeMillis()-lastHomeVolumeRefresh<2500)return;lastHomeVolumeRefresh=System.currentTimeMillis();
        new Thread(()->{HttpURLConnection c=null;try{
            c=(HttpURLConnection)new URL(serverUrl+"/api/audio/settings").openConnection();c.setConnectTimeout(2500);c.setReadTimeout(2500);c.setRequestProperty("X-API-Token",apiToken);
            BufferedReader reader=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"));StringBuilder body=new StringBuilder();String line;while((line=reader.readLine())!=null)body.append(line);reader.close();JSONObject settings=new JSONObject(body.toString());
            String output=getSharedPreferences("shefo_audio_routing",MODE_PRIVATE).getString("output",settings.optString("output","tablet"));int value;
            if("server".equals(output))value=settings.optInt("volume",0);else{AudioManager am=(AudioManager)getSystemService(AUDIO_SERVICE);int max=am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);value=max>0?Math.round(am.getStreamVolume(AudioManager.STREAM_MUSIC)*100f/max):0;}
            final int shown=value;
            runOnUiThread(()->{homeVolumeLabel.setText("server".equals(output)?"SERVER ALSA":"ANDROID VOLUME");if(!homeVolumeSlider.isPressed()&&homeVolumeSlider.getProgress()!=shown)homeVolumeSlider.setProgress(shown);homeVolumeText.setText(shown+"%");});
        }catch(Exception ignored){String output=getSharedPreferences("shefo_audio_routing",MODE_PRIVATE).getString("output","tablet");if(!"server".equals(output)){AudioManager am=(AudioManager)getSystemService(AUDIO_SERVICE);int max=am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);int v=max>0?Math.round(am.getStreamVolume(AudioManager.STREAM_MUSIC)*100f/max):0;final int shown=v;runOnUiThread(()->{homeVolumeLabel.setText("ANDROID SYSTEM");homeVolumeSlider.setVisibility(View.GONE);if(!homeVolumeSlider.isPressed())homeVolumeSlider.setProgress(shown);homeVolumeText.setText(shown+"%");});}}finally{if(c!=null)c.disconnect();}},"shefo-master-volume").start();
    }
    private void setMasterVolume(int value){
        String output=getSharedPreferences("shefo_audio_routing",MODE_PRIVATE).getString("output","tablet");
        if(!"server".equals(output)){AudioManager am=(AudioManager)getSystemService(AUDIO_SERVICE);int max=am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);am.setStreamVolume(AudioManager.STREAM_MUSIC,Math.round(value*max/100f),0);homeVolumeText.setText(value+"%");return;}
        new Thread(()->{HttpURLConnection c=null;try{c=(HttpURLConnection)new URL(serverUrl+"/api/audio/volume").openConnection();c.setConnectTimeout(5000);c.setReadTimeout(5000);c.setRequestMethod("POST");c.setDoOutput(true);c.setRequestProperty("X-API-Token",apiToken);c.setRequestProperty("Content-Type","application/json");byte[] payload=new JSONObject().put("volume",value).toString().getBytes("UTF-8");java.io.OutputStream os=c.getOutputStream();os.write(payload);os.flush();os.close();int code=c.getResponseCode();InputStream stream=code>=400?c.getErrorStream():c.getInputStream();StringBuilder body=new StringBuilder();if(stream!=null){BufferedReader reader=new BufferedReader(new InputStreamReader(stream,"UTF-8"));String line;while((line=reader.readLine())!=null)body.append(line);reader.close();}if(code<200||code>=300)throw new Exception("HTTP "+code+" "+body);JSONObject result=new JSONObject(body.toString());int actual=result.optInt("volume",value);runOnUiThread(()->{homeVolumeSlider.setProgress(actual);homeVolumeText.setText(actual+"%");});}catch(Exception e){runOnUiThread(()->{Toast.makeText(this,"Volume update failed: "+e.getMessage(),Toast.LENGTH_LONG).show();refreshMasterVolume();});}finally{if(c!=null)c.disconnect();}},"shefo-volume-set").start();
    }

    private void applyHomeBackground(LinearLayout root) {
        File wallpaper = new File(getFilesDir(), "shefo-wallpaper.jpg");
        if (getSharedPreferences("shefo_ui_prefs",MODE_PRIVATE).getBoolean("use_custom_wallpaper",false) && wallpaper.isFile()) {
            android.graphics.Bitmap bitmap = BitmapFactory.decodeFile(wallpaper.getAbsolutePath());
            if (bitmap != null) {
                android.graphics.drawable.BitmapDrawable drawable =
                        new android.graphics.drawable.BitmapDrawable(getResources(), bitmap);
                drawable.setAlpha(118);
                root.setBackground(drawable);
                return;
            }
        }
        ShefoTheme.applyBackground(this,root);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 77) {
            GREEN = getSharedPreferences("shefo_ui_prefs", MODE_PRIVATE)
                    .getInt("accent", Color.rgb(174,255,75));
            applyThemeColors();
            lastWeatherRefresh = 0;
            buildUi();
            refreshHomeAudio();
            refreshMasterVolume();
            refreshWeather();
            refreshCore();
        }
    }


    private void refreshWeather() {
        long now=System.currentTimeMillis();if(now-lastWeatherRefresh<15*60*1000L)return;lastWeatherRefresh=now;
        android.content.SharedPreferences prefs=getSharedPreferences("shefo_ui_prefs",MODE_PRIVATE);
        String city=prefs.getString("weather_city","Giza, Egypt").trim();if(city.length()==0)city="Giza, Egypt";
        weatherCityText.setText(prefs.getString("weather_city_cached",city).toUpperCase(Locale.US));
        weatherTempText.setText(prefs.getString("weather_temp_cached","—°"));
        weatherConditionText.setText(prefs.getString("weather_condition_cached","Loading weather…"));
        final String requestedCity=city;
        new Thread(()->{HttpURLConnection c=null;try{
            double lat=30.0131,lon=31.2089;String cityName="GIZA";
            if(!requestedCity.toLowerCase(Locale.US).contains("giza")){
                String geoUrl="https://geocoding-api.open-meteo.com/v1/search?count=1&name="+java.net.URLEncoder.encode(requestedCity,"UTF-8");
                c=(HttpURLConnection)new URL(geoUrl).openConnection();c.setConnectTimeout(7000);c.setReadTimeout(7000);
                if(c instanceof javax.net.ssl.HttpsURLConnection)((javax.net.ssl.HttpsURLConnection)c).setSSLSocketFactory(tls12SocketFactory());
                JSONObject geo=new JSONObject(readConnection(c));c.disconnect();c=null;JSONArray results=geo.optJSONArray("results");
                if(results==null||results.length()==0)throw new Exception("City not found");JSONObject place=results.getJSONObject(0);
                lat=place.getDouble("latitude");lon=place.getDouble("longitude");cityName=place.optString("name",requestedCity).toUpperCase(Locale.US);
            }
            String url="https://api.open-meteo.com/v1/forecast?latitude="+lat+"&longitude="+lon+"&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m&timezone=Africa%2FCairo";
            c=(HttpURLConnection)new URL(url).openConnection();c.setConnectTimeout(7000);c.setReadTimeout(7000);
            if(c instanceof javax.net.ssl.HttpsURLConnection)((javax.net.ssl.HttpsURLConnection)c).setSSLSocketFactory(tls12SocketFactory());
            JSONObject forecast=new JSONObject(readConnection(c));JSONObject current=forecast.optJSONObject("current");if(current==null)throw new Exception("Weather unavailable");
            final String displayCity=cityName;final String temp=Math.round(current.optDouble("temperature_2m"))+"°";
            final String condition=weatherDescription(current.optInt("weather_code"))+"  ·  "+current.optInt("relative_humidity_2m")+"% humidity";
            runOnUiThread(()->{weatherCityText.setText(displayCity);weatherTempText.setText(temp);weatherConditionText.setText(condition);prefs.edit().putString("weather_city_cached",displayCity).putString("weather_temp_cached",temp).putString("weather_condition_cached",condition).apply();});
        }catch(Exception e){runOnUiThread(()->{String cached=prefs.getString("weather_condition_cached","");weatherConditionText.setText(cached.length()>0?cached+"  ·  cached":"Weather unavailable");});}
        finally{if(c!=null)c.disconnect();}},"shefo-weather").start();
    }

    private String readConnection(HttpURLConnection c) throws Exception {
        int code = c.getResponseCode();
        if (code < 200 || code >= 300) throw new Exception("HTTP " + code);
        BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
        StringBuilder b = new StringBuilder(); String line;
        while ((line = r.readLine()) != null) b.append(line);
        r.close(); c.disconnect(); return b.toString();
    }

    private String weatherDescription(int code) {
        if (code == 0) return "Clear sky";
        if (code <= 3) return "Partly cloudy";
        if (code == 45 || code == 48) return "Fog";
        if (code >= 51 && code <= 67) return "Drizzle / rain";
        if (code >= 71 && code <= 77) return "Snow";
        if (code >= 80 && code <= 82) return "Rain showers";
        if (code >= 95) return "Thunderstorm";
        return "Cloudy";
    }

    private void updateClock() {
        Date now = new Date(InternetClock.now(this) + InternetClock.cairoOffset(this));
        java.util.TimeZone cairo = java.util.TimeZone.getTimeZone("UTC");
        boolean twelveHour = getSharedPreferences("shefo_ui_prefs", MODE_PRIVATE).getBoolean("12h", true);
        SimpleDateFormat timeFormat = new SimpleDateFormat(twelveHour ? "h:mm a" : "HH:mm", Locale.US);
        timeFormat.setTimeZone(cairo);
        SimpleDateFormat dateFormat = new SimpleDateFormat("EEEE, d MMMM", Locale.US);
        dateFormat.setTimeZone(cairo);
        clockText.setText(timeFormat.format(now));
        dateText.setText(dateFormat.format(now));
    }

    private void setAmbient(boolean enabled){if(enabled)enterAod();else ambient=false;}
 private void enterAod(){if(ambient||isFinishing())return;ambient=true;try{startActivity(new Intent(this,AodActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP));}catch(Exception e){ambient=false;}}
 private View createBottomNavigation(){LinearLayout bar=horizontal();bar.setGravity(Gravity.CENTER);bar.setPadding(dp(8),dp(5),dp(8),dp(5));bar.setBackground(surface(PANEL,ShefoTheme.surfaceStroke(getSharedPreferences("shefo_ui_prefs",MODE_PRIVATE).getInt("theme",0)),18));addNavItem(bar,android.R.drawable.ic_menu_view,"HOME",true,()->{});addNavItem(bar,android.R.drawable.ic_menu_agenda,"DEVICES",false,()->startActivity(new Intent(this,DevicesActivity.class)));addNavItem(bar,android.R.drawable.ic_media_play,"AUDIO",false,()->startActivity(new Intent(this,AudioActivity.class)));addNavItem(bar,android.R.drawable.ic_lock_idle_alarm,"ALARMS",false,()->startActivity(new Intent(this,AlarmActivity.class)));addNavItem(bar,android.R.drawable.ic_menu_preferences,"APPEARANCE",false,()->startActivityForResult(new Intent(this,UiSettingsActivity.class),77));return bar;}
 private void addNavItem(LinearLayout bar,int resource,String caption,boolean selected,Runnable action){LinearLayout item=vertical();item.setGravity(Gravity.CENTER);ImageView icon=new ImageView(this);icon.setImageResource(resource);icon.setColorFilter(selected?GREEN:MUTED);icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);item.addView(icon,new LinearLayout.LayoutParams(dp(21),dp(21)));TextView name=text(caption,8,selected?GREEN:MUTED);name.setTypeface(ShefoTypography.get(this, Typeface.BOLD));name.setGravity(Gravity.CENTER);name.setPadding(0,dp(3),0,0);item.addView(name);bar.addView(item,new LinearLayout.LayoutParams(0,dp(47),1));item.setOnClickListener(v->action.run());}


    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        if(event.getAction()==MotionEvent.ACTION_DOWN){lastInteraction=System.currentTimeMillis();handler.removeCallbacks(idleRunnable);handler.postDelayed(idleRunnable,180000L);}
        return super.dispatchTouchEvent(event);
    }

    @Override protected void onPause(){handler.removeCallbacks(refreshRunnable);handler.removeCallbacks(homeAudioTicker);handler.removeCallbacks(idleRunnable);super.onPause();}
    @Override protected void onResume() {
        super.onResume();
        handler.removeCallbacks(internetClockSyncRunnable);handler.post(internetClockSyncRunnable);
        try{String cached=getSharedPreferences("shefo_music_cache",MODE_PRIVATE).getString("items","");if(cached.length()>2){homeLibrary=new JSONArray(cached);homeLibraryLoaded=true;}}catch(Exception ignored){}ambient=false;handler.removeCallbacks(refreshRunnable);handler.removeCallbacks(homeAudioTicker);handler.post(refreshRunnable);handler.post(homeAudioTicker);handler.removeCallbacks(idleRunnable);handler.postDelayed(idleRunnable,180000L);
        if (homeVolumeSlider != null) refreshMasterVolume();
        if (weatherCityText != null) { lastWeatherRefresh = 0; refreshWeather(); }
        if (homeTrackName != null) refreshHomeAudio();
    }

    @Override protected void onDestroy() {
        handler.removeCallbacks(refreshRunnable);
        handler.removeCallbacks(homeAudioTicker);handler.removeCallbacks(internetClockSyncRunnable);handler.removeCallbacks(idleRunnable);
        super.onDestroy();
    }
}

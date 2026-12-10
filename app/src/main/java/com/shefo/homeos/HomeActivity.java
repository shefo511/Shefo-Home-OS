package com.shefo.homeos;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class HomeActivity extends Activity {
    private static final String DEFAULT_SERVER = "http://192.168.100.5:8001";
    private static final long REFRESH_MS = 30000L;

    private final Handler handler = new Handler();
    private TextView connectionText;
    private TextView espText;
    private TextView devicesText;
    private TextView timersText;
    private TextView deviceListText;
    private TextView clockText;
    private TextView infoText;

    private String serverUrl;
    private String apiToken;
    private long lastInteraction;
    private boolean ambient = false;
    private boolean refreshing = false;

    private final Runnable refreshRunnable = new Runnable() {
        @Override public void run() {
            updateClock();
            refreshCore();
            if (System.currentTimeMillis() - lastInteraction >= 3 * 60 * 1000L && !ambient) {
                setAmbient(true);
            }
            handler.postDelayed(this, REFRESH_MS);
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        requestWindowFeature(Window.FEATURE_NO_TITLE);

        serverUrl = getPreferences(MODE_PRIVATE).getString("server", DEFAULT_SERVER);
        apiToken = getPreferences(MODE_PRIVATE).getString("api_token", "");
        lastInteraction = System.currentTimeMillis();

        buildUi();
        handler.post(refreshRunnable);
    }

    private int dp(float value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private TextView text(String value, int size, int color) {
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(color);
        return v;
    }

    private LinearLayout card() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(16), dp(18), dp(16));
        box.setBackgroundColor(Color.rgb(28, 31, 34));
        return box;
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(26), dp(18), dp(26), dp(18));
        root.setBackgroundColor(Color.rgb(12, 14, 16));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView brand = text("SHEFO HOME", 23, Color.WHITE);
        brand.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        header.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));

        Button settings = new Button(this);
        settings.setText("SETTINGS");
        settings.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showSettingsDialog(); }
        });
        header.addView(settings);
        root.addView(header);

        clockText = text("--:--", 46, Color.WHITE);
        clockText.setPadding(0, dp(16), 0, 0);
        root.addView(clockText);

        infoText = text("SHEFO CORE V2  •  LOCAL NETWORK", 13, Color.LTGRAY);
        root.addView(infoText);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, dp(112));
        rowParams.topMargin = dp(20);
        root.addView(row, rowParams);

        LinearLayout serverCard = card();
        serverCard.addView(text("CORE SERVER", 12, Color.LTGRAY));
        connectionText = text("CHECKING…", 20, Color.WHITE);
        connectionText.setPadding(0, dp(12), 0, 0);
        serverCard.addView(connectionText);
        LinearLayout.LayoutParams left = new LinearLayout.LayoutParams(0, -1, 1);
        left.rightMargin = dp(10);
        row.addView(serverCard, left);

        LinearLayout espCard = card();
        espCard.addView(text("ESP8266", 12, Color.LTGRAY));
        espText = text("WAITING…", 20, Color.WHITE);
        espText.setPadding(0, dp(12), 0, 0);
        espCard.addView(espText);
        row.addView(espCard, new LinearLayout.LayoutParams(0, -1, 1));

        LinearLayout counts = new LinearLayout(this);
        counts.setOrientation(LinearLayout.HORIZONTAL);
        counts.setPadding(0, dp(16), 0, dp(10));

        devicesText = text("DEVICES  —", 14, Color.WHITE);
        timersText = text("TIMERS  —", 14, Color.WHITE);
        counts.addView(devicesText, new LinearLayout.LayoutParams(0, -2, 1));
        counts.addView(timersText, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(counts);

        TextView section = text("YOUR HOME", 12, Color.LTGRAY);
        section.setPadding(0, dp(8), 0, dp(8));
        root.addView(section);

        ScrollView scroll = new ScrollView(this);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(-1, 0, 1);
        LinearLayout listCard = card();
        deviceListText = text("Waiting for Core V2…", 17, Color.WHITE);
        listCard.addView(deviceListText);
        scroll.addView(listCard);
        root.addView(scroll, scrollParams);

        TextView footer = text("LOCAL HOME DISPLAY  •  TAP TO WAKE", 10, Color.GRAY);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(12), 0, 0);
        root.addView(footer);

        setContentView(root);
    }

    private void showSettingsDialog() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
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

        new AlertDialog.Builder(this)
            .setTitle("Shefo Core V2")
            .setMessage("Enter the Core URL and Admin API token. The token stays in this app's local preferences.")
            .setView(panel)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save", (dialog, which) -> {
                String value = urlInput.getText().toString().trim();
                while (value.endsWith("/")) value = value.substring(0, value.length() - 1);
                if (value.length() > 0) serverUrl = value;
                apiToken = tokenInput.getText().toString().trim();
                getPreferences(MODE_PRIVATE).edit()
                    .putString("server", serverUrl)
                    .putString("api_token", apiToken)
                    .apply();
                lastInteraction = System.currentTimeMillis();
                setAmbient(false);
                refreshCore();
            })
            .show();
    }

    private static class ApiResult {
        int code;
        String body;
    }

    private ApiResult request(String path, String token) throws Exception {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(serverUrl + path);
            connection = (HttpURLConnection) url.openConnection();
            connection.setConnectTimeout(3500);
            connection.setReadTimeout(3500);
            connection.setRequestMethod("GET");
            connection.setUseCaches(false);
            if (token != null && token.length() > 0) {
                connection.setRequestProperty("X-API-Token", token);
            }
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
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    ApiResult health = request("/api/health", "");
                    if (health.code < 200 || health.code >= 300) {
                        showOffline();
                        return;
                    }

                    ApiResult status = request("/api/status", token);
                    if (status.code == 401 || status.code == 403) {
                        showAuthRequired();
                        return;
                    }
                    if (status.code < 200 || status.code >= 300) {
                        showApiError("API ERROR " + status.code);
                        return;
                    }

                    JSONObject statusJson = new JSONObject(status.body);
                    JSONObject esp = statusJson.optJSONObject("esp");
                    final boolean espOnline = esp != null && isTruthy(esp.opt("online"));

                    ApiResult devices = request("/api/devices", token);
                    ApiResult timers = request("/api/timers", token);
                    if (devices.code == 401 || devices.code == 403 ||
                        timers.code == 401 || timers.code == 403) {
                        showAuthRequired();
                        return;
                    }
                    if (devices.code < 200 || devices.code >= 300) {
                        showApiError("DEVICES API ERROR " + devices.code);
                        return;
                    }
                    JSONArray deviceArray = new JSONArray(devices.body);
                    int timerCount = 0;
                    if (timers.code >= 200 && timers.code < 300) {
                        timerCount = new JSONArray(timers.body).length();
                    }

                    final int deviceCount = deviceArray.length();
                    final int finalTimerCount = timerCount;
                    StringBuilder names = new StringBuilder();
                    if (deviceCount == 0) {
                        names.append("No devices configured");
                    } else {
                        for (int i = 0; i < deviceCount; i++) {
                            JSONObject device = deviceArray.optJSONObject(i);
                            if (device == null) continue;
                            if (names.length() > 0) names.append("\n");
                            names.append("• ").append(device.optString("name", "Unnamed device"));
                            String room = device.optString("room", "");
                            if (room.length() > 0 && !"Unassigned".equalsIgnoreCase(room)) {
                                names.append("  ·  ").append(room);
                            }
                        }
                    }
                    final String deviceNames = names.toString();

                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            connectionText.setText("ONLINE");
                            connectionText.setTextColor(Color.rgb(120, 220, 150));
                            espText.setText(espOnline ? "ONLINE" : "OFFLINE");
                            espText.setTextColor(espOnline ? Color.rgb(120, 220, 150) : Color.LTGRAY);
                            devicesText.setText("DEVICES  " + deviceCount);
                            timersText.setText("TIMERS  " + finalTimerCount);
                            deviceListText.setText(deviceNames);
                            infoText.setText("SHEFO CORE V2  •  " + serverUrl);
                        }
                    });
                } catch (Exception e) {
                    showOffline();
                } finally {
                    refreshing = false;
                }
            }
        }).start();
    }

    private boolean isTruthy(Object value) {
        if (value instanceof Boolean) return ((Boolean) value).booleanValue();
        if (value instanceof Number) return ((Number) value).intValue() != 0;
        if (value instanceof String) return "true".equalsIgnoreCase((String) value) || "1".equals(value);
        return false;
    }

    private void showOffline() {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                connectionText.setText("OFFLINE");
                connectionText.setTextColor(Color.rgb(240, 120, 120));
                espText.setText("UNKNOWN");
                devicesText.setText("DEVICES  —");
                timersText.setText("TIMERS  —");
                deviceListText.setText("Cannot reach Shefo Core V2");
            }
        });
    }

    private void showAuthRequired() {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                connectionText.setText("ONLINE");
                connectionText.setTextColor(Color.rgb(120, 220, 150));
                espText.setText("AUTH REQUIRED");
                devicesText.setText("DEVICES  —");
                timersText.setText("TIMERS  —");
                deviceListText.setText("Open SETTINGS and enter the Core Admin API token.");
            }
        });
    }

    private void showApiError(final String message) {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                connectionText.setText("ONLINE");
                connectionText.setTextColor(Color.rgb(120, 220, 150));
                espText.setText("API ERROR");
                deviceListText.setText(message);
            }
        });
    }

    private void updateClock() {
        java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault());
        clockText.setText(fmt.format(new java.util.Date()));
    }

    private void setAmbient(boolean enabled) {
        ambient = enabled;
        if (enabled) {
            clockText.setTextColor(Color.rgb(125, 125, 125));
            infoText.setTextColor(Color.DKGRAY);
        } else {
            clockText.setTextColor(Color.WHITE);
            infoText.setTextColor(Color.LTGRAY);
        }
    }

    @Override public boolean dispatchTouchEvent(android.view.MotionEvent event) {
        if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
            lastInteraction = System.currentTimeMillis();
            if (ambient) setAmbient(false);
        }
        return super.dispatchTouchEvent(event);
    }

    @Override protected void onDestroy() {
        handler.removeCallbacks(refreshRunnable);
        super.onDestroy();
    }
}

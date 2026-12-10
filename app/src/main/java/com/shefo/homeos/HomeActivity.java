package com.shefo.homeos;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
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
import android.widget.TextView;
import java.net.HttpURLConnection;
import java.net.URL;

public class HomeActivity extends Activity {
    private static final String PREFS = "shefo_home";
    private static final String DEFAULT_SERVER = "http://192.168.100.5:8001";
    private final Handler handler = new Handler();
    private TextView connectionText;
    private TextView clockText;
    private TextView weatherText;
    private TextView devicesText;
    private String serverUrl;
    private long lastInteraction;
    private boolean ambient = false;

    private final Runnable refreshRunnable = new Runnable() {
        @Override public void run() {
            updateClock();
            checkServer();
            if (System.currentTimeMillis() - lastInteraction >= 3 * 60 * 1000L && !ambient) {
                setAmbient(true);
            }
            handler.postDelayed(this, 30000L);
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        serverUrl = getPreferences(MODE_PRIVATE).getString("server", DEFAULT_SERVER);
        lastInteraction = System.currentTimeMillis();
        buildUi();
        handler.post(refreshRunnable);
    }

    private int dp(float value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }
    private TextView text(String value, int size, int color) {
        TextView v = new TextView(this);
        v.setText(value); v.setTextSize(size); v.setTextColor(color);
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
        final LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(26), dp(18), dp(26), dp(18));
        root.setBackgroundColor(Color.rgb(12, 14, 16));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = text("SHEFO HOME", 23, Color.WHITE);
        brand.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        header.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        Button settings = new Button(this);
        settings.setText("SERVER");
        settings.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { showServerDialog(); } });
        header.addView(settings);
        root.addView(header);

        clockText = text("--:--", 46, Color.WHITE);
        clockText.setPadding(0, dp(20), 0, 0);
        root.addView(clockText);
        weatherText = text("WEATHER  •  Waiting for server integration", 14, Color.LTGRAY);
        root.addView(weatherText);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, 0, 1);
        rowParams.topMargin = dp(22);
        root.addView(row, rowParams);

        LinearLayout serverCard = card();
        TextView sTitle = text("SERVER", 13, Color.LTGRAY);
        connectionText = text("Checking connection…", 20, Color.WHITE);
        connectionText.setPadding(0, dp(12), 0, 0);
        serverCard.addView(sTitle); serverCard.addView(connectionText);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -1, 1);
        cp.rightMargin = dp(10);
        row.addView(serverCard, cp);

        LinearLayout devicesCard = card();
        devicesText = text("DEVICES", 13, Color.LTGRAY);
        TextView pending = text("Waiting for Core API map", 18, Color.WHITE);
        pending.setPadding(0, dp(12), 0, 0);
        devicesCard.addView(devicesText); devicesCard.addView(pending);
        row.addView(devicesCard, new LinearLayout.LayoutParams(0, -1, 1));

        TextView footer = text("LOCAL HOME DISPLAY  •  TAP TO WAKE", 11, Color.GRAY);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(14), 0, 0);
        root.addView(footer);
        setContentView(root);
    }

    private void showServerDialog() {
        final EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setText(serverUrl);
        new AlertDialog.Builder(this).setTitle("Shefo Core server URL").setView(input)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save", (dialog, which) -> {
                serverUrl = input.getText().toString().trim();
                while (serverUrl.endsWith("/")) serverUrl = serverUrl.substring(0, serverUrl.length() - 1);
                getPreferences(MODE_PRIVATE).edit().putString("server", serverUrl).apply();
                lastInteraction = System.currentTimeMillis();
                setAmbient(false); checkServer();
            }).show();
    }

    private void checkServer() {
        final String target = serverUrl;
        new Thread(new Runnable() { @Override public void run() {
            HttpURLConnection connection = null;
            final boolean ok;
            try {
                connection = (HttpURLConnection)new URL(target).openConnection();
                connection.setConnectTimeout(2500); connection.setReadTimeout(2500);
                connection.setRequestMethod("GET");
                int code = connection.getResponseCode(); ok = code >= 200 && code < 500;
            } catch (Exception e) { runOnUiThread(new Runnable() { @Override public void run() { connectionText.setText("OFFLINE"); } }); return; }
            finally { if (connection != null) connection.disconnect(); }
            runOnUiThread(new Runnable() { @Override public void run() { connectionText.setText(ok ? "ONLINE" : "OFFLINE"); } });
        }}).start();
    }

    private void updateClock() {
        java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault());
        clockText.setText(fmt.format(new java.util.Date()));
    }
    private void setAmbient(boolean enabled) {
        ambient = enabled;
        if (enabled) {
            getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
            clockText.setTextColor(Color.rgb(125, 125, 125));
            weatherText.setTextColor(Color.DKGRAY);
        } else {
            clockText.setTextColor(Color.WHITE);
            weatherText.setTextColor(Color.LTGRAY);
        }
    }
    @Override public boolean dispatchTouchEvent(android.view.MotionEvent event) {
        if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
            lastInteraction = System.currentTimeMillis();
            if (ambient) setAmbient(false);
        }
        return super.dispatchTouchEvent(event);
    }
    @Override protected void onDestroy() { handler.removeCallbacks(refreshRunnable); super.onDestroy(); }
}

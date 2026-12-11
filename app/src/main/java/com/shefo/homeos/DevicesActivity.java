package com.shefo.homeos;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.*;
import android.view.View;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.OutputStream;
import java.io.InputStream;

public class DevicesActivity extends Activity {
    private static int BG=Color.rgb(8,12,11), PANEL=Color.argb(224,19,25,22),
            ALT=Color.argb(224,24,32,27), WHITE=Color.rgb(239,245,239), MUTED=Color.rgb(139,151,142);
    private static int GREEN=Color.rgb(174,255,75);
    private String server,token;
    private LinearLayout list;
    @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,WindowManager.LayoutParams.FLAG_FULLSCREEN);
        int[] palette=ShefoTheme.colors(this);BG=palette[0];PANEL=palette[1];ALT=palette[2];WHITE=palette[3];MUTED=palette[4];GREEN=palette[5];
        server=getSharedPreferences("HomeActivity",MODE_PRIVATE).getString("server","http://192.168.100.5:8001");
        token=getSharedPreferences("HomeActivity",MODE_PRIVATE).getString("api_token","");
        build();load();}
    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    private GradientDrawable bg(int c){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(ShefoTheme.cornerRadius(getSharedPreferences("shefo_ui_prefs",MODE_PRIVATE).getInt("theme",0),15)));d.setStroke(dp(1),ShefoTheme.surfaceStroke(getSharedPreferences("shefo_ui_prefs",MODE_PRIVATE).getInt("theme",0)));return d;}
    private TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);t.setIncludeFontPadding(false);t.setTypeface(ShefoTypography.get(this,Typeface.NORMAL));return t;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    private void build(){
        LinearLayout root=col();root.setPadding(dp(22),dp(14),dp(22),dp(12));java.io.File wallpaper=new java.io.File(getFilesDir(),"shefo-wallpaper.jpg");
        if(getSharedPreferences("shefo_ui_prefs",MODE_PRIVATE).getBoolean("use_custom_wallpaper",false)&&wallpaper.isFile()){android.graphics.Bitmap bm=android.graphics.BitmapFactory.decodeFile(wallpaper.getAbsolutePath());if(bm!=null){android.graphics.drawable.BitmapDrawable d=new android.graphics.drawable.BitmapDrawable(getResources(),bm);d.setAlpha(118);root.setBackground(d);}else ShefoTheme.applyBackground(this,root);}else ShefoTheme.applyBackground(this,root);
        LinearLayout header=row();TextView back=text("‹",35,GREEN);back.setGravity(Gravity.CENTER);header.addView(back,new LinearLayout.LayoutParams(dp(42),dp(46)));back.setOnClickListener(v->finish());
        LinearLayout title=col();TextView h=text("Devices",25,WHITE);h.setTypeface(ShefoTypography.get(this, Typeface.BOLD));title.addView(h);TextView sub=text("SHEFO  /  HOME CONTROL",10,MUTED);title.addView(sub);header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        TextView refresh=text("↻",25,GREEN);refresh.setGravity(Gravity.CENTER);header.addView(refresh,new LinearLayout.LayoutParams(dp(44),dp(44)));refresh.setOnClickListener(v->load());root.addView(header);
        TextView info=text("Manage your connected relays and smart devices.",11,MUTED);info.setPadding(0,dp(12),0,dp(12));root.addView(info);
        ScrollView scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);list=col();scroll.addView(list);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);
    }
    private void load(){list.removeAllViews();TextView loading=text("Loading devices…",14,MUTED);loading.setPadding(dp(15),dp(20),dp(15),dp(20));list.addView(loading);
        new Thread(()->{try{String body=request("GET","/api/devices",null);JSONArray a=new JSONArray(body);runOnUiThread(()->render(a));}
            catch(Exception e){runOnUiThread(()->{list.removeAllViews();TextView err=text("Unable to load devices. Check Core connection and API token.",14,MUTED);err.setPadding(dp(15),dp(20),dp(15),dp(20));list.addView(err);});}},"shefo-devices-load").start();}
    private void render(JSONArray a){list.removeAllViews();if(a.length()==0){list.addView(text("No devices configured yet.",14,MUTED));return;}
        for(int i=0;i<a.length();i++){JSONObject d=a.optJSONObject(i);if(d==null)continue;final String id=d.optString("id","");boolean linked=truth(d.opt("relay_enabled"));Object reported=d.opt("reported_state");boolean on=(reported!=null&&reported!=JSONObject.NULL)?truth(reported):truth(d.opt("desired_state"));
            LinearLayout card=col();card.setPadding(dp(14),dp(12),dp(14),dp(12));card.setBackground(bg(PANEL));LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=dp(9);list.addView(card,cp);
            LinearLayout top=row();TextView glyph=text(icon(d.optString("icon","")),23,GREEN);glyph.setGravity(Gravity.CENTER);glyph.setBackground(bg(ALT));top.addView(glyph,new LinearLayout.LayoutParams(dp(44),dp(44)));
            LinearLayout names=col();names.setPadding(dp(10),0,0,0);TextView name=text(d.optString("name","Unnamed device"),16,WHITE);name.setTypeface(ShefoTypography.get(this, Typeface.BOLD));names.addView(name);names.addView(text(d.optString("room","No room assigned")+"  ·  "+(linked?"RELAY LINKED":"NOT LINKED"),10,MUTED));top.addView(names,new LinearLayout.LayoutParams(0,-2,1));
            TextView state=text(linked?(on?"● ON":"○ OFF"):"—",11,linked?(on?GREEN:MUTED):MUTED);top.addView(state);card.addView(top);
            TextView control=text(linked?(on?"TURN OFF":"TURN ON"):"DEVICE NOT LINKED",11,linked?WHITE:MUTED);control.setGravity(Gravity.CENTER);control.setTypeface(ShefoTypography.get(this, Typeface.BOLD));control.setBackground(bg(linked?ALT:BG));LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(38));bp.topMargin=dp(10);card.addView(control,bp);control.setEnabled(linked);
            if(linked)control.setOnClickListener(v->{control.setEnabled(false);control.setText("SENDING…");new Thread(()->{try{JSONObject b=new JSONObject();b.put("state",!on);request("POST","/api/devices/"+java.net.URLEncoder.encode(id,"UTF-8")+"/state",b.toString());runOnUiThread(()->{control.setText("COMMAND QUEUED");control.setEnabled(true);});}catch(Exception e){runOnUiThread(()->{control.setText("FAILED — RETRY");control.setEnabled(true);});}},"shefo-device-toggle").start();});
        }}
    private String icon(String s){s=s.toLowerCase();if(s.contains("light"))return "☼";if(s.contains("fan"))return "✳";if(s.contains("ac"))return "❄";if(s.contains("tv"))return "▣";return "⌂";}
    private boolean truth(Object v){if(v instanceof Boolean)return (Boolean)v;if(v instanceof Number)return ((Number)v).intValue()!=0;return "true".equalsIgnoreCase(String.valueOf(v))||"1".equals(String.valueOf(v))||"on".equalsIgnoreCase(String.valueOf(v));}
    private String request(String method,String path,String body)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(server+path).openConnection();c.setConnectTimeout(6000);c.setReadTimeout(10000);c.setRequestMethod(method);c.setRequestProperty("X-API-Token",token);if(body!=null){c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");OutputStream o=c.getOutputStream();o.write(body.getBytes("UTF-8"));o.close();}int code=c.getResponseCode();InputStream in=code>=400?c.getErrorStream():c.getInputStream();java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();byte[] b=new byte[2048];int n;while(in!=null&&(n=in.read(b))>0)out.write(b,0,n);if(in!=null)in.close();c.disconnect();if(code<200||code>=300)throw new Exception("HTTP "+code);return out.toString("UTF-8");}
}

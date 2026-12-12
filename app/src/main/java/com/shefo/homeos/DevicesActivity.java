package com.shefo.homeos;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;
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
    private final Handler handler=new Handler();

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,WindowManager.LayoutParams.FLAG_FULLSCREEN);
        int[] palette=ShefoTheme.colors(this);
        BG=palette[0];PANEL=palette[1];ALT=palette[2];WHITE=palette[3];MUTED=palette[4];GREEN=palette[5];
        server=getSharedPreferences("HomeActivity",MODE_PRIVATE).getString("server","http://192.168.100.5:8001");
        token=getSharedPreferences("HomeActivity",MODE_PRIVATE).getString("api_token","");
        build();
        load();
    }
    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    private GradientDrawable bg(int c){
        GradientDrawable d=new GradientDrawable();d.setColor(c);
        d.setCornerRadius(dp(ShefoTheme.cornerRadius(getSharedPreferences("shefo_ui_prefs",MODE_PRIVATE).getInt("theme",0),18)));
        d.setStroke(dp(1),ShefoTheme.surfaceStroke(getSharedPreferences("shefo_ui_prefs",MODE_PRIVATE).getInt("theme",0)));
        return d;
    }
    private TextView text(String s,int size,int color){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        t.setGravity(Gravity.CENTER_VERTICAL);t.setIncludeFontPadding(false);
        t.setTypeface(ShefoTypography.get(this,Typeface.NORMAL));return t;
    }
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}

    private void build(){
        LinearLayout root=col();root.setPadding(dp(22),dp(14),dp(22),dp(12));
        java.io.File wallpaper=new java.io.File(getFilesDir(),"shefo-wallpaper.jpg");
        if(getSharedPreferences("shefo_ui_prefs",MODE_PRIVATE).getBoolean("use_custom_wallpaper",false)&&wallpaper.isFile()){
            android.graphics.Bitmap bm=android.graphics.BitmapFactory.decodeFile(wallpaper.getAbsolutePath());
            if(bm!=null){android.graphics.drawable.BitmapDrawable d=new android.graphics.drawable.BitmapDrawable(getResources(),bm);d.setAlpha(118);root.setBackground(d);}
            else ShefoTheme.applyBackground(this,root);
        } else ShefoTheme.applyBackground(this,root);
        LinearLayout header=row();
        TextView back=text("‹",35,GREEN);back.setGravity(Gravity.CENTER);
        header.addView(back,new LinearLayout.LayoutParams(dp(42),dp(46)));back.setOnClickListener(v->finish());
        LinearLayout title=col();TextView h=text("Devices",25,WHITE);
        h.setTypeface(ShefoTypography.get(this,Typeface.BOLD));title.addView(h);
        title.addView(text("SHEFO  /  HOME CONTROL",10,MUTED));
        header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        TextView refresh=text("↻",25,GREEN);refresh.setGravity(Gravity.CENTER);
        header.addView(refresh,new LinearLayout.LayoutParams(dp(44),dp(44)));refresh.setOnClickListener(v->load());
        root.addView(header);
        TextView info=text("Tap a tile to toggle its device.",11,MUTED);
        info.setPadding(0,dp(12),0,dp(12));root.addView(info);
        ScrollView scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);
        list=col();scroll.addView(list);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);
    }

    private void load(){
        list.removeAllViews();
        TextView loading=text("Loading devices…",14,MUTED);
        loading.setPadding(dp(15),dp(20),dp(15),dp(20));list.addView(loading);
        new Thread(()->{
            try{
                String body=request("GET","/api/devices",null);
                JSONArray devices=new JSONArray(body);
                runOnUiThread(()->render(devices));
            }catch(Exception e){
                runOnUiThread(()->{
                    list.removeAllViews();
                    TextView err=text("Unable to load devices. Check Core connection and API token.",14,MUTED);
                    err.setPadding(dp(15),dp(20),dp(15),dp(20));list.addView(err);
                });
            }
        },"shefo-devices-load").start();
    }

    private void render(JSONArray devices){
        list.removeAllViews();
        if(devices.length()==0){list.addView(text("No devices configured yet.",14,MUTED));return;}
        LinearLayout tiles=null;
        for(int i=0;i<devices.length();i++){
            JSONObject device=devices.optJSONObject(i);if(device==null)continue;
            if(tiles==null||tiles.getChildCount()==2){
                tiles=row();tiles.setGravity(Gravity.TOP);
                LinearLayout.LayoutParams rowParams=new LinearLayout.LayoutParams(-1,-2);
                rowParams.bottomMargin=dp(10);list.addView(tiles,rowParams);
            }
            final String id=device.optString("id","");
            final boolean linked=truth(device.opt("relay_enabled"));
            final boolean isOn=reportedState(device);
            LinearLayout tile=col();
            tile.setPadding(dp(14),dp(13),dp(14),dp(12));
            tile.setBackground(bg(isOn?Color.argb(238,31,48,31):PANEL));
            tile.setMinimumHeight(dp(132));
            LinearLayout.LayoutParams tileParams=new LinearLayout.LayoutParams(0,-2,1f);
            if(tiles.getChildCount()==1)tileParams.leftMargin=dp(8);
            tiles.addView(tile,tileParams);

            LinearLayout top=row();
            TextView bulb=text("💡",31,isOn?GREEN:MUTED);
            bulb.setGravity(Gravity.CENTER);
            bulb.setAlpha(isOn?1f:0.38f);
            bulb.setBackground(bg(isOn?Color.argb(48,Color.red(GREEN),Color.green(GREEN),Color.blue(GREEN)):ALT));
            top.addView(bulb,new LinearLayout.LayoutParams(dp(54),dp(54)));
            LinearLayout labels=col();labels.setPadding(dp(11),0,0,0);
            TextView name=text(device.optString("name","Unnamed device"),15,WHITE);
            name.setTypeface(ShefoTypography.get(this,Typeface.BOLD));name.setMaxLines(1);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);labels.addView(name);
            TextView room=text(device.optString("room","No room assigned"),10,MUTED);
            room.setMaxLines(1);room.setEllipsize(android.text.TextUtils.TruncateAt.END);labels.addView(room);
            top.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
            tile.addView(top);
            TextView state=text(!linked?"NOT LINKED":(isOn?"ON":"OFF"),11,linked?(isOn?GREEN:MUTED):MUTED);
            state.setTypeface(ShefoTypography.get(this,Typeface.BOLD));
            state.setPadding(0,dp(10),0,0);tile.addView(state);
            tile.setAlpha(linked?1f:0.48f);
            if(linked){
                tile.setOnTouchListener((v,event)->{
                    if(event.getAction()==MotionEvent.ACTION_DOWN)
                        v.animate().scaleX(0.97f).scaleY(0.97f).alpha(0.82f).setDuration(90).start();
                    else if(event.getAction()==MotionEvent.ACTION_UP||event.getAction()==MotionEvent.ACTION_CANCEL)
                        v.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(140).start();
                    return false;
                });
                tile.setOnClickListener(v->toggle(id,!isOn,tile,state,bulb));
            }
        }
        if(tiles!=null&&tiles.getChildCount()==1){
            View spacer=new View(this);tiles.addView(spacer,new LinearLayout.LayoutParams(0,dp(1),1f));
        }
    }

    private boolean reportedState(JSONObject d){
        Object reported=d.opt("reported_state");
        return reported!=null&&reported!=JSONObject.NULL?truth(reported):truth(d.opt("desired_state"));
    }
    private void toggle(String id,boolean target,LinearLayout tile,TextView state,TextView bulb){
        tile.setEnabled(false);state.setText(target?"TURNING ON…":"TURNING OFF…");
        bulb.animate().alpha(target?1f:0.38f).scaleX(1.08f).scaleY(1.08f).setDuration(110).start();
        new Thread(()->{
            try{
                JSONObject body=new JSONObject();body.put("state",target);
                request("POST","/api/devices/"+java.net.URLEncoder.encode(id,"UTF-8")+"/state",body.toString());
                runOnUiThread(()->{
                    bulb.setTextColor(target?GREEN:MUTED);bulb.setAlpha(target?1f:0.38f);
                    bulb.animate().scaleX(1f).scaleY(1f).setDuration(130).start();
                    state.setText(target?"ON · COMMAND SENT":"OFF · COMMAND SENT");
                    state.setTextColor(target?GREEN:MUTED);tile.setEnabled(true);
                    handler.postDelayed(this::load,1600L);
                });
            }catch(Exception e){
                runOnUiThread(()->{tile.setEnabled(true);state.setText("FAILED — TAP TO RETRY");bulb.animate().scaleX(1f).scaleY(1f).setDuration(130).start();});
            }
        },"shefo-device-toggle").start();
    }

    private boolean truth(Object v){
        if(v instanceof Boolean)return (Boolean)v;
        if(v instanceof Number)return ((Number)v).intValue()!=0;
        return "true".equalsIgnoreCase(String.valueOf(v))||"1".equals(String.valueOf(v))||"on".equalsIgnoreCase(String.valueOf(v));
    }
    private String request(String method,String path,String body)throws Exception{
        HttpURLConnection c=(HttpURLConnection)new URL(server+path).openConnection();
        c.setConnectTimeout(6000);c.setReadTimeout(10000);c.setRequestMethod(method);
        c.setRequestProperty("X-API-Token",token);
        if(body!=null){c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");OutputStream o=c.getOutputStream();o.write(body.getBytes("UTF-8"));o.close();}
        int code=c.getResponseCode();InputStream in=code>=400?c.getErrorStream():c.getInputStream();
        java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();byte[] b=new byte[2048];int n;
        while(in!=null&&(n=in.read(b))>0)out.write(b,0,n);
        if(in!=null)in.close();c.disconnect();
        if(code<200||code>=300)throw new Exception("HTTP "+code);
        return out.toString("UTF-8");
    }
}

package com.shefo.homeos;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.*;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.util.*;

public class SoundSystemActivity extends Activity {
    private static final String[] IDS={"balanced","standard","bass","deep_bass","vocal","clear","treble","jazz","classical","acoustic","cinema","night"};
    private static final String[] NAMES={"Balanced","Samsung Standard","Bass Boost","Deep Bass","Clear Voice","Crystal Clear","Treble Detail","Jazz Club","Classical Hall","Acoustic","Cinema","Night Mode"};
    private static final String[] DESC={"Natural, even response","Everyday listening","Full low end, controlled mids","Warm low end without boom","Forward vocals and dialogue","Clean detail with soft highs","More air and definition","Warm, spacious and musical","Wide, gentle orchestral balance","Natural strings and guitars","Immersive low end and dialogue","Reduced peaks for late listening"};
    private int BG,PANEL,ALT,WHITE,MUTED,ACCENT;
    private String server,token,selected="balanced";
    private TextView status;
    private final Map<String,LinearLayout> tiles=new HashMap<>();
    @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,WindowManager.LayoutParams.FLAG_FULLSCREEN);int[] p=ShefoTheme.colors(this);BG=p[0];PANEL=p[1];ALT=p[2];WHITE=p[3];MUTED=p[4];ACCENT=p[5];server=getSharedPreferences("HomeActivity",MODE_PRIVATE).getString("server","http://192.168.100.5:8001");token=getSharedPreferences("HomeActivity",MODE_PRIVATE).getString("api_token","");build();load();}
    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    private GradientDrawable shape(int color,int stroke,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(ShefoTheme.cornerRadius(getSharedPreferences("shefo_ui_prefs",MODE_PRIVATE).getInt("theme",0),radius)));if(stroke!=Color.TRANSPARENT)d.setStroke(dp(1),stroke);return d;}
    private TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);t.setIncludeFontPadding(false);t.setTypeface(ShefoTypography.get(this,Typeface.NORMAL));return t;}
    private void build(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(22),dp(14),dp(22),dp(12));ShefoTheme.applyBackground(this,root);
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);TextView back=text("‹",35,ACCENT);back.setGravity(Gravity.CENTER);header.addView(back,new LinearLayout.LayoutParams(dp(42),dp(44)));back.setOnClickListener(v->finish());
        LinearLayout titles=new LinearLayout(this);titles.setOrientation(1);TextView title=text("Sound System",23,WHITE);title.setTypeface(ShefoTypography.get(this,Typeface.BOLD));titles.addView(title);titles.addView(text("SHEFO  /  HI-FI SOUND",10,MUTED));header.addView(titles,new LinearLayout.LayoutParams(0,-2,1));root.addView(header);
        TextView intro=text("Tuned listening profiles inspired by a proper home audio system. Subtle EQ, controlled bass and protected headroom.",12,MUTED);intro.setPadding(dp(3),dp(8),dp(3),dp(12));root.addView(intro);
        LinearLayout card=new LinearLayout(this);card.setOrientation(1);card.setPadding(dp(15),dp(12),dp(15),dp(12));card.setBackground(shape(PANEL,ShefoTheme.surfaceStroke(getSharedPreferences("shefo_ui_prefs",MODE_PRIVATE).getInt("theme",0)),18));root.addView(card,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);TextView heading=text("Listening presets",17,WHITE);heading.setTypeface(ShefoTypography.get(this,Typeface.BOLD));top.addView(heading,new LinearLayout.LayoutParams(0,-2,1));status=text("LOADING",9,ACCENT);top.addView(status);card.addView(top);
        TextView hint=text("Choose a profile. The change is applied to server playback and saved automatically.",10,MUTED);hint.setPadding(0,dp(4),0,dp(10));card.addView(hint);
        ScrollView scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);LinearLayout grid=new LinearLayout(this);grid.setOrientation(1);scroll.addView(grid);card.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        for(int i=0;i<IDS.length;i+=2){LinearLayout row=new LinearLayout(this);row.setOrientation(0);LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,dp(78));rp.bottomMargin=dp(7);grid.addView(row,rp);addPreset(row,i);if(i+1<IDS.length)addPreset(row,i+1);}
        TextView foot=text("For best results select Server speakers in Music. Presets avoid extreme boosts to keep playback clean and reduce clipping.",10,MUTED);foot.setPadding(dp(3),dp(9),dp(3),0);root.addView(foot);setContentView(root);root.setAlpha(0f);root.animate().alpha(1f).setDuration(160).start();
    }
    private void addPreset(LinearLayout row,int i){String id=IDS[i];LinearLayout tile=new LinearLayout(this);tile.setOrientation(1);tile.setGravity(Gravity.CENTER_VERTICAL);tile.setPadding(dp(11),dp(7),dp(9),dp(6));tile.setBackground(shape(ALT,Color.TRANSPARENT,13));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-1,1);p.leftMargin=dp(3);p.rightMargin=dp(3);row.addView(tile,p);TextView name=text(NAMES[i],12,WHITE);name.setTypeface(ShefoTypography.get(this,Typeface.BOLD));tile.addView(name);TextView desc=text(DESC[i],9,MUTED);desc.setMaxLines(1);tile.addView(desc);tiles.put(id,tile);tile.setOnClickListener(v->apply(id));}
    private void paint(){for(String id:tiles.keySet()){LinearLayout t=tiles.get(id);t.setBackground(shape(ALT,id.equals(selected)?ACCENT:Color.TRANSPARENT,13));}}
    private void load(){new Thread(()->{try{JSONObject o=get("/api/audio/sound");selected=o.optString("preset","balanced");runOnUiThread(()->{paint();status.setText("ACTIVE  ·  "+selected.toUpperCase(Locale.US));});}catch(Exception e){runOnUiThread(()->status.setText("SERVER OFFLINE"));}},"shefo-sound-load").start();}
    private void apply(String id){status.setText("APPLYING…");new Thread(()->{try{JSONObject body=new JSONObject();body.put("preset",id);JSONObject result=post("/api/audio/sound",body.toString());selected=result.optString("preset",id);runOnUiThread(()->{paint();status.setText("ACTIVE  ·  "+selected.toUpperCase(Locale.US));Toast.makeText(this,"Sound profile applied",Toast.LENGTH_SHORT).show();});}catch(Exception e){runOnUiThread(()->{status.setText("NOT APPLIED");Toast.makeText(this,"Could not apply profile: "+e.getMessage(),Toast.LENGTH_LONG).show();});}},"shefo-sound-apply").start();}
    private JSONObject get(String path)throws Exception{return request("GET",path,null);}
    private JSONObject post(String path,String body)throws Exception{return request("POST",path,body);}
    private JSONObject request(String method,String path,String body)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(server+path).openConnection();try{c.setConnectTimeout(3500);c.setReadTimeout(5000);c.setRequestMethod(method);c.setRequestProperty("X-API-Token",token);if(body!=null){c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");c.getOutputStream().write(body.getBytes("UTF-8"));}int code=c.getResponseCode();InputStream in=code>=400?c.getErrorStream():c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;while(in!=null&&(n=in.read(b))>0)out.write(b,0,n);if(in!=null)in.close();if(code<200||code>=300)throw new IOException("HTTP "+code+": "+out.toString("UTF-8"));return new JSONObject(out.toString("UTF-8"));}finally{c.disconnect();}}
}
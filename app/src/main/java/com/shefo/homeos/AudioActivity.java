package com.shefo.homeos;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.Window;
import android.view.WindowManager;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.util.*;

public class AudioActivity extends Activity {
    private static final int BG=Color.rgb(8,12,11), PANEL=Color.rgb(19,25,22), GREEN=Color.rgb(174,255,75), WHITE=Color.rgb(239,245,239), MUTED=Color.rgb(139,151,142);
    private String server, token, output="tablet";
    private LinearLayout list;
    private TextView nowPlaying, outputText;
    private SeekBar volume;
    private MediaPlayer player;
    private JSONArray tracks=new JSONArray();
    private int current=-1;
    private boolean volumeChanging=false;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,WindowManager.LayoutParams.FLAG_FULLSCREEN);
        server=getPreferences(MODE_PRIVATE).getString("server","http://192.168.100.5:8001");
        token=getPreferences(MODE_PRIVATE).getString("api_token","");
        // Reuse the dashboard's saved connection settings.
        android.content.SharedPreferences p=getSharedPreferences("com.shefo.homeos_preferences",MODE_PRIVATE);
        build();
        loadSettingsAndLibrary();
    }
    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    private GradientDrawable bg(int c){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(14));return d;}
    private TextView label(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);return t;}
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private void build(){
        LinearLayout root=column();root.setPadding(dp(22),dp(16),dp(22),dp(14));root.setBackgroundColor(BG);
        LinearLayout head=row();TextView back=label("‹",34,GREEN);head.addView(back,new LinearLayout.LayoutParams(dp(42),dp(46)));back.setOnClickListener(v->finish());
        TextView title=label("Audio",25,WHITE);head.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        outputText=label("TABLET ▾",12,GREEN);outputText.setGravity(Gravity.CENTER);outputText.setPadding(dp(12),dp(9),dp(12),dp(9));outputText.setBackground(bg(PANEL));head.addView(outputText);outputText.setOnClickListener(v->chooseOutput());
        root.addView(head);
        nowPlaying=label("Choose a track",13,MUTED);nowPlaying.setPadding(dp(13),dp(12),dp(13),dp(12));nowPlaying.setBackground(bg(PANEL));LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(-1,-2);np.topMargin=dp(12);root.addView(nowPlaying,np);
        LinearLayout controls=row();String[] names={"PREVIOUS","PLAY / PAUSE","NEXT"};for(int i=0;i<3;i++){final int action=i;TextView b=label(names[i],10,GREEN);b.setGravity(Gravity.CENTER);b.setBackground(bg(PANEL));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(42),1);lp.setMargins(dp(3),dp(9),dp(3),dp(9));controls.addView(b,lp);b.setOnClickListener(v->{if(action==0)playIndex(Math.max(0,current-1));else if(action==1)togglePlayback();else playIndex(Math.min(tracks.length()-1,current+1));});}root.addView(controls);
        TextView volLabel=label("SERVER MASTER VOLUME",10,MUTED);root.addView(volLabel);
        volume=new SeekBar(this);volume.setMax(100);root.addView(volume);volume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean u){volumeChanging=u;}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){postVolume(s.getProgress());}});
        TextView lib=label("LIBRARY  ·  SERVER STORAGE",10,GREEN);lib.setPadding(0,dp(12),0,dp(8));root.addView(lib);
        ScrollView scroll=new ScrollView(this);list=column();scroll.addView(list);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);
    }
    private String prefServer(){return getSharedPreferences("ShefoHome",MODE_PRIVATE).getString("server","http://192.168.100.5:8001");}
    private void loadSettingsAndLibrary(){
        // HomeActivity stores preferences through Activity.getPreferences(), which uses this activity's class name.
        // Read the same defaults; the settings screen can also be configured here if needed.
        server=getSharedPreferences("HomeActivity",MODE_PRIVATE).getString("server","http://192.168.100.5:8001");
        token=getSharedPreferences("HomeActivity",MODE_PRIVATE).getString("api_token","");
        new Thread(()->{try{
            JSONObject settings=get("/api/audio/settings");output=settings.optString("output","tablet");
            JSONArray a=new JSONArray(getText("/api/audio/library"));
            runOnUiThread(()->{outputText.setText(output.toUpperCase(Locale.US)+" ▾");tracks=a;renderTracks();});
            int v=settings.optInt("volume",50);runOnUiThread(()->volume.setProgress(v));
        }catch(Exception e){runOnUiThread(()->Toast.makeText(this,"Audio API unavailable: "+e.getMessage(),Toast.LENGTH_LONG).show());}},"shefo-audio-load").start();
    }
    private void renderTracks(){list.removeAllViews();if(tracks.length()==0){list.addView(label("No audio files found in /DATA/Media/Music",13,MUTED));return;}
        for(int i=0;i<tracks.length();i++){JSONObject o=tracks.optJSONObject(i);if(o==null)continue;final int index=i;LinearLayout item=row();item.setPadding(dp(12),dp(10),dp(12),dp(10));item.setBackground(bg(PANEL));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(6);list.addView(item,lp);
            TextView name=label("♫  "+o.optString("name",o.optString("path")),14,WHITE);item.addView(name,new LinearLayout.LayoutParams(0,-2,1));TextView play=label("PLAY",10,GREEN);item.addView(play);item.setOnClickListener(v->playIndex(index));}
    }
    private void chooseOutput(){new AlertDialog.Builder(this).setTitle("Audio output").setSingleChoiceItems(new String[]{"Server speakers","Bluetooth speaker","Tablet speaker"},output.equals("server")?0:output.equals("bluetooth")?1:2,(d,w)->{String[] vals={"server","bluetooth","tablet"};String next=vals[w];d.dismiss();new Thread(()->{try{JSONObject q=new JSONObject();q.put("output",next);request("POST","/api/audio/output",q.toString());output=next;runOnUiThread(()->outputText.setText(next.toUpperCase(Locale.US)+" ▾"));if(next.equals("server")&&current>=0)playServer(current);else if(!next.equals("server")&&current>=0)playTablet(current);}catch(Exception e){runOnUiThread(()->Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show());}}).start();}).setNegativeButton("Cancel",null).show();}
    private void playIndex(int i){if(i<0||i>=tracks.length())return;current=i;if(output.equals("server")){playServer(i);return;}playTablet(i);}
    private String trackPath(int i){return tracks.optJSONObject(i).optString("path");}
    private void playTablet(int i){try{if(player!=null){player.release();player=null;}player=new MediaPlayer();String url=server+"/api/audio/stream?path="+URLEncoder.encode(trackPath(i),"UTF-8");player.setDataSource(this,Uri.parse(url),Collections.singletonMap("X-API-Token",token));player.setOnPreparedListener(p->{p.start();nowPlaying.setText(tracks.optJSONObject(i).optString("name")+"  ·  "+output.toUpperCase(Locale.US));});player.setOnCompletionListener(p->{if(current+1<tracks.length())playIndex(current+1);});player.prepareAsync();}catch(Exception e){Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show();}}
    private void playServer(int i){try{JSONObject q=new JSONObject();q.put("path",trackPath(i));post("/api/audio/play",q);}catch(Exception e){Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show();}nowPlaying.setText(tracks.optJSONObject(i).optString("name")+"  ·  SERVER");}
    private void togglePlayback(){try{if(output.equals("server")){post("/api/audio/pause",new JSONObject());}else if(player!=null){if(player.isPlaying())player.pause();else player.start();}}catch(Exception e){Toast.makeText(this,e.getMessage(),Toast.LENGTH_SHORT).show();}}
    private JSONObject get(String path)throws Exception{return new JSONObject(getText(path));}
    private String getText(String path)throws Exception{return request("GET",path,null);}
    private void postVolume(int value){try{JSONObject body=new JSONObject();body.put("volume",value);post("/api/audio/volume",body);}catch(Exception e){Toast.makeText(this,e.getMessage(),Toast.LENGTH_SHORT).show();}}
    private void post(String path,JSONObject body){new Thread(()->{try{request("POST",path,body.toString());}catch(Exception e){runOnUiThread(()->Toast.makeText(this,e.getMessage(),Toast.LENGTH_SHORT).show());}}).start();}
    private String request(String method,String path,String body)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(server+path).openConnection();c.setConnectTimeout(7000);c.setReadTimeout(15000);c.setRequestMethod(method);c.setRequestProperty("X-API-Token",token);if(body!=null){c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");c.getOutputStream().write(body.getBytes("UTF-8"));}int code=c.getResponseCode();InputStream in=code>=400?c.getErrorStream():c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;while(in!=null&&(n=in.read(b))>0)out.write(b,0,n);c.disconnect();if(code<200||code>=300)throw new IOException("HTTP "+code+": "+out.toString("UTF-8"));return out.toString("UTF-8");}
    @Override protected void onDestroy(){if(player!=null){player.release();player=null;}super.onDestroy();}
}

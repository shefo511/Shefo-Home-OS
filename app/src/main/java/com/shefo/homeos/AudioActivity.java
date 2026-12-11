package com.shefo.homeos;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.util.*;

public class AudioActivity extends Activity {
    private static final int BG=Color.rgb(8,12,11);
    private static final int PANEL=Color.rgb(19,25,22);
    private static final int PANEL_ALT=Color.rgb(24,32,27);
    private static final int LINE=Color.rgb(43,57,46);
    private static final int GREEN=Color.rgb(174,255,75);
    private static final int WHITE=Color.rgb(239,245,239);
    private static final int MUTED=Color.rgb(139,151,142);

    private String server, token, output="tablet";
    private LinearLayout list;
    private TextView nowPlaying, outputText, trackCount, playPause;
    private SeekBar volume;
    private MediaPlayer player;
    private JSONArray tracks=new JSONArray();
    private int current=-1;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        server=getSharedPreferences("HomeActivity",MODE_PRIVATE).getString("server","http://192.168.100.5:8001");
        token=getSharedPreferences("HomeActivity",MODE_PRIVATE).getString("api_token","");
        build();
        loadSettingsAndLibrary();
    }

    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    private GradientDrawable surface(int color,int stroke,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));
        if(stroke!=Color.TRANSPARENT)d.setStroke(dp(1),stroke);
        return d;
    }
    private TextView text(String s,int size,int color){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        t.setGravity(Gravity.CENTER_VERTICAL);t.setIncludeFontPadding(false);return t;
    }
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private TextView eyebrow(String s){TextView t=text(s,10,MUTED);t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private TextView action(String s){
        TextView t=text(s,12,GREEN);t.setGravity(Gravity.CENTER);t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        t.setBackground(surface(PANEL_ALT,LINE,13));return t;
    }

    private void build(){
        LinearLayout root=column();root.setPadding(dp(22),dp(15),dp(22),dp(13));root.setBackgroundColor(BG);
        LinearLayout header=row();
        TextView back=text("‹",35,GREEN);back.setGravity(Gravity.CENTER);
        header.addView(back,new LinearLayout.LayoutParams(dp(42),dp(46)));
        back.setOnClickListener(v->finish());
        LinearLayout titleBlock=column();
        TextView title=text("Audio",25,WHITE);title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        titleBlock.addView(title);titleBlock.addView(eyebrow("SHEFO  /  MUSIC"));
        header.addView(titleBlock,new LinearLayout.LayoutParams(0,-2,1));
        outputText=action("TABLET  ▾");outputText.setPadding(dp(13),0,dp(13),0);
        header.addView(outputText,new LinearLayout.LayoutParams(-2,dp(42)));
        outputText.setOnClickListener(v->chooseOutput());
        root.addView(header);

        View divider=new View(this);divider.setBackgroundColor(LINE);
        LinearLayout.LayoutParams dividerLp=new LinearLayout.LayoutParams(-1,dp(1));
        dividerLp.topMargin=dp(12);dividerLp.bottomMargin=dp(13);root.addView(divider,dividerLp);

        LinearLayout content=row();root.addView(content,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout left=column();left.setPadding(dp(13),dp(13),dp(13),dp(11));
        left.setBackground(surface(PANEL,LINE,18));
        content.addView(left,new LinearLayout.LayoutParams(0,-1,0.43f));

        TextView nowLabel=eyebrow("NOW PLAYING");left.addView(nowLabel);
        LinearLayout artwork=row();artwork.setGravity(Gravity.CENTER);
        TextView musicIcon=text("♫",48,GREEN);musicIcon.setGravity(Gravity.CENTER);
        musicIcon.setBackground(surface(PANEL_ALT,Color.rgb(54,75,47),18));
        LinearLayout.LayoutParams artLp=new LinearLayout.LayoutParams(dp(82),dp(82));artLp.topMargin=dp(12);artLp.bottomMargin=dp(12);
        left.addView(musicIcon,artLp);
        nowPlaying=text("Choose a track",16,WHITE);nowPlaying.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        nowPlaying.setMaxLines(2);left.addView(nowPlaying);
        TextView source=text("SERVER MUSIC LIBRARY",9,MUTED);source.setPadding(0,dp(5),0,dp(8));left.addView(source);

        LinearLayout controls=row();controls.setGravity(Gravity.CENTER);
        TextView previous=action("Ⅱ◀");TextView next=action("▶Ⅱ");
        playPause=action("PLAY");
        LinearLayout.LayoutParams c1=new LinearLayout.LayoutParams(0,dp(43),1);
        c1.setMargins(dp(3),dp(4),dp(3),dp(10));
        controls.addView(previous,c1);
        LinearLayout.LayoutParams c2=new LinearLayout.LayoutParams(0,dp(43),1.35f);
        c2.setMargins(dp(3),dp(4),dp(3),dp(10));
        controls.addView(playPause,c2);
        LinearLayout.LayoutParams c3=new LinearLayout.LayoutParams(0,dp(43),1);
        c3.setMargins(dp(3),dp(4),dp(3),dp(10));
        controls.addView(next,c3);
        left.addView(controls);
        previous.setOnClickListener(v->playIndex(Math.max(0,current-1)));
        next.setOnClickListener(v->playIndex(Math.min(tracks.length()-1,current+1)));
        playPause.setOnClickListener(v->togglePlayback());

        LinearLayout volumeHeader=row();
        volumeHeader.addView(eyebrow("SERVER VOLUME"),new LinearLayout.LayoutParams(0,-2,1));
        TextView volumeValue=text("—",11,GREEN);volumeValue.setGravity(Gravity.RIGHT);volumeHeader.addView(volumeValue);
        left.addView(volumeHeader);
        volume=new SeekBar(this);volume.setMax(100);left.addView(volume);
        volume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int p,boolean user){if(user)volumeValue.setText(p+"%");}
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){postVolume(s.getProgress());}
        });
        TextView volumeHint=text("Controls the server's master output",9,MUTED);
        volumeHint.setPadding(0,dp(3),0,0);left.addView(volumeHint);

        LinearLayout right=column();right.setPadding(dp(13),dp(12),dp(13),dp(10));
        right.setBackground(surface(PANEL,LINE,18));
        LinearLayout.LayoutParams rightLp=new LinearLayout.LayoutParams(0,-1,0.57f);
        rightLp.leftMargin=dp(12);content.addView(right,rightLp);
        LinearLayout libraryHeader=row();
        TextView libraryTitle=text("Music library",18,WHITE);libraryTitle.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        libraryHeader.addView(libraryTitle,new LinearLayout.LayoutParams(0,-2,1));
        trackCount=text("LOADING",9,GREEN);trackCount.setGravity(Gravity.CENTER);
        trackCount.setPadding(dp(9),dp(6),dp(9),dp(6));trackCount.setBackground(surface(PANEL_ALT,LINE,20));
        libraryHeader.addView(trackCount);right.addView(libraryHeader);
        TextView path=text("SERVER STORAGE  ·  /DATA/MEDIA/MUSIC",9,MUTED);
        path.setPadding(0,dp(5),0,dp(10));right.addView(path);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(false);list=column();scroll.addView(list);
        right.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);
    }

    private void loadSettingsAndLibrary(){
        new Thread(()->{try{
            JSONObject settings=get("/api/audio/settings");
            String selected=settings.optString("output","tablet");
            JSONArray found=new JSONArray(getText("/api/audio/library"));
            int v=settings.optInt("volume",50);
            runOnUiThread(()->{
                output=selected;outputText.setText(output.toUpperCase(Locale.US)+"  ▾");
                tracks=found;renderTracks();volume.setProgress(v);
            });
        }catch(Exception e){runOnUiThread(()->{
            trackCount.setText("OFFLINE");
            list.removeAllViews();
            TextView error=text("Can't load the music library. Check the Core connection and API token.",13,MUTED);
            error.setPadding(dp(10),dp(14),dp(10),dp(14));list.addView(error);
            Toast.makeText(this,"Audio API unavailable: "+e.getMessage(),Toast.LENGTH_LONG).show();
        });}},"shefo-audio-load").start();
    }

    private void renderTracks(){
        list.removeAllViews();trackCount.setText(tracks.length()+" TRACKS");
        if(tracks.length()==0){TextView empty=text("No music files found in the server library.",13,MUTED);empty.setPadding(dp(12),dp(18),dp(12),dp(18));list.addView(empty);return;}
        for(int i=0;i<tracks.length();i++){
            JSONObject o=tracks.optJSONObject(i);if(o==null)continue;final int index=i;
            LinearLayout item=row();item.setPadding(dp(10),dp(9),dp(10),dp(9));
            item.setBackground(surface(PANEL_ALT,Color.rgb(34,45,37),12));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(6);list.addView(item,lp);
            TextView icon=text("♫",20,GREEN);icon.setGravity(Gravity.CENTER);
            item.addView(icon,new LinearLayout.LayoutParams(dp(32),dp(36)));
            TextView name=text(o.optString("name",o.optString("path")),13,WHITE);name.setMaxLines(2);
            item.addView(name,new LinearLayout.LayoutParams(0,-2,1));
            TextView play=text("PLAY  ›",9,GREEN);play.setTypeface(Typeface.DEFAULT,Typeface.BOLD);item.addView(play);
            item.setOnClickListener(v->playIndex(index));
        }
    }

    private void chooseOutput(){
        new AlertDialog.Builder(this).setTitle("Audio output")
            .setSingleChoiceItems(new String[]{"Server speakers","Bluetooth speaker","Tablet speaker"},
                output.equals("server")?0:output.equals("bluetooth")?1:2,(d,w)->{
                    String[] values={"server","bluetooth","tablet"};String next=values[w];d.dismiss();
                    new Thread(()->{try{
                        JSONObject body=new JSONObject();body.put("output",next);
                        request("POST","/api/audio/output",body.toString());output=next;
                        runOnUiThread(()->outputText.setText(next.toUpperCase(Locale.US)+"  ▾"));
                        if(current>=0){if(next.equals("server"))playServer(current);else playTablet(current);}
                    }catch(Exception e){runOnUiThread(()->Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show());}
                    },"shefo-audio-output").start();
                }).setNegativeButton("Cancel",null).show();
    }

    private void playIndex(int i){
        if(i<0||i>=tracks.length())return;current=i;
        if(output.equals("server"))playServer(i);else playTablet(i);
    }
    private String trackPath(int i){return tracks.optJSONObject(i).optString("path");}
    private String trackName(int i){return tracks.optJSONObject(i).optString("name","Unknown track");}

    private void playTablet(int i){
        try{
            if(player!=null){player.release();player=null;}
            player=new MediaPlayer();
            String url=server+"/api/audio/stream?path="+URLEncoder.encode(trackPath(i),"UTF-8");
            player.setDataSource(this,Uri.parse(url),Collections.singletonMap("X-API-Token",token));
            player.setOnPreparedListener(p->{p.start();nowPlaying.setText(trackName(i));playPause.setText("PAUSE");});
            player.setOnCompletionListener(p->{playPause.setText("PLAY");if(current+1<tracks.length())playIndex(current+1);});
            player.setOnErrorListener((mp,what,extra)->{runOnUiThread(()->Toast.makeText(this,"Playback error ("+what+")",Toast.LENGTH_LONG).show());return true;});
            player.prepareAsync();
            nowPlaying.setText("Loading  ·  "+trackName(i));playPause.setText("PAUSE");
        }catch(Exception e){Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show();}
    }

    private void playServer(int i){
        try{JSONObject body=new JSONObject();body.put("path",trackPath(i));post("/api/audio/play",body);}
        catch(Exception e){Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show();}
        nowPlaying.setText(trackName(i));playPause.setText("PAUSE");
    }
    private void togglePlayback(){
        if(current<0){Toast.makeText(this,"Choose a track first",Toast.LENGTH_SHORT).show();return;}
        if(output.equals("server")){post("/api/audio/pause",new JSONObject());}
        else if(player!=null){if(player.isPlaying()){player.pause();playPause.setText("PLAY");}else{player.start();playPause.setText("PAUSE");}}
    }
    private JSONObject get(String path)throws Exception{return new JSONObject(getText(path));}
    private String getText(String path)throws Exception{return request("GET",path,null);}
    private void postVolume(int value){
        try{JSONObject body=new JSONObject();body.put("volume",value);post("/api/audio/volume",body);}
        catch(Exception e){Toast.makeText(this,e.getMessage(),Toast.LENGTH_SHORT).show();}
    }
    private void post(String path,JSONObject body){
        new Thread(()->{try{request("POST",path,body.toString());}
            catch(Exception e){runOnUiThread(()->Toast.makeText(this,e.getMessage(),Toast.LENGTH_SHORT).show());}
        },"shefo-audio-request").start();
    }
    private String request(String method,String path,String body)throws Exception{
        HttpURLConnection c=(HttpURLConnection)new URL(server+path).openConnection();
        c.setConnectTimeout(7000);c.setReadTimeout(15000);c.setRequestMethod(method);
        c.setRequestProperty("X-API-Token",token);
        if(body!=null){c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");c.getOutputStream().write(body.getBytes("UTF-8"));}
        int code=c.getResponseCode();InputStream in=code>=400?c.getErrorStream():c.getInputStream();
        ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;
        while(in!=null&&(n=in.read(b))>0)out.write(b,0,n);
        if(in!=null)in.close();c.disconnect();
        if(code<200||code>=300)throw new IOException("HTTP "+code+": "+out.toString("UTF-8"));
        return out.toString("UTF-8");
    }
    @Override protected void onDestroy(){if(player!=null){player.release();player=null;}super.onDestroy();}
}

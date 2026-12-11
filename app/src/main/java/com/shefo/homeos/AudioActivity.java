package com.shefo.homeos;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.media.AudioManager;
import android.os.Handler;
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
    private static int BG=Color.rgb(8,12,11), PANEL=Color.argb(224,19,25,22),
            ALT=Color.argb(224,24,32,27), LINE=Color.rgb(43,57,46),
            WHITE=Color.rgb(239,245,239), MUTED=Color.rgb(139,151,142);
    private static int GREEN=Color.rgb(174,255,75);
    private String server,token,output="tablet";
    private LinearLayout list;
    private ScrollView libraryScroll;
    private int renderedCount=0;
    private static final int PAGE_SIZE=32;
    private boolean pageAppending=false;
    private TextView nowPlaying,artistText,outputText,trackCount,playPause,elapsed,duration,volumeValue;
    private ImageView artwork;
    private SeekBar volume,progress;
    private JSONArray tracks=new JSONArray();
    private int current=-1;
    private boolean dragging=false;
    private long seekPendingUntil=0;
    private long lastVolumeRefresh=0;
    private final Handler handler=new Handler();
    private final Runnable ticker=new Runnable(){public void run(){refreshPlayback();refreshVolume();handler.postDelayed(this,1500);}};

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        int[] palette=ShefoTheme.colors(this);BG=palette[0];PANEL=palette[1];ALT=palette[2];LINE=palette[4];WHITE=palette[3];MUTED=palette[4];GREEN=palette[5];
        server=getSharedPreferences("HomeActivity",MODE_PRIVATE).getString("server","http://192.168.100.5:8001");
        token=getSharedPreferences("HomeActivity",MODE_PRIVATE).getString("api_token","");
        build();handler.post(ticker);handler.postDelayed(this::loadSettingsAndLibrary,80);
    }
    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    private GradientDrawable surface(int c,int s,int r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(ShefoTheme.cornerRadius(getSharedPreferences("shefo_ui_prefs",MODE_PRIVATE).getInt("theme",0),r)));if(s!=Color.TRANSPARENT)d.setStroke(dp(1),s);return d;}
    private TextView text(String s,int z,int c){TextView t=new TextView(this);t.setText(s);t.setTextSize(z);t.setTextColor(c);t.setGravity(Gravity.CENTER_VERTICAL);t.setIncludeFontPadding(false);t.setTypeface(ShefoTypography.get(this,Typeface.NORMAL));return t;}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private TextView label(String s){TextView t=text(s,10,MUTED);t.setTypeface(ShefoTypography.get(this, Typeface.BOLD));return t;}
    private TextView button(String s){TextView t=text(s,12,GREEN);t.setGravity(Gravity.CENTER);t.setTypeface(ShefoTypography.get(this, Typeface.BOLD));t.setBackground(surface(ALT,LINE,13));return t;}

    private void build(){
        LinearLayout root=col();root.setPadding(dp(22),dp(14),dp(22),dp(12));java.io.File wallpaper=new java.io.File(getFilesDir(),"shefo-wallpaper.jpg");
        if(getSharedPreferences("shefo_ui_prefs",MODE_PRIVATE).getBoolean("use_custom_wallpaper",false)&&wallpaper.isFile()){android.graphics.Bitmap bm=BitmapFactory.decodeFile(wallpaper.getAbsolutePath());if(bm!=null){android.graphics.drawable.BitmapDrawable d=new android.graphics.drawable.BitmapDrawable(getResources(),bm);d.setAlpha(118);root.setBackground(d);}else ShefoTheme.applyBackground(this,root);}else ShefoTheme.applyBackground(this,root);
        LinearLayout header=row();TextView back=text("‹",35,GREEN);back.setGravity(Gravity.CENTER);
        header.addView(back,new LinearLayout.LayoutParams(dp(42),dp(44)));back.setOnClickListener(v->finish());
        LinearLayout title=col();TextView t=text("Audio",24,WHITE);t.setTypeface(ShefoTypography.get(this, Typeface.BOLD));title.addView(t);title.addView(label("SHEFO  /  MUSIC"));
        header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        outputText=button("TABLET  ▾");outputText.setPadding(dp(10),0,dp(10),0);TextView soundButton=button("SOUND");LinearLayout.LayoutParams soundLp=new LinearLayout.LayoutParams(-2,dp(40));soundLp.rightMargin=dp(7);header.addView(soundButton,soundLp);soundButton.setOnClickListener(v->startActivity(new Intent(this,SoundSystemActivity.class)));header.addView(outputText,new LinearLayout.LayoutParams(-2,dp(40)));outputText.setOnClickListener(v->chooseOutput());root.addView(header);
        View line=new View(this);line.setBackgroundColor(LINE);LinearLayout.LayoutParams dl=new LinearLayout.LayoutParams(-1,dp(1));dl.topMargin=dp(10);dl.bottomMargin=dp(12);root.addView(line,dl);
        LinearLayout content=row();root.addView(content,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout left=col();left.setPadding(dp(14),dp(12),dp(14),dp(10));left.setBackground(surface(PANEL,LINE,18));content.addView(left,new LinearLayout.LayoutParams(0,-1,0.45f));
        left.addView(label("NOW PLAYING"));
        artwork=new ImageView(this);artwork.setScaleType(ImageView.ScaleType.CENTER_CROP);artwork.setBackground(surface(ALT,LINE,16));
        LinearLayout.LayoutParams art=new LinearLayout.LayoutParams(dp(112),dp(112));art.gravity=Gravity.CENTER_HORIZONTAL;art.topMargin=dp(8);art.bottomMargin=dp(9);left.addView(artwork,art);
        nowPlaying=text("Choose a track",16,WHITE);nowPlaying.setTypeface(ShefoTypography.get(this, Typeface.BOLD));nowPlaying.setMaxLines(2);left.addView(nowPlaying);
        artistText=text("SERVER MUSIC LIBRARY",10,MUTED);artistText.setPadding(0,dp(4),0,dp(7));left.addView(artistText);
        LinearLayout time=row();elapsed=text("0:00",10,MUTED);duration=text("0:00",10,MUTED);time.addView(elapsed,new LinearLayout.LayoutParams(0,-2,1));duration.setGravity(Gravity.RIGHT);time.addView(duration);left.addView(time);
        progress=new SeekBar(this);progress.setMax(1000);left.addView(progress);
        progress.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int p,boolean user){if(user&&dragging)elapsed.setText(timeText((int)(p*durationMs()/1000)));}
            public void onStartTrackingTouch(SeekBar s){dragging=true;}
            public void onStopTrackingTouch(SeekBar s){int pos=(int)(durationMs()*s.getProgress()/1000f);dragging=false;seekPendingUntil=System.currentTimeMillis()+3500L;elapsed.setText(timeText(pos));getSharedPreferences(AudioService.PREFS,MODE_PRIVATE).edit().putString("position",String.valueOf(pos)).apply();Intent i=new Intent(AudioActivity.this,AudioService.class);i.setAction(AudioService.ACTION_SEEK);i.putExtra("position",pos);startService(i);}
        });
        LinearLayout controls=row();controls.setGravity(Gravity.CENTER);controls.setPadding(0,dp(4),0,dp(7));
        TextView prev=button("PREV"),next=button("NEXT");playPause=button("PLAY");
        addControl(controls,prev,1);addControl(controls,playPause,1.4f);addControl(controls,next,1);left.addView(controls);
        prev.setOnClickListener(v->playIndex(Math.max(0,current-1)));next.setOnClickListener(v->playIndex(Math.min(tracks.length()-1,current+1)));playPause.setOnClickListener(v->togglePlayback());
        LinearLayout vh=row();vh.addView(label("SERVER MASTER VOLUME"),new LinearLayout.LayoutParams(0,-2,1));volumeValue=text("—",11,GREEN);vh.addView(volumeValue);left.addView(vh);
        volume=new SeekBar(this);volume.setMax(100);left.addView(volume);
        volume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean u){if(u)volumeValue.setText(p+"%");}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){postVolume(s.getProgress());}});TextView diagnose=button("DIAGNOSE ALSA");LinearLayout.LayoutParams diagnoseLp=new LinearLayout.LayoutParams(-1,dp(34));diagnoseLp.topMargin=dp(5);left.addView(diagnose,diagnoseLp);diagnose.setOnClickListener(v->showAlsaDiagnostics());
        LinearLayout right=col();right.setPadding(dp(13),dp(12),dp(13),dp(10));right.setBackground(surface(PANEL,LINE,18));LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(0,-1,0.55f);rp.leftMargin=dp(12);content.addView(right,rp);
        LinearLayout lh=row();TextView heading=text("Music library",18,WHITE);heading.setTypeface(ShefoTypography.get(this, Typeface.BOLD));lh.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
        trackCount=text("LOADING",9,GREEN);trackCount.setPadding(dp(9),dp(6),dp(9),dp(6));trackCount.setBackground(surface(ALT,LINE,20));lh.addView(trackCount);TextView refresh=button("REFRESH");LinearLayout.LayoutParams refreshLp=new LinearLayout.LayoutParams(-2,dp(32));refreshLp.leftMargin=dp(7);lh.addView(refresh,refreshLp);refresh.setOnClickListener(v->refreshLibrary());right.addView(lh);
        TextView path=text("SERVER STORAGE  ·  /DATA/MEDIA/MUSIC",9,MUTED);path.setPadding(0,dp(5),0,dp(10));right.addView(path);
        libraryScroll=new ScrollView(this);libraryScroll.setVerticalScrollBarEnabled(false);list=col();libraryScroll.addView(list);right.addView(libraryScroll,new LinearLayout.LayoutParams(-1,0,1));libraryScroll.getViewTreeObserver().addOnScrollChangedListener(()->{if(libraryScroll==null||list==null||pageAppending)return;View child=libraryScroll.getChildAt(0);if(child!=null&&libraryScroll.getScrollY()+libraryScroll.getHeight()>=child.getHeight()-dp(120))appendTrackPage();});
        setContentView(root);root.setAlpha(0f);root.animate().alpha(1f).setDuration(160).start();
    }
    private void addControl(LinearLayout row,TextView v,float weight){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(40),weight);p.setMargins(dp(3),0,dp(3),0);row.addView(v,p);}
    private void loadSettingsAndLibrary(){
        new Thread(()->{
            try{
                String cached=getSharedPreferences("shefo_music_cache",MODE_PRIVATE).getString("items","");
                if(cached.length()>2){
                    JSONArray local=new JSONArray(cached);
                    runOnUiThread(()->{tracks=local;renderTracks();restoreCurrentTrack();trackCount.setText(tracks.length()+" TRACKS · CACHED");});
                }
            }catch(Exception ignored){}
            try{
                JSONObject settings=get("/api/audio/settings");
                JSONArray found=new JSONArray(getText("/api/audio/library"));
                getSharedPreferences("shefo_music_cache",MODE_PRIVATE).edit().putString("items",found.toString()).putLong("updated",System.currentTimeMillis()).apply();
                runOnUiThread(()->{output=settings.optString("output","tablet");getSharedPreferences("shefo_audio_routing",MODE_PRIVATE).edit().putString("output",output).apply();outputText.setText(output.toUpperCase(Locale.US)+"  ▾");tracks=found;renderTracks();int shown=volumeFor(output,settings.optInt("volume",0));volume.setProgress(shown);volume.setVisibility("server".equals(output)?View.VISIBLE:View.GONE);volumeValue.setText(shown+"%");restoreCurrentTrack();});
            }catch(Exception e){runOnUiThread(()->{if(tracks.length()==0){trackCount.setText("OFFLINE");list.addView(text("Can't load music library. Check Core connection and API token.",13,MUTED));}});}
        },"shefo-audio-load").start();
    }
    private void refreshLibrary(){
        trackCount.setText("SCANNING…");
        new Thread(()->{try{
            request("POST","/api/audio/library/refresh","{}");
            JSONArray fresh=new JSONArray(getText("/api/audio/library"));
            getSharedPreferences("shefo_music_cache",MODE_PRIVATE).edit().putString("items",fresh.toString()).putLong("updated",System.currentTimeMillis()).apply();
            runOnUiThread(()->{tracks=fresh;renderTracks();restoreCurrentTrack();Toast.makeText(this,"Music library refreshed · "+fresh.length()+" tracks",Toast.LENGTH_SHORT).show();});
        }catch(Exception e){runOnUiThread(()->{trackCount.setText("OFFLINE");Toast.makeText(this,"Library refresh failed: "+e.getMessage(),Toast.LENGTH_LONG).show();});}},"shefo-library-refresh").start();
    }
    private void restoreCurrentTrack(){String p=getSharedPreferences(AudioService.PREFS,MODE_PRIVATE).getString("path","");for(int i=0;i<tracks.length();i++){JSONObject item=tracks.optJSONObject(i);if(item!=null&&p.equals(item.optString("path"))){current=i;showTrack(i);break;}}}
    private void renderTracks(){
        list.removeAllViews();renderedCount=0;pageAppending=false;trackCount.setText(tracks.length()+" TRACKS");
        if(tracks.length()==0){list.addView(text("No music files found.",13,MUTED));return;}
        appendTrackPage();
    }
    private void appendTrackPage(){
        if(pageAppending||renderedCount>=tracks.length()||list==null)return;
        pageAppending=true;
        int end=Math.min(tracks.length(),renderedCount+PAGE_SIZE);
        for(int i=renderedCount;i<end;i++){
            JSONObject o=tracks.optJSONObject(i);if(o==null)continue;final int n=i;
            LinearLayout item=row();item.setPadding(dp(9),dp(7),dp(9),dp(7));item.setBackground(surface(ALT,Color.rgb(34,45,37),12));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(5);list.addView(item,p);
            ImageView icon=new ImageView(this);icon.setImageResource(android.R.drawable.ic_media_play);icon.setColorFilter(GREEN);icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);item.addView(icon,new LinearLayout.LayoutParams(dp(30),dp(34)));
            LinearLayout names=col();TextView name=text(o.optString("title",o.optString("name")),12,WHITE);name.setMaxLines(1);names.addView(name);
            String artist=o.optString("artist","");if(artist.length()>0)names.addView(text(artist,9,MUTED));
            item.addView(names,new LinearLayout.LayoutParams(0,-2,1));item.addView(text("PLAY  ›",9,GREEN));item.setOnClickListener(v->playIndex(n));
        }
        renderedCount=end;pageAppending=false;trackCount.setText(tracks.length()+" TRACKS · "+renderedCount+" SHOWN");
    }
    private void showTrack(int i){JSONObject o=tracks.optJSONObject(i);if(o==null)return;nowPlaying.setText(o.optString("title",o.optString("name")));artistText.setText(o.optString("artist",o.optString("album","SERVER MUSIC LIBRARY")));duration.setText(timeText(o.optInt("duration",0)*1000));loadArtwork(trackPath(i));}
    private void loadArtwork(String path){MusicArtwork.load(this,server,token,path,artwork,android.R.drawable.ic_media_play);}
    private String trackPath(int i){return tracks.optJSONObject(i).optString("path");}
    private void playIndex(int i){if(i<0||i>=tracks.length())return;current=i;showTrack(i);JSONObject o=tracks.optJSONObject(i);Intent intent=new Intent(this,AudioService.class);intent.setAction(AudioService.ACTION_PLAY);intent.putExtra("path",trackPath(i));intent.putExtra("name",o.optString("title",o.optString("name")));intent.putExtra("artist",o.optString("artist",""));intent.putExtra("duration",o.optLong("duration",0)*1000L);intent.putExtra("output",output);intent.putExtra("server",server);intent.putExtra("token",token);startService(intent);playPause.setText("PAUSE");}
    private void playIndexAtCurrentPosition(int index,String selectedOutput){
        if(index<0||index>=tracks.length())return;
        current=index;showTrack(index);JSONObject o=tracks.optJSONObject(index);
        int position=0;try{position=Integer.parseInt(getSharedPreferences(AudioService.PREFS,MODE_PRIVATE).getString("position","0"));}catch(Exception ignored){}
        Intent intent=new Intent(this,AudioService.class);intent.setAction(AudioService.ACTION_PLAY);intent.putExtra("path",trackPath(index));intent.putExtra("name",o.optString("title",o.optString("name")));intent.putExtra("artist",o.optString("artist",""));intent.putExtra("duration",o.optLong("duration",0)*1000L);intent.putExtra("output",selectedOutput);intent.putExtra("server",server);intent.putExtra("token",token);intent.putExtra("position",position);intent.putExtra("preserve_position",true);startService(intent);playPause.setText("PAUSE");
    }
    private void togglePlayback(){String playing=getSharedPreferences(AudioService.PREFS,MODE_PRIVATE).getString("playing","false");Intent i=new Intent(this,AudioService.class);i.setAction("true".equals(playing)?AudioService.ACTION_PAUSE:AudioService.ACTION_RESUME);startService(i);}
    private void chooseOutput(){new AlertDialog.Builder(this).setTitle("Audio output").setSingleChoiceItems(new String[]{"Server speakers","Bluetooth speaker","Tablet speaker"},output.equals("server")?0:output.equals("bluetooth")?1:2,(d,w)->{String[] values={"server","bluetooth","tablet"};String next=values[w];d.dismiss();new Thread(()->{try{JSONObject b=new JSONObject();b.put("output",next);request("POST","/api/audio/output",b.toString());output=next;getSharedPreferences("shefo_audio_routing",MODE_PRIVATE).edit().putString("output",next).apply();getSharedPreferences(AudioService.PREFS,MODE_PRIVATE).edit().putString("output",next).apply();runOnUiThread(()->{outputText.setText(next.toUpperCase(Locale.US)+"  ▾");updateVolumeForOutput();String wasPlaying=getSharedPreferences(AudioService.PREFS,MODE_PRIVATE).getString("playing","false");if("true".equals(wasPlaying)&&current>=0)playIndexAtCurrentPosition(current,next);else{Intent route=new Intent(this,AudioService.class);route.setAction(AudioService.ACTION_SET_OUTPUT);route.putExtra("output",next);startService(route);}});}catch(Exception e){runOnUiThread(()->Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show());}},"shefo-output-switch").start();}).setNegativeButton("Cancel",null).show();}
    private void refreshPlayback(){android.content.SharedPreferences p=getSharedPreferences(AudioService.PREFS,MODE_PRIVATE);String name=p.getString("name","");if(name.length()>0){nowPlaying.setText(name);long pos=durationValue(p.getString("position","0"));long dur=durationValue(p.getString("duration","0"));if(!dragging&&System.currentTimeMillis()>seekPendingUntil){progress.setProgress(dur>0?(int)(pos*1000/dur):0);elapsed.setText(timeText((int)pos));if(dur>0)duration.setText(timeText((int)dur));}playPause.setText("true".equals(p.getString("playing","false"))?"PAUSE":"PLAY");}}
    private long durationValue(String value){try{return Long.parseLong(value);}catch(Exception e){return 0;}}
    private long durationMs(){try{return Long.parseLong(getSharedPreferences(AudioService.PREFS,MODE_PRIVATE).getString("duration","0"));}catch(Exception e){return 0;}}
    private String timeText(int ms){int sec=Math.max(0,ms/1000);return String.format(Locale.US,"%d:%02d",sec/60,sec%60);}
    private void showAlsaDiagnostics(){
        Toast.makeText(this,"Reading server ALSA devices…",Toast.LENGTH_SHORT).show();
        new Thread(()->{try{
            JSONObject info=get("/api/audio/diagnostics");
            String details=info.toString(2);
            runOnUiThread(()->{
                TextView body=text(details,11,WHITE);body.setTextIsSelectable(true);body.setPadding(dp(12),dp(10),dp(12),dp(10));
                ScrollView scroll=new ScrollView(this);scroll.addView(body);
                new AlertDialog.Builder(this).setTitle("ALSA diagnostics").setView(scroll).setPositiveButton("Close",null).show();
            });
        }catch(Exception e){runOnUiThread(()->Toast.makeText(this,"Diagnostics failed: "+e.getMessage(),Toast.LENGTH_LONG).show());}},"shefo-alsa-diagnostics").start();
    }

    private void refreshVolume(){if(!"server".equals(output)||System.currentTimeMillis()-lastVolumeRefresh<20000)return;lastVolumeRefresh=System.currentTimeMillis();new Thread(()->{try{JSONObject settings=get("/api/audio/settings");String selected=getSharedPreferences("shefo_audio_routing",MODE_PRIVATE).getString("output",settings.optString("output","tablet"));int v=volumeFor(selected,settings.optInt("volume",0));runOnUiThread(()->{if(!volume.isPressed()&&volume.getProgress()!=v)volume.setProgress(v);volumeValue.setText(v+"%");});}catch(Exception ignored){}},"shefo-volume-sync").start();}
    private int volumeFor(String selected,int serverValue){if("server".equals(selected))return serverValue;AudioManager am=(AudioManager)getSystemService(AUDIO_SERVICE);int max=am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);return max>0?Math.round(am.getStreamVolume(AudioManager.STREAM_MUSIC)*100f/max):0;}
    private void updateVolumeForOutput(){boolean isServer="server".equals(output);volume.setVisibility(isServer?View.VISIBLE:View.GONE);volumeValue.setText(isServer?"—%":volumeFor(output,0)+"%");new Thread(()->{try{JSONObject settings=get("/api/audio/settings");int value=volumeFor(output,settings.optInt("volume",0));runOnUiThread(()->{volume.setProgress(value);volumeValue.setText(value+"%");});}catch(Exception ignored){}}).start();}
    private void postVolume(int v){if(!"server".equals(output)){AudioManager am=(AudioManager)getSystemService(AUDIO_SERVICE);int max=am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);am.setStreamVolume(AudioManager.STREAM_MUSIC,Math.round(v*max/100f),0);volumeValue.setText(v+"%");return;}try{JSONObject b=new JSONObject();b.put("volume",v);new Thread(()->{try{String result=request("POST","/api/audio/volume",b.toString());JSONObject response=new JSONObject(result);int actual=response.optInt("volume",v);runOnUiThread(()->volumeValue.setText(actual+"%"));}catch(Exception e){runOnUiThread(()->Toast.makeText(this,"ALSA volume failed: "+e.getMessage(),Toast.LENGTH_LONG).show());}},"shefo-audio-volume").start();}catch(Exception ignored){}}
    private JSONObject get(String p)throws Exception{return new JSONObject(getText(p));}
    private String getText(String p)throws Exception{return request("GET",p,null);}
    private HttpURLConnection connection(String path)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(path).openConnection();c.setConnectTimeout(7000);c.setReadTimeout(15000);c.setRequestProperty("X-API-Token",token);return c;}
    private String request(String method,String path,String body)throws Exception{HttpURLConnection c=connection(server+path);c.setRequestMethod(method);if(body!=null){c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");c.getOutputStream().write(body.getBytes("UTF-8"));}int code=c.getResponseCode();InputStream in=code>=400?c.getErrorStream():c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;while(in!=null&&(n=in.read(b))>0)out.write(b,0,n);if(in!=null)in.close();c.disconnect();if(code<200||code>=300)throw new IOException("HTTP "+code+": "+out.toString("UTF-8"));return out.toString("UTF-8");}
    @Override protected void onDestroy(){handler.removeCallbacks(ticker);super.onDestroy();}
}

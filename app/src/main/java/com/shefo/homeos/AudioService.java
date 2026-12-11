package com.shefo.homeos;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.io.OutputStream;
import java.util.Collections;

/** Keeps tablet playback alive while the user navigates between Home, Audio and Devices. */
public class AudioService extends Service {
    public static final String PREFS="shefo_audio_state";
    public static final String ACTION_PLAY="play", ACTION_PAUSE="pause", ACTION_RESUME="resume",
            ACTION_SEEK="seek", ACTION_STOP="stop", ACTION_PRELOAD="preload", ACTION_SET_OUTPUT="set_output";
    private static final int NOTIFICATION_ID=731;
    private final IBinder binder=new LocalBinder();
    private MediaPlayer player, preloadedPlayer;
    private String preloadedPath="";
    private boolean preloadedReady=false;
    private String server, token, path="", name="", artist="", output="tablet";
    private long declaredDuration=0;
    private int savedPosition=0;
    private volatile long seekOverrideUntil=0;
    private boolean polling=false;
    private volatile boolean serverPlayerReady=false;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable ticker=new Runnable(){public void run(){publishState();handler.postDelayed(this,1000);}};

    public class LocalBinder extends Binder { public AudioService getService(){return AudioService.this;} }
    @Override public IBinder onBind(Intent intent){return binder;}

    @Override public void onCreate(){
        super.onCreate();
        android.content.SharedPreferences p=getSharedPreferences("HomeActivity",MODE_PRIVATE);
        server=p.getString("server","http://192.168.100.5:8001");
        token=p.getString("api_token","");
        android.content.SharedPreferences state=getSharedPreferences(PREFS,MODE_PRIVATE);
        path=state.getString("path","");name=state.getString("name","");artist=state.getString("artist","");
        output=state.getString("output","tablet");
        try{savedPosition=Integer.parseInt(state.getString("position","0"));}catch(Exception ignored){}
        try{declaredDuration=Long.parseLong(state.getString("duration","0"));}catch(Exception ignored){}
    }

    @Override public int onStartCommand(Intent intent,int flags,int startId){
        if(intent==null){if("true".equals(getSharedPreferences(PREFS,MODE_PRIVATE).getString("playing","false")))handler.postDelayed(()->resume(),700);return START_STICKY;}
        String action=intent.getAction();
        if(ACTION_PRELOAD.equals(action)){preload(intent);}
        else if(ACTION_PLAY.equals(action)){
            path=intent.getStringExtra("path");name=intent.getStringExtra("name");
            if(intent.getBooleanExtra("preserve_position",false)){savedPosition=intent.getIntExtra("position",0);if(savedPosition<=0){try{savedPosition=Integer.parseInt(getSharedPreferences(PREFS,MODE_PRIVATE).getString("position","0"));}catch(Exception ignored){}}}else savedPosition=0;save("position",savedPosition);
            output=intent.getStringExtra("output");if(output==null)output=getSharedPreferences("shefo_audio_routing",MODE_PRIVATE).getString("output","tablet");saveOutput(output);
            artist=intent.getStringExtra("artist");if(artist==null)artist="";
            declaredDuration=intent.getLongExtra("duration",0);
            server=intent.getStringExtra("server");token=intent.getStringExtra("token");
            releasePlayer();
            save("loading",true);save("error","");
            if("server".equals(output))serverPlay();else tabletPlay();
        }else if(ACTION_SET_OUTPUT.equals(action)){String next=intent.getStringExtra("output");if(next!=null){String previous=output;output=next;saveOutput(next);if("server".equals(next)){releasePlayer();releasePreload();serverPlayerReady=false;}else if("server".equals(previous)){serverPlayerReady=false;}}}
        else if(ACTION_PAUSE.equals(action))pause();
        else if(ACTION_RESUME.equals(action))resume();
        else if(ACTION_SEEK.equals(action))seek(intent.getIntExtra("position",0));
        else if(ACTION_STOP.equals(action))stopPlayback();
        return START_STICKY;
    }

    private void preload(Intent intent){
        String nextPath=intent.getStringExtra("path");
        if(nextPath==null||nextPath.length()==0||nextPath.equals(path)||nextPath.equals(preloadedPath))return;
        releasePreload();
        String nextServer=intent.getStringExtra("server");if(nextServer!=null)server=nextServer;
        String nextToken=intent.getStringExtra("token");if(nextToken!=null)token=nextToken;
        try{
            preloadedPath=nextPath;preloadedReady=false;preloadedPlayer=new MediaPlayer();
            preloadedPlayer.setWakeMode(this,PowerManager.PARTIAL_WAKE_LOCK);
            String url=server+"/api/audio/stream?path="+URLEncoder.encode(nextPath,"UTF-8");
            preloadedPlayer.setDataSource(this,Uri.parse(url),Collections.singletonMap("X-API-Token",token));
            preloadedPlayer.setOnPreparedListener(mp->{preloadedReady=true;});
            preloadedPlayer.setOnErrorListener((mp,w,e)->{releasePreload();return true;});
            preloadedPlayer.prepareAsync();
        }catch(Exception e){releasePreload();}
    }

    private void releasePreload(){
        if(preloadedPlayer!=null){try{preloadedPlayer.reset();}catch(Exception ignored){}try{preloadedPlayer.release();}catch(Exception ignored){}}
        preloadedPlayer=null;preloadedPath="";preloadedReady=false;
    }

    private void attachPlaybackListeners(MediaPlayer mp){
        mp.setOnCompletionListener(done->{save("position",0);save("playing",false);save("loading",false);handler.removeCallbacks(ticker);stopForeground(true);stopSelf();});
        mp.setOnErrorListener((failed,w,e)->{save("playing",false);save("loading",false);save("error","MediaPlayer error "+w+"/"+e);stopForeground(true);return true;});
    }

    private void tabletPlay(){
        try{
            startForeground(NOTIFICATION_ID,notification());save("loading",true);save("playing",false);save("error","");
            if(preloadedPlayer!=null&&preloadedReady&&path.equals(preloadedPath)){
                releasePlayer();player=preloadedPlayer;preloadedPlayer=null;preloadedPath="";preloadedReady=false;
                attachPlaybackListeners(player);player.start();save("loading",false);save("playing",true);publishState();
            }else{
                releasePreload();releasePlayer();player=new MediaPlayer();player.setWakeMode(this,PowerManager.PARTIAL_WAKE_LOCK);
                String url=server+"/api/audio/stream?path="+URLEncoder.encode(path,"UTF-8");
                player.setDataSource(this,Uri.parse(url),Collections.singletonMap("X-API-Token",token));
                player.setOnPreparedListener(mp->{if(savedPosition>0)try{mp.seekTo(savedPosition);}catch(Exception ignored){}attachPlaybackListeners(mp);mp.start();savedPosition=0;startForeground(NOTIFICATION_ID,notification());publishState();});
                player.prepareAsync();
            }
            save("path",path);save("name",name);save("artist",artist);save("output",output);saveOutput(output);save("duration",declaredDuration);
            handler.removeCallbacks(ticker);handler.post(ticker);
        }catch(Exception e){save("error",e.getMessage()==null?e.getClass().getSimpleName():e.getMessage());save("loading",false);save("playing",false);stopForeground(true);releasePlayer();releasePreload();}
    }

    private void serverPlay(){
        releasePreload();releasePlayer();
        new Thread(()->{try{
            JSONObject b=new JSONObject();b.put("path",path);b.put("position",Math.max(0,savedPosition)/1000.0);request("POST","/api/audio/play",b);serverPlayerReady=true;
            save("path",path);save("name",name);save("artist",artist);save("output","server");saveOutput("server");save("duration",declaredDuration);save("playing",true);save("loading",false);save("error","");
            startForeground(NOTIFICATION_ID,notification());handler.removeCallbacks(ticker);handler.post(ticker);
        }catch(Exception e){serverPlayerReady=false;save("error",e.getMessage());save("loading",false);save("playing",false);}},"shefo-server-play").start();
    }

    private void pause(){
        if("server".equals(output)){new Thread(()->{try{request("POST","/api/audio/pause",new JSONObject());save("playing",false);}catch(Exception e){save("error",e.getMessage());}}).start();}
        else if(player!=null&&player.isPlaying()){player.pause();publishState();}
    }
    private void resume(){
        if("server".equals(output)){if(serverPlayerReady){new Thread(()->{try{request("POST","/api/audio/resume",new JSONObject());save("playing",true);}catch(Exception e){serverPlayerReady=false;try{savedPosition=Integer.parseInt(getSharedPreferences(PREFS,MODE_PRIVATE).getString("position","0"));}catch(Exception ignored){}serverPlay();}}).start();}else{try{savedPosition=Integer.parseInt(getSharedPreferences(PREFS,MODE_PRIVATE).getString("position","0"));}catch(Exception ignored){}serverPlay();}}
        else if(player!=null){player.start();publishState();}
        else if(path!=null&&path.length()>0){try{savedPosition=Integer.parseInt(getSharedPreferences(PREFS,MODE_PRIVATE).getString("position","0"));}catch(Exception ignored){}tabletPlay();}
    }
    private void seek(int position){
        savedPosition=Math.max(0,position);seekOverrideUntil=System.currentTimeMillis()+3500L;save("position",savedPosition);
        if("server".equals(output)){new Thread(()->{try{JSONObject b=new JSONObject();b.put("position",position/1000.0);request("POST","/api/audio/seek",b);save("position",savedPosition);}catch(Exception e){save("error",e.getMessage());}}).start();}
        else if(player!=null)try{player.seekTo(position);}catch(Exception ignored){}
    }
    private void stopPlayback(){serverPlayerReady=false;if("server".equals(output)){new Thread(()->{try{request("POST","/api/audio/stop",new JSONObject());}catch(Exception ignored){}},"shefo-stop-server-audio").start();}releasePlayer();releasePreload();save("playing",false);save("position",0);handler.removeCallbacks(ticker);stopForeground(true);stopSelf();}
    private void publishState(){
        try {
            if(player!=null){save("position",player.getCurrentPosition());save("duration",player.getDuration());save("playing",player.isPlaying());save("loading",false);}
            else if("server".equals(output) && !polling) {
                polling=true;
                new Thread(()->{try{
                    HttpURLConnection c=(HttpURLConnection)new URL(server+"/api/audio/state").openConnection();
                    c.setConnectTimeout(2500);c.setReadTimeout(2500);c.setRequestProperty("X-API-Token",token);
                    java.io.BufferedReader r=new java.io.BufferedReader(new java.io.InputStreamReader(c.getInputStream(),"UTF-8"));
                    StringBuilder b=new StringBuilder();String line;while((line=r.readLine())!=null)b.append(line);r.close();c.disconnect();
                    JSONObject state=new JSONObject(b.toString());
                    if(System.currentTimeMillis()>seekOverrideUntil)save("position",state.optLong("position",0));save("duration",state.optLong("duration",declaredDuration));save("playing",state.optBoolean("playing",false));
                }catch(Exception ignored){}finally{polling=false;}},"shefo-server-state").start();
            }
        }catch(Exception ignored){}
    }
    private Notification notification(){
        Intent open=new Intent(this,AudioActivity.class);
        PendingIntent pi=PendingIntent.getActivity(this,0,open,PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder b=new Notification.Builder(this).setContentTitle("Shefo Home")
                .setContentText(name==null?"Music":name).setSmallIcon(android.R.drawable.ic_media_play)
                .setContentIntent(pi).setOngoing(true);
        if(Build.VERSION.SDK_INT>=16)b.addAction(android.R.drawable.ic_media_pause,"Pause",
                PendingIntent.getService(this,2,new Intent(this,AudioService.class).setAction(ACTION_PAUSE),PendingIntent.FLAG_UPDATE_CURRENT));
        return b.build();
    }
    private void saveOutput(String value){getSharedPreferences("shefo_audio_routing",MODE_PRIVATE).edit().putString("output",value).apply();save("output",value);}
    private void save(String key,Object value){getSharedPreferences(PREFS,MODE_PRIVATE).edit().putString(key,String.valueOf(value)).apply();}
    private void releasePlayer(){if(player!=null){try{player.stop();}catch(Exception ignored){}player.release();player=null;}}
    private void request(String method,String path,JSONObject body)throws Exception{
        HttpURLConnection c=(HttpURLConnection)new URL(server+path).openConnection();
        c.setConnectTimeout(7000);c.setReadTimeout(12000);c.setRequestMethod(method);c.setRequestProperty("X-API-Token",token);
        if(body!=null){c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");OutputStream o=c.getOutputStream();o.write(body.toString().getBytes("UTF-8"));o.close();}
        int code=c.getResponseCode();if(code<200||code>=300)throw new Exception("HTTP "+code);c.disconnect();
    }
    @Override public void onDestroy(){handler.removeCallbacks(ticker);releasePlayer();releasePreload();super.onDestroy();}
}

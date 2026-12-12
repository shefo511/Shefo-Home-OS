package com.shefo.homeos;

import android.app.*;
import android.content.*;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.SystemClock;
import org.json.*;
import java.io.*;
import java.net.*;
import java.util.Calendar;
import java.util.TimeZone;

public class AlarmReceiver extends BroadcastReceiver {
    private static final String ACTION_ALARM="com.shefo.homeos.ACTION_ALARM";
    private static final String ACTION_STOP="com.shefo.homeos.ACTION_STOP_ALARM";
    private static final String ACTION_TIME_SYNC="com.shefo.homeos.ACTION_TIME_SYNC";
    private static final long SYNC_INTERVAL=30L*60L*1000L;
    private static final TimeZone UTC=TimeZone.getTimeZone("UTC");

    private static PendingIntent pending(Context c,long id) {
        Intent i=new Intent(c,AlarmReceiver.class);
        i.setAction(ACTION_ALARM);
        i.setData(Uri.parse("shefo://alarm/"+id));
        i.putExtra("alarm_id",id);
        return PendingIntent.getBroadcast(c,(int)(id&0x7fffffff),i,PendingIntent.FLAG_UPDATE_CURRENT);
    }
    private static boolean repeats(JSONObject alarm) {
        JSONArray days=alarm.optJSONArray("days");
        return days!=null&&days.length()>0;
    }
    private static boolean containsDay(JSONObject alarm,int day) {
        JSONArray days=alarm.optJSONArray("days");
        if(days==null)return false;
        for(int i=0;i<days.length();i++)if(days.optInt(i)==day)return true;
        return false;
    }
    private static long nextOccurrence(JSONObject alarm,long now,long cairoOffset) {
        long localNow=now+cairoOffset;
        Calendar base=Calendar.getInstance(UTC);
        base.setTimeInMillis(localNow);
        Calendar source=Calendar.getInstance(UTC);
        source.setTimeInMillis(alarm.optLong("time",now)+cairoOffset);
        int hour=alarm.has("hour")?alarm.optInt("hour"):source.get(Calendar.HOUR_OF_DAY);
        int minute=alarm.has("minute")?alarm.optInt("minute"):source.get(Calendar.MINUTE);
        for(int day=0;day<=7;day++) {
            Calendar candidate=(Calendar)base.clone();
            candidate.add(Calendar.DAY_OF_YEAR,day);
            candidate.set(Calendar.HOUR_OF_DAY,hour);
            candidate.set(Calendar.MINUTE,minute);
            candidate.set(Calendar.SECOND,0);
            candidate.set(Calendar.MILLISECOND,0);
            long candidateEpoch=candidate.getTimeInMillis()-cairoOffset;
            if(containsDay(alarm,candidate.get(Calendar.DAY_OF_WEEK))&&candidateEpoch>now)
                return candidateEpoch;
        }
        return now+7L*24L*60L*60L*1000L;
    }
    public static void schedule(Context c,JSONObject alarm) {
        long id=alarm.optLong("id");
        if(id==0)return;
        long now=InternetClock.now(c);
        long offset=InternetClock.cairoOffset(c);
        long when=alarm.optLong("time",0L);
        if(repeats(alarm)) {
            when=nextOccurrence(alarm,now,offset);
        } else if(alarm.has("year")&&alarm.has("month")&&alarm.has("day")
                &&alarm.has("hour")&&alarm.has("minute")) {
            Calendar target=Calendar.getInstance(UTC);
            target.clear();
            target.set(alarm.optInt("year"),alarm.optInt("month"),alarm.optInt("day"),
                    alarm.optInt("hour"),alarm.optInt("minute"),0);
            when=target.getTimeInMillis()-offset;
        }
        if(when<=now)return;
        long delay=when-now;
        AlarmManager manager=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
        PendingIntent operation=pending(c,id);
        manager.setExact(AlarmManager.ELAPSED_REALTIME_WAKEUP,
                SystemClock.elapsedRealtime()+delay,operation);
    }
    public static void scheduleClockSync(Context c) {
        Intent i=new Intent(c,AlarmReceiver.class);
        i.setAction(ACTION_TIME_SYNC);
        i.setData(Uri.parse("shefo://clock-sync"));
        PendingIntent operation=PendingIntent.getBroadcast(c,0x5348,i,PendingIntent.FLAG_UPDATE_CURRENT);
        AlarmManager manager=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
        manager.setExact(AlarmManager.ELAPSED_REALTIME_WAKEUP,
                SystemClock.elapsedRealtime()+SYNC_INTERVAL,operation);
    }
    private void runClockSync(Context c,PendingResult result) {
        InternetClock.sync(c,()->{
            rescheduleAll(c);
            scheduleClockSync(c);
            result.finish();
        });
    }
    public static void cancel(Context c,long id) {
        AlarmManager manager=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
        PendingIntent operation=pending(c,id);
        manager.cancel(operation);
        operation.cancel();
    }
    private static PendingIntent stopPending(Context c,long id) {
        Intent i=new Intent(c,AlarmReceiver.class);
        i.setAction(ACTION_STOP);
        i.putExtra("alarm_id",id);
        return PendingIntent.getBroadcast(c,(int)((id+17)&0x7fffffff),i,PendingIntent.FLAG_UPDATE_CURRENT);
    }
    @Override public void onReceive(Context c,Intent i) {
        if(i==null)return;
        if(ACTION_TIME_SYNC.equals(i.getAction())) {
            runClockSync(c,goAsync());
            return;
        }
        if(ACTION_STOP.equals(i.getAction())) {
            stopAlarm(c,i.getLongExtra("alarm_id",0));
            return;
        }
        if(Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())) {
            InternetClock.resetForBoot(c);
            final PendingResult pendingResult=goAsync();
            InternetClock.sync(c,()->{
                restore(c);
                scheduleClockSync(c);
                pendingResult.finish();
            });
            return;
        }
        long id=i.getLongExtra("alarm_id",0);
        boolean server="server".equals(c.getSharedPreferences("shefo_audio_routing",0).getString("output","tablet"));
        if(server)serverRequest(c,"/api/audio/alarm/start");
        Notification.Builder b=new Notification.Builder(c)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("Shefo Home alarm")
                .setContentText("Your scheduled alarm is due.")
                .setAutoCancel(false).setOngoing(true)
                .setWhen(InternetClock.now(c))
                .setVibrate(new long[]{0,500,250,500});
        if(!server) {
            Uri sound=RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if(sound==null)sound=RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            if(sound!=null)b.setSound(sound);
        }
        Intent open=new Intent(c,AlarmActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        b.setContentIntent(PendingIntent.getActivity(c,(int)(id&0x7fffffff),open,PendingIntent.FLAG_UPDATE_CURRENT));
        b.addAction(android.R.drawable.ic_menu_close_clear_cancel,"STOP",stopPending(c,id));
        ((NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE)).notify((int)(id&0x7fffffff),b.build());
        removeFired(c,id);
    }
    private static void stopAlarm(Context c,long id) {
        ((NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE)).cancel((int)(id&0x7fffffff));
        if("server".equals(c.getSharedPreferences("shefo_audio_routing",0).getString("output","tablet")))
            serverRequest(c,"/api/audio/alarm/stop");
    }
    private static void serverRequest(Context c,String path) {
        new Thread(()->{
            HttpURLConnection x=null;
            try {
                SharedPreferences p=c.getSharedPreferences("HomeActivity",0);
                String s=p.getString("server","http://192.168.100.5:8001"),t=p.getString("api_token","");
                x=(HttpURLConnection)new URL(s+path).openConnection();
                x.setConnectTimeout(4000);x.setReadTimeout(5000);x.setRequestMethod("POST");
                x.setRequestProperty("X-API-Token",t);x.setRequestProperty("Content-Type","application/json");
                x.setDoOutput(true);x.getOutputStream().write("{}".getBytes("UTF-8"));x.getResponseCode();
            } catch(Exception ignored) {
            } finally {if(x!=null)x.disconnect();}
        },"shefo-server-alarm").start();
    }
    public static void restore(Context c) {
        try {
            JSONArray alarms=new JSONArray(c.getSharedPreferences("shefo_alarms",0).getString("items","[]"));
            for(int n=0;n<alarms.length();n++) {
                JSONObject alarm=alarms.optJSONObject(n);
                if(alarm!=null)schedule(c,alarm);
            }
        } catch(Exception ignored) {}
    }
    public static void rescheduleAll(Context c) {
        restore(c);
    }
    private void removeFired(Context c,long id) {
        try {
            JSONArray old=new JSONArray(c.getSharedPreferences("shefo_alarms",0).getString("items","[]"));
            JSONArray next=new JSONArray();
            for(int n=0;n<old.length();n++) {
                JSONObject alarm=old.optJSONObject(n);
                if(alarm==null)continue;
                if(alarm.optLong("id")==id) {
                    if(repeats(alarm)) {
                        next.put(alarm);
                        schedule(c,alarm);
                    }
                } else next.put(alarm);
            }
            c.getSharedPreferences("shefo_alarms",0).edit().putString("items",next.toString()).apply();
        } catch(Exception ignored) {}
    }
}

package com.shefo.homeos;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import org.json.JSONArray;
import org.json.JSONObject;

public class AlarmReceiver extends BroadcastReceiver {
    private static final String ACTION_ALARM="com.shefo.homeos.ACTION_ALARM";
    private static PendingIntent pending(Context context,long id){
        Intent intent=new Intent(context,AlarmReceiver.class);intent.setAction(ACTION_ALARM);intent.setData(Uri.parse("shefo://alarm/"+id));intent.putExtra("alarm_id",id);
        return PendingIntent.getBroadcast(context,(int)(id&0x7fffffff),intent,PendingIntent.FLAG_UPDATE_CURRENT);
    }
    public static void schedule(Context context,JSONObject item){
        long id=item.optLong("id"),when=item.optLong("time");if(id==0||when<=0)return;
        AlarmManager manager=(AlarmManager)context.getSystemService(Context.ALARM_SERVICE);
        PendingIntent operation=pending(context,id);
        if(Build.VERSION.SDK_INT>=19)manager.setExact(AlarmManager.RTC_WAKEUP,when,operation);else manager.set(AlarmManager.RTC_WAKEUP,when,operation);
    }
    public static void cancel(Context context,long id){
        AlarmManager manager=(AlarmManager)context.getSystemService(Context.ALARM_SERVICE);PendingIntent operation=pending(context,id);manager.cancel(operation);operation.cancel();
    }
    @Override public void onReceive(Context context,Intent intent){
        if(Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())){restore(context);return;}
        long id=intent.getLongExtra("alarm_id",0);
        Notification.Builder builder=new Notification.Builder(context).setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle("Shefo Home alarm").setContentText("Your scheduled alarm is due.").setAutoCancel(true).setWhen(System.currentTimeMillis()).setVibrate(new long[]{0,500,250,500});
        Uri sound=RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);if(sound==null)sound=RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);if(sound!=null)builder.setSound(sound);
        Intent open=new Intent(context,HomeActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent tap=PendingIntent.getActivity(context,(int)(id&0x7fffffff),open,PendingIntent.FLAG_UPDATE_CURRENT);builder.setContentIntent(tap);
        NotificationManager manager=(NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);manager.notify((int)(id&0x7fffffff),builder.build());
        removeFired(context,id);
    }
    private void restore(Context context){
        try{JSONArray items=new JSONArray(context.getSharedPreferences("shefo_alarms",Context.MODE_PRIVATE).getString("items","[]"));long now=System.currentTimeMillis();for(int i=0;i<items.length();i++){JSONObject item=items.optJSONObject(i);if(item!=null&&item.optLong("time")>now)schedule(context,item);}}catch(Exception ignored){}
    }
    private void removeFired(Context context,long id){
        try{JSONArray old=new JSONArray(context.getSharedPreferences("shefo_alarms",Context.MODE_PRIVATE).getString("items","[]"));JSONArray next=new JSONArray();for(int i=0;i<old.length();i++){JSONObject item=old.optJSONObject(i);if(item!=null&&item.optLong("id")!=id)next.put(item);}context.getSharedPreferences("shefo_alarms",Context.MODE_PRIVATE).edit().putString("items",next.toString()).apply();}catch(Exception ignored){}
    }
}

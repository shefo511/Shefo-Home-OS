package com.shefo.homeos;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class AlarmActivity extends Activity {
    private static final int BG=Color.rgb(8,12,11), PANEL=Color.rgb(19,25,22), GREEN=Color.rgb(174,255,75), WHITE=Color.rgb(239,245,239), MUTED=Color.rgb(139,151,142);
    private LinearLayout alarmList;
    private JSONArray alarms;

    private int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    private TextView text(String value,int size,int color){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);t.setIncludeFontPadding(false);return t;}
    private GradientDrawable surface(int color,int stroke,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));d.setStroke(dp(1),stroke);return d;}

    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,WindowManager.LayoutParams.FLAG_FULLSCREEN);
        load();build();
    }
    private void load(){try{alarms=new JSONArray(getSharedPreferences("shefo_alarms",MODE_PRIVATE).getString("items","[]"));}catch(Exception e){alarms=new JSONArray();}}
    private void save(){getSharedPreferences("shefo_alarms",MODE_PRIVATE).edit().putString("items",alarms.toString()).apply();}

    private void build(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(22),dp(12),dp(22),dp(12));root.setBackgroundColor(BG);
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);
        TextView back=text("‹",34,GREEN);back.setGravity(Gravity.CENTER);header.addView(back,new LinearLayout.LayoutParams(dp(46),dp(48)));back.setOnClickListener(v->finish());
        LinearLayout title=new LinearLayout(this);title.setOrientation(LinearLayout.VERTICAL);TextView heading=text("Alarm Center",23,WHITE);heading.setTypeface(Typeface.DEFAULT,Typeface.BOLD);title.addView(heading);title.addView(text("SHEFO  /  LOCAL SCHEDULE",10,MUTED));header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        TextView add=text("+  ADD ALARM",12,GREEN);add.setGravity(Gravity.CENTER);add.setTypeface(Typeface.DEFAULT,Typeface.BOLD);add.setPadding(dp(14),0,dp(14),0);add.setBackground(surface(PANEL,GREEN,14));header.addView(add,new LinearLayout.LayoutParams(-2,dp(42)));add.setOnClickListener(v->chooseTime());root.addView(header);
        TextView note=text("Alarms are stored on this tablet and scheduled locally.",11,MUTED);LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(-1,dp(34));np.topMargin=dp(8);root.addView(note,np);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);alarmList=new LinearLayout(this);alarmList.setOrientation(LinearLayout.VERTICAL);scroll.addView(alarmList);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        renderAlarms();setContentView(root);
    }

    private void chooseTime(){
        Calendar now=Calendar.getInstance();
        TimePickerDialog picker=new TimePickerDialog(this,(view,hour,minute)->{
            Calendar when=Calendar.getInstance();when.set(Calendar.HOUR_OF_DAY,hour);when.set(Calendar.MINUTE,minute);when.set(Calendar.SECOND,0);when.set(Calendar.MILLISECOND,0);
            if(when.getTimeInMillis()<=System.currentTimeMillis())when.add(Calendar.DAY_OF_YEAR,1);
            try{
                JSONObject item=new JSONObject();long id=System.currentTimeMillis();item.put("id",id);item.put("time",when.getTimeInMillis());item.put("label","Shefo Home alarm");
                alarms.put(item);save();AlarmReceiver.schedule(this,item);renderAlarms();
                Toast.makeText(this,"Alarm scheduled",Toast.LENGTH_SHORT).show();
            }catch(Exception e){Toast.makeText(this,"Could not save alarm",Toast.LENGTH_LONG).show();}
        },now.get(Calendar.HOUR_OF_DAY),now.get(Calendar.MINUTE),true);
        picker.setTitle("Set alarm time");picker.show();
    }

    private void renderAlarms(){
        alarmList.removeAllViews();
        if(alarms.length()==0){TextView empty=text("No alarms scheduled.\n\nAdd an alarm to get started.",15,MUTED);empty.setGravity(Gravity.CENTER);alarmList.addView(empty,new LinearLayout.LayoutParams(-1,dp(180)));return;}
        for(int i=0;i<alarms.length();i++){
            JSONObject item=alarms.optJSONObject(i);if(item==null)continue;
            final long id=item.optLong("id");long time=item.optLong("time");
            LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(15),dp(10),dp(12),dp(10));row.setBackground(surface(PANEL,Color.rgb(43,57,46),17));
            LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,dp(76));rp.topMargin=dp(7);alarmList.addView(row,rp);
            LinearLayout details=new LinearLayout(this);details.setOrientation(LinearLayout.VERTICAL);TextView clock=text(new SimpleDateFormat("h:mm a",Locale.getDefault()).format(new Date(time)),25,WHITE);clock.setTypeface(Typeface.DEFAULT,Typeface.BOLD);details.addView(clock);details.addView(text(new SimpleDateFormat("EEEE, d MMMM",Locale.getDefault()).format(new Date(time)),10,MUTED));row.addView(details,new LinearLayout.LayoutParams(0,-2,1));
            TextView remove=text("REMOVE",10,GREEN);remove.setGravity(Gravity.CENTER);remove.setTypeface(Typeface.DEFAULT,Typeface.BOLD);row.addView(remove,new LinearLayout.LayoutParams(dp(76),dp(42)));remove.setOnClickListener(v->removeAlarm(id));
        }
    }
    private void removeAlarm(long id){
        JSONArray next=new JSONArray();for(int i=0;i<alarms.length();i++){JSONObject item=alarms.optJSONObject(i);if(item!=null&&item.optLong("id")!=id)next.put(item);else if(item!=null)AlarmReceiver.cancel(this,id);}
        alarms=next;save();renderAlarms();
    }
}

package com.shefo.homeos;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import org.json.JSONArray;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class StartupActivity extends Activity {
    private final Handler handler=new Handler();
    private boolean launched=false;
    private TextView status;
    private String server,token;
    private int dp(int v){return(int)(v*getResources().getDisplayMetrics().density+0.5f);}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        android.content.SharedPreferences p=getSharedPreferences("HomeActivity",MODE_PRIVATE);
        server=p.getString("server","http://192.168.100.5:8001");token=p.getString("api_token","");
        build();
        // Never hold the launcher behind a network scan. The home UI opens first;
        // library warming continues silently and updates the local cache in background.
        handler.postDelayed(this::openHome,120);
    }
    private void build(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setGravity(Gravity.CENTER);root.setPadding(dp(32),dp(20),dp(32),dp(20));
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{Color.rgb(8,14,12),Color.rgb(17,28,22),Color.rgb(7,11,10)});root.setBackground(bg);
        TextView logo=new TextView(this);logo.setTypeface(ShefoTypography.get(this,Typeface.NORMAL));logo.setText("shefo");logo.setTextSize(48);logo.setTextColor(Color.rgb(239,245,239));logo.setTypeface(ShefoTypography.get(this, Typeface.BOLD));logo.setGravity(Gravity.CENTER);root.addView(logo);
        TextView sub=new TextView(this);sub.setTypeface(ShefoTypography.get(this,Typeface.NORMAL));sub.setText("HOME  /  LOCAL DISPLAY");sub.setTextSize(10);sub.setTextColor(Color.rgb(139,151,142));sub.setGravity(Gravity.CENTER);LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-2,-2);sp.topMargin=dp(8);root.addView(sub,sp);
        ProgressBar progress=new ProgressBar(this);progress.setIndeterminate(true);LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(dp(38),dp(38));pp.topMargin=dp(42);root.addView(progress,pp);
        status=new TextView(this);status.setTypeface(ShefoTypography.get(this,Typeface.NORMAL));status.setText("Preparing your home…");status.setTextSize(12);status.setTextColor(Color.rgb(174,255,75));status.setGravity(Gravity.CENTER);LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(-1,-2);tp.topMargin=dp(18);root.addView(status,tp);
        TextView footer=new TextView(this);footer.setTypeface(ShefoTypography.get(this,Typeface.NORMAL));footer.setText("CONNECTING TO SHEFO CORE");footer.setTextSize(9);footer.setTextColor(Color.rgb(91,105,94));footer.setGravity(Gravity.CENTER);LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(-1,-2);fp.topMargin=dp(52);root.addView(footer,fp);
        setContentView(root);
    }
    private void loadLibrary(){
        HttpURLConnection c=null;
        try{
            c=(HttpURLConnection)new URL(server+"/api/audio/library").openConnection();c.setConnectTimeout(5000);c.setReadTimeout(45000);c.setRequestProperty("X-API-Token",token);
            int code=c.getResponseCode();if(code<200||code>=300)throw new Exception("HTTP "+code);
            BufferedReader reader=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"));StringBuilder body=new StringBuilder();String line;while((line=reader.readLine())!=null)body.append(line);reader.close();
            JSONArray items=new JSONArray(body.toString());
            getSharedPreferences("shefo_music_cache",MODE_PRIVATE).edit().putString("items",items.toString()).putLong("updated",System.currentTimeMillis()).apply();
            // Cache warmed. HomeActivity reads this immediately on its first frame.
        }catch(Exception e){ /* Offline is not a reason to delay the local home screen. */ }
        finally{if(c!=null)c.disconnect();}
    }
    private void openHome(){if(launched||isFinishing())return;launched=true;startActivity(new android.content.Intent(this,HomeActivity.class));finish();}
    @Override protected void onDestroy(){handler.removeCallbacksAndMessages(null);super.onDestroy();}
}
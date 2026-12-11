package com.shefo.homeos;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;
import android.renderscript.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;

public class UiSettingsActivity extends Activity {
    private static final int PICK_IMAGE=41;
    private static int BG=Color.rgb(8,12,11), PANEL=Color.rgb(19,25,22),
            GREEN=Color.rgb(174,255,75), WHITE=Color.rgb(239,245,239), MUTED=Color.rgb(139,151,142);
    private EditText city;
    private CheckBox blur, twelveHour, lightTheme;
    private SeekBar blurAmount;
    private int accent=GREEN;
    private android.content.SharedPreferences prefs;

    @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,WindowManager.LayoutParams.FLAG_FULLSCREEN);
        prefs=getSharedPreferences("shefo_ui_prefs",MODE_PRIVATE);accent=prefs.getInt("accent",GREEN);applyThemeColors();build();}
    private void applyThemeColors(){boolean light=prefs.getBoolean("light_theme",false);BG=light?Color.rgb(238,242,239):Color.rgb(8,12,11);PANEL=light?Color.WHITE:Color.rgb(19,25,22);WHITE=light?Color.rgb(24,35,28):Color.rgb(239,245,239);MUTED=light?Color.rgb(91,105,96):Color.rgb(139,151,142);}
    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    private GradientDrawable card(){GradientDrawable d=new GradientDrawable();d.setColor(PANEL);d.setCornerRadius(dp(16));d.setStroke(dp(1),Color.rgb(43,57,46));return d;}
    private TextView text(String s,int z,int c){TextView t=new TextView(this);t.setText(s);t.setTextSize(z);t.setTextColor(c);t.setGravity(Gravity.CENTER_VERTICAL);t.setIncludeFontPadding(false);return t;}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    private void build(){
        LinearLayout root=col();root.setPadding(dp(24),dp(16),dp(24),dp(16));root.setBackgroundColor(BG);
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);
        TextView back=text("‹",35,accent);back.setGravity(Gravity.CENTER);header.addView(back,new LinearLayout.LayoutParams(dp(44),dp(44)));back.setOnClickListener(v->finish());
        LinearLayout title=col();TextView h=text("Appearance",24,WHITE);h.setTypeface(Typeface.DEFAULT,Typeface.BOLD);title.addView(h);title.addView(text("SHEFO  /  DISPLAY SETTINGS",10,MUTED));header.addView(title);root.addView(header);
        LinearLayout wallpaper=col();wallpaper.setPadding(dp(15),dp(13),dp(15),dp(13));wallpaper.setBackground(card());LinearLayout.LayoutParams wp=new LinearLayout.LayoutParams(-1,-2);wp.topMargin=dp(16);root.addView(wallpaper,wp);
        TextView wh=text("Wallpaper",17,WHITE);wh.setTypeface(Typeface.DEFAULT,Typeface.BOLD);wallpaper.addView(wh);wallpaper.addView(text("Choose a local image or use an image URL. It is stored on the tablet.",11,MUTED));
        LinearLayout buttons=new LinearLayout(this);buttons.setOrientation(0);Button local=new Button(this);local.setText("Choose image");Button link=new Button(this);link.setText("Use image URL");buttons.addView(local,new LinearLayout.LayoutParams(0,dp(46),1));buttons.addView(link,new LinearLayout.LayoutParams(0,dp(46),1));wallpaper.addView(buttons);
        local.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("image/*");startActivityForResult(i,PICK_IMAGE);});
        link.setOnClickListener(v->urlDialog());
        blur=new CheckBox(this);blur.setText("Soft blur wallpaper (processed once, low GPU cost)");blur.setTextColor(WHITE);blur.setChecked(prefs.getBoolean("blur",true));wallpaper.addView(blur);TextView blurLabel=text("Blur strength",12,MUTED);blurLabel.setPadding(0,dp(7),0,0);wallpaper.addView(blurLabel);blurAmount=new SeekBar(this);blurAmount.setMax(24);blurAmount.setProgress(prefs.getInt("blur_radius",12));wallpaper.addView(blurAmount);
        LinearLayout display=col();display.setPadding(dp(15),dp(13),dp(15),dp(13));display.setBackground(card());LinearLayout.LayoutParams dp1=new LinearLayout.LayoutParams(-1,-2);dp1.topMargin=dp(12);root.addView(display,dp1);
        TextView dh=text("Display",17,WHITE);dh.setTypeface(Typeface.DEFAULT,Typeface.BOLD);display.addView(dh);
        twelveHour=new CheckBox(this);twelveHour.setText("12-hour clock with AM / PM");twelveHour.setTextColor(WHITE);twelveHour.setChecked(prefs.getBoolean("12h",true));display.addView(twelveHour);lightTheme=new CheckBox(this);lightTheme.setText("Use Light appearance (Dark Glass is default)");lightTheme.setTextColor(WHITE);lightTheme.setChecked(prefs.getBoolean("light_theme",false));display.addView(lightTheme);
        TextView accentTitle=text("Accent color",12,MUTED);accentTitle.setPadding(0,dp(7),0,dp(5));display.addView(accentTitle);
        LinearLayout colors=new LinearLayout(this);colors.setOrientation(0);display.addView(colors);
        addColor(colors,"Green",Color.rgb(174,255,75));addColor(colors,"Blue",Color.rgb(92,190,255));addColor(colors,"Amber",Color.rgb(255,190,80));
        LinearLayout weather=col();weather.setPadding(dp(15),dp(13),dp(15),dp(13));weather.setBackground(card());LinearLayout.LayoutParams wlp=new LinearLayout.LayoutParams(-1,-2);wlp.topMargin=dp(12);root.addView(weather,wlp);
        TextView wtitle=text("Weather widget",17,WHITE);wtitle.setTypeface(Typeface.DEFAULT,Typeface.BOLD);weather.addView(wtitle);
        weather.addView(text("Enter a city for the Home screen forecast.",11,MUTED));
        city=new EditText(this);city.setSingleLine(true);city.setTextColor(WHITE);city.setHintTextColor(MUTED);city.setHint("e.g. Giza, Egypt");city.setText(prefs.getString("weather_city",""));weather.addView(city);
        Button save=new Button(this);save.setText("Save appearance");LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,dp(48));sp.topMargin=dp(13);root.addView(save,sp);
        save.setOnClickListener(v->{prefs.edit().putBoolean("blur",blur.isChecked()).putBoolean("12h",twelveHour.isChecked()).putBoolean("light_theme",lightTheme.isChecked()).putInt("blur_radius",Math.max(1,blurAmount.getProgress())).putInt("accent",accent).putString("weather_city",city.getText().toString().trim()).apply();Toast.makeText(this,"Appearance saved. Return Home to apply.",Toast.LENGTH_SHORT).show();finish();});
        setContentView(root);
    }
    private void addColor(LinearLayout row,String name,int color){Button b=new Button(this);b.setText(name);b.setTextColor(color);row.addView(b,new LinearLayout.LayoutParams(0,dp(43),1));b.setOnClickListener(v->{accent=color;Toast.makeText(this,name+" selected",Toast.LENGTH_SHORT).show();});}
    private void urlDialog(){EditText input=new EditText(this);input.setSingleLine(true);input.setHint("https://example.com/wallpaper.jpg");new AlertDialog.Builder(this).setTitle("Wallpaper URL").setView(input).setNegativeButton("Cancel",null).setPositiveButton("Download",(d,w)->download(input.getText().toString().trim())).show();}
    private void download(String url){if(!url.startsWith("https://")&&!url.startsWith("http://")){Toast.makeText(this,"Enter a valid http(s) image URL",Toast.LENGTH_LONG).show();return;}Toast.makeText(this,"Downloading wallpaper…",Toast.LENGTH_SHORT).show();new Thread(()->{try{HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();c.setConnectTimeout(10000);c.setReadTimeout(15000);InputStream in=c.getInputStream();File file=new File(getFilesDir(),"shefo-wallpaper.jpg");copyAndProcess(in,file);in.close();c.disconnect();runOnUiThread(()->Toast.makeText(this,"Wallpaper saved",Toast.LENGTH_SHORT).show());}catch(Exception e){runOnUiThread(()->Toast.makeText(this,"Wallpaper download failed: "+e.getMessage(),Toast.LENGTH_LONG).show());}},"shefo-wallpaper-download").start();}
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){super.onActivityResult(requestCode,resultCode,data);if(requestCode==PICK_IMAGE&&resultCode==RESULT_OK&&data!=null){Uri uri=data.getData();new Thread(()->{try{InputStream in=getContentResolver().openInputStream(uri);File file=new File(getFilesDir(),"shefo-wallpaper.jpg");copyAndProcess(in,file);in.close();runOnUiThread(()->Toast.makeText(this,"Wallpaper saved",Toast.LENGTH_SHORT).show());}catch(Exception e){runOnUiThread(()->Toast.makeText(this,"Image import failed: "+e.getMessage(),Toast.LENGTH_LONG).show());}},"shefo-wallpaper-import").start();}}
    private void copyAndProcess(InputStream in,File out)throws Exception{
        Bitmap original=BitmapFactory.decodeStream(in);if(original==null)throw new IOException("Unsupported image");
        int w=original.getWidth(),h=original.getHeight();float scale=Math.min(1f,800f/Math.max(w,h));int nw=Math.max(1,(int)(w*scale)),nh=Math.max(1,(int)(h*scale));
        Bitmap small=Bitmap.createScaledBitmap(original,nw,nh,true);if(small!=original)original.recycle();
        Bitmap result=small;
        if(blur.isChecked()){RenderScript rs=RenderScript.create(this);Allocation input=Allocation.createFromBitmap(rs,small);Allocation output=Allocation.createTyped(rs,input.getType());ScriptIntrinsicBlur script=ScriptIntrinsicBlur.create(rs,Element.U8_4(rs));script.setRadius(Math.max(1f,Math.min(25f,prefs.getInt("blur_radius",12))));script.setInput(input);script.forEach(output);Bitmap blurred=Bitmap.createBitmap(nw,nh,Bitmap.Config.ARGB_8888);output.copyTo(blurred);input.destroy();output.destroy();script.destroy();rs.destroy();small.recycle();result=blurred;}
        FileOutputStream fos=new FileOutputStream(out);result.compress(Bitmap.CompressFormat.JPEG,82,fos);fos.flush();fos.close();result.recycle();
    }
}

package com.shefo.homeos;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.View;

public final class ShefoTheme {
    private ShefoTheme() {}

    // Palette: background, surface, elevated surface, text, muted text, accent.
    private static final int[][] P = {
        {0xFF07110D,0xD91B2A22,0xE626382C,0xFFF0F8F1,0xFFA3B8A9,0xFFB8F36B}, // Emerald
        {0xFF160910,0xE6261420,0xE83B1C2C,0xFFFFF1F5,0xFFD0A9B8,0xFFFF6688}, // Crimson
        {0xFFF5EEF1,0xF4FFFFFF,0xFFE9DCE4,0xFF321C27,0xFF8B7180,0xFF9B4268}, // Pearl
        {0xFF071522,0xE8172B3D,0xE8244055,0xFFEDF8FF,0xFFA2BDCF,0xFF58D5FF}, // Ocean
        {0xFFF4F0E7,0xF5FFFCF4,0xFFE9E0CF,0xFF332C20,0xFF8C806A,0xFFB88A32}, // Sand
        {0xFF100C1B,0xE81D1730,0xE82D2444,0xFFF5F0FF,0xFFB9ACD0,0xFFC2A5FF}, // Violet
        {0xFF101216,0xE824282E,0xEE30363E,0xFFF5F6F8,0xFFA6ADB8,0xFFB7C7E5}, // Apple dark
        {0xFF111820,0xE8212B36,0xEE2D3946,0xFFF1F5F8,0xFFAAB8C5,0xFF7DD3C7}, // Graphite
        {0xFFF1F2F6,0xF5FFFFFF,0xFFE4E7EF,0xFF20232B,0xFF737987,0xFF3478F6}, // Apple light
        {0xFFF0F5F1,0xF5FFFFFF,0xFFE1EBE3,0xFF203027,0xFF74877A,0xFF4D9B70}  // Nordic
    };

    private static final int[][] WALLPAPERS = {
        {0xFF07110D,0xFF10251B,0xFF244432}, // Emerald
        {0xFF160910,0xFF321322,0xFF61243B}, // Crimson
        {0xFFB78DA2,0xFFE9D6E0,0xFF8B7180}, // Pearl
        {0xFF071522,0xFF0B3853,0xFF17627B}, // Ocean
        {0xFFBBA77C,0xFFECE2CC,0xFF8B7654}, // Sand
        {0xFF100C1B,0xFF30234D,0xFF58427C}, // Violet
        {0xFF11151D,0xFF27313F,0xFF48566A}, // Apple dark
        {0xFF111820,0xFF253C4A,0xFF32665F}, // Graphite
        {0xFFB9C9E7,0xFFE7EBF5,0xFFB8C8D9}, // Apple light
        {0xFFB7D0BF,0xFFE6F0E7,0xFF9EB9A5}  // Nordic
    };

    private static final String[] N = {
        "Emerald Glass","Crimson Noir","Burgundy Pearl","Ocean Blue","Sand Gold",
        "Violet Night","Apple Home Dark","Graphite Studio","Apple Home Light","Nordic Daylight"
    };
    private static final boolean[] DARK = {true,true,false,true,false,true,true,true,false,false};
    private static final boolean[] APPLE = {false,false,false,false,false,false,true,false,true,false};

    public static int count() { return P.length; }
    public static int[] palette(int n) { if(n<0||n>=P.length)n=0; return P[n].clone(); }
    public static int[] colors(Context c) {
        SharedPreferences p=c.getSharedPreferences("shefo_ui_prefs",Context.MODE_PRIVATE);
        int old=p.getInt("theme",p.getBoolean("light_theme",false)?2:0);
        return palette(old);
    }
    public static String name(int n) { return n>=0&&n<N.length?N[n]:N[0]; }
    public static boolean isDark(int n) { return n>=0&&n<DARK.length&&DARK[n]; }
    public static boolean isApple(int n) { return n>=0&&n<APPLE.length&&APPLE[n]; }
    public static int radius(int n) { return isApple(n)?22:(n==7?12:(n==4||n==9?9:17)); }
    public static int cornerRadius(int n,int base) { if(isApple(n))return Math.max(base,22);if(n==7)return Math.max(7,base-5);if(n==4||n==9)return Math.max(8,base-3);return base+2; }
    public static int[] wallpaper(int n) { if(n<0||n>=WALLPAPERS.length)n=0;return WALLPAPERS[n].clone(); }

    public static void applyBackground(Context c, View view) {
        int theme=c.getSharedPreferences("shefo_ui_prefs",Context.MODE_PRIVATE).getInt("theme",0);
        int[] w=wallpaper(theme);
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,w);
        d.setGradientType(GradientDrawable.LINEAR_GRADIENT);
        view.setBackground(d);
    }

    public static int surfaceStroke(int n) {
        int[] p=palette(n);
        return Color.argb(isDark(n)?85:65,Color.red(p[5]),Color.green(p[5]),Color.blue(p[5]));
    }
}
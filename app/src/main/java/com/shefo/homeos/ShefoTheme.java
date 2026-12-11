package com.shefo.homeos;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.View;

public final class ShefoTheme {
    private ShefoTheme() {}

    // Palette: background, surface, elevated surface, text, muted text, accent.
    private static final int[][] P = {
        {0xFF07110D,0xD91B2A22,0xE626382C,0xFFF0F8F1,0xFFA3B8A9,0xFFB8F36B}, // Emerald
        {0xFF160910,0xE6261420,0xE83B1C2C,0xFFFFF1F5,0xFFD0A9B8,0xFFFF6688}, // Crimson
        {0xFFE9E1E5,0xF0E4DCE2,0xFFD9CBD4,0xFF382B34,0xFF796A75,0xFF98536F}, // Pearl
        {0xFF071522,0xE8172B3D,0xE8244055,0xFFEDF8FF,0xFFA2BDCF,0xFF58D5FF}, // Ocean
        {0xFFE9E1D3,0xF0E7DECE,0xFFD9CDB9,0xFF3B3328,0xFF796E5E,0xFFA17A3D}, // Sand
        {0xFF100C1B,0xE81D1730,0xE82D2444,0xFFF5F0FF,0xFFB9ACD0,0xFFC2A5FF}, // Violet
        {0xFF101216,0xE824282E,0xEE30363E,0xFFF5F6F8,0xFFA6ADB8,0xFFB7C7E5}, // Apple dark
        {0xFF111820,0xE8212B36,0xEE2D3946,0xFFF1F5F8,0xFFAAB8C5,0xFF7DD3C7}, // Graphite
        {0xFFE6E8ED,0xF0E6E8ED,0xFFD5D9E2,0xFF252A33,0xFF6D7480,0xFF4778C7}, // Apple light
        {0xFFE5EBE5,0xF0E2E9E2,0xFFD2DED3,0xFF29372E,0xFF6E7D72,0xFF4D8965}  // Nordic
    };

    private static final int[][] WALLPAPERS = {
        {0xFF07110D,0xFF10251B,0xFF244432}, // Emerald
        {0xFF160910,0xFF321322,0xFF61243B}, // Crimson
        {0xFF9C7489,0xFFDCCBD4,0xFF87717E}, // Pearl
        {0xFF071522,0xFF0B3853,0xFF17627B}, // Ocean
        {0xFF9E8A68,0xFFE4D9C4,0xFF7D705A}, // Sand
        {0xFF100C1B,0xFF30234D,0xFF58427C}, // Violet
        {0xFF11151D,0xFF27313F,0xFF48566A}, // Apple dark
        {0xFF111820,0xFF253C4A,0xFF32665F}, // Graphite
        {0xFF899BB8,0xFFD7DCE7,0xFF8C9AAF}, // Apple light
        {0xFF829E8A,0xFFD6E2D8,0xFF849A8A}  // Nordic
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

    private static int tint(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    private static GradientDrawable glow(int color, int alpha, float centerX, float centerY, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        d.setGradientCenter(centerX, centerY);
        d.setGradientRadius(radius);
        d.setColors(new int[] { tint(color, alpha), Color.TRANSPARENT });
        return d;
    }

    public static void applyBackground(Context c, View view) {
        int selected = c.getSharedPreferences("shefo_ui_prefs", Context.MODE_PRIVATE).getInt("theme", 0);
        if (selected < 0 || selected >= P.length) selected = 0;

        // A layered, theme-specific wallpaper. The base gradient keeps the palette,
        // while two soft radial glows add depth without obscuring the dashboard.
        int[] colors = wallpaper(selected);
        int accent = P[selected][5];
        int secondary = P[selected][4];
        GradientDrawable base = new GradientDrawable(GradientDrawable.Orientation.TL_BR, colors);
        base.setGradientType(GradientDrawable.LINEAR_GRADIENT);

        boolean dark = isDark(selected);
        int glowAlpha = dark ? 72 : 42;
        int softAlpha = dark ? 38 : 24;
        LayerDrawable wallpaper = new LayerDrawable(new android.graphics.drawable.Drawable[] {
            base,
            glow(accent, glowAlpha, 0.88f, 0.12f, 620f),
            glow(secondary, softAlpha, 0.12f, 0.92f, 760f)
        });
        view.setBackground(wallpaper);
    }

    public static int surfaceStroke(int n) {
        int[] p=palette(n);
        return Color.argb(isDark(n)?85:65,Color.red(p[5]),Color.green(p[5]),Color.blue(p[5]));
    }
}
package com.shefo.homeos;
import android.content.Context;
import android.content.SharedPreferences;
public final class ShefoTheme {
 private ShefoTheme(){}
 private static final int[][] P={
 {0xFF080C0B,0xE8131916,0xE818201B,0xFFEFF5EF,0xFF8B978E,0xFFAEFF4B},
 {0xFF10090D,0xE8211219,0xE8311722,0xFFFFF1F4,0xFFC3A7B1,0xFFFF526F},
 {0xFFF5EEF1,0xF2FFFFFF,0xFFEADDE3,0xFF321C27,0xFF8B7180,0xFF8B2347},
 {0xFF07111B,0xE8101F2D,0xE8172B3C,0xFFEDF7FF,0xFF9AB1C3,0xFF55C7FF},
 {0xFFF4F0E7,0xF2FFFDF7,0xFFEAE1CF,0xFF332C20,0xFF8C806A,0xFFB88A32},
 {0xFF100C1B,0xE81D1730,0xE82A2140,0xFFF5F0FF,0xFFB1A5C9,0xFFB89AFF}
 };
 public static int[] palette(int n){if(n<0||n>=P.length)n=0;return P[n].clone();}
 public static int[] colors(Context c){SharedPreferences p=c.getSharedPreferences("shefo_ui_prefs",Context.MODE_PRIVATE);return palette(p.getInt("theme",p.getBoolean("light_theme",false)?2:0));}
 public static String name(int n){String[] a={"Emerald Glass","Crimson Noir","Burgundy Pearl","Ocean Blue","Sand Gold","Violet Night"};return n>=0&&n<a.length?a[n]:a[0];}
}
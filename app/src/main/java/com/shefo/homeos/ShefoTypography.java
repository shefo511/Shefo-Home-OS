package com.shefo.homeos;

import android.content.Context;
import android.graphics.Typeface;

/** Bundled Noto Sans Arabic typography, with an Android sans-serif fallback. */
public final class ShefoTypography {
    private static final Object LOCK = new Object();
    private static Typeface regularFace;
    private static Typeface boldFace;

    private ShefoTypography() {}

    public static Typeface get(Context context, int style) {
        boolean useBold = (style & Typeface.BOLD) != 0;
        Typeface base = load(context.getApplicationContext(), useBold);
        if (base == null) return Typeface.create("sans-serif", style);
        int resolvedStyle = useBold ? Typeface.BOLD : Typeface.NORMAL;
        if ((style & Typeface.ITALIC) != 0) resolvedStyle |= Typeface.ITALIC;
        if (resolvedStyle == Typeface.NORMAL) return base;
        return Typeface.create(base, resolvedStyle);
    }

    private static Typeface load(Context context, boolean useBold) {
        synchronized (LOCK) {
            try {
                if (useBold) {
                    if (boldFace == null) {
                        boldFace = Typeface.createFromAsset(context.getAssets(),
                                "fonts/NotoSansArabic-Bold.ttf");
                    }
                    return boldFace;
                }
                if (regularFace == null) {
                    regularFace = Typeface.createFromAsset(context.getAssets(),
                            "fonts/NotoSansArabic-Regular.ttf");
                }
                return regularFace;
            } catch (RuntimeException error) {
                return null;
            }
        }
    }
}

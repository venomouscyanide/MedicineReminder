package com.medcheck.app;

import android.app.Activity;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.WindowInsets;
import android.widget.*;

/** Small helpers for building screens in code. */
final class Ui {
    static int BG, INK, MUTED, ACCENT, GREEN, AMBER, RED, GREY;
    static { palette(false); }

    static void palette(boolean dark) {
        BG = dark ? 0xFF121212 : 0xFFFFFFFF;
        INK = dark ? 0xFFE8EAED : 0xFF1B1F24;
        MUTED = dark ? 0xFF9AA0A6 : 0xFF6B7280;
        ACCENT = dark ? 0xFF8AB4F8 : 0xFF1D4ED8;
        GREEN = dark ? 0xFF1E4D2B : 0xFFC7EFD0;
        AMBER = dark ? 0xFF5C4300 : 0xFFFDE7B0;
        RED = dark ? 0xFF5F2120 : 0xFFFAD1CF;
        GREY = dark ? 0xFF26282C : 0xFFEDEFF2;
    }

    /** Call before super.onCreate so that buttons, checkboxes and dialogs match too. */
    static void applyTheme(Activity a, boolean dark) {
        palette(dark);
        a.setTheme(dark ? R.style.AppThemeDark : R.style.AppTheme);
    }

    static int dp(Context c, int v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static TextView text(Context c, CharSequence s, int sp, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    static GradientDrawable box(Context c, int fill, int stroke, int strokeDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(c, 10));
        if (strokeDp > 0) d.setStroke(dp(c, strokeDp), stroke);
        return d;
    }

    static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static LinearLayout.LayoutParams weighted() { return new LinearLayout.LayoutParams(0, -2, 1); }

    /** Puts content in a scroll view that stays clear of the status bar, camera and keyboard. */
    static ScrollView show(Activity a, View content) {
        ScrollView scroll = new ScrollView(a);
        scroll.setBackgroundColor(BG);
        int pad = dp(a, 14);
        content.setPadding(pad, pad, pad, pad);
        scroll.addView(content);
        scroll.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @SuppressWarnings("deprecation")
            public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
                v.setPadding(in.getSystemWindowInsetLeft(), in.getSystemWindowInsetTop(),
                        in.getSystemWindowInsetRight(), in.getSystemWindowInsetBottom());
                return in.consumeSystemWindowInsets();
            }
        });
        a.setContentView(scroll);
        return scroll;
    }
}

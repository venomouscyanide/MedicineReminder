package com.medcheck.app;

import android.app.Activity;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.WindowInsets;
import android.widget.*;

/** Small helpers for building screens in code. */
final class Ui {
    static final int INK = 0xFF1B1F24, MUTED = 0xFF6B7280, ACCENT = 0xFF1D4ED8;
    static final int GREEN = 0xFFC7EFD0, AMBER = 0xFFFDE7B0, RED = 0xFFFAD1CF, GREY = 0xFFEDEFF2;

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
        scroll.setBackgroundColor(0xFFFFFFFF);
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

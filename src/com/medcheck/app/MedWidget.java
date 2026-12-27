package com.medcheck.app;

import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.content.res.Configuration;
import android.os.Bundle;
import android.util.TypedValue;
import android.widget.RemoteViews;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Home / cover screen widget: today's status. Tapping opens the calendar on today. */
public class MedWidget extends AppWidgetProvider {
    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        refresh(c);
        Reminders.scheduleAll(c);
    }

    @Override public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, Bundle options) {
        refresh(c);   // resized: refit the text
    }

    static void refresh(Context c) {
        AppWidgetManager manager = AppWidgetManager.getInstance(c);
        int[] ids = manager.getAppWidgetIds(new ComponentName(c, MedWidget.class));
        if (ids.length == 0) return;

        Tracker t = Store.load(c);
        int today = Tracker.today();
        List<Tracker.Med> meds = t.medsOn(today);
        int done = t.takenCount(today);

        StringBuilder lines = new StringBuilder();
        int longest = 0;
        for (Tracker.Med med : meds) {
            if (lines.length() > 0) lines.append('\n');
            lines.append(t.isTaken(today, med.id) ? "\u2713  " : "\u2717  ").append(med.name);
            longest = Math.max(longest, med.name.length() + 3);
        }
        boolean all = t.complete(today);

        String date = new SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(new Date());
        String status = all ? "All taken" : done + " of " + meds.size() + " taken";
        int background = t.dark
                ? (all ? R.drawable.widget_done_dark : done > 0 ? R.drawable.widget_partial_dark : R.drawable.widget_none_dark)
                : (all ? R.drawable.widget_done : done > 0 ? R.drawable.widget_partial : R.drawable.widget_none);
        int ink = t.dark ? 0xFFF3F4F6 : 0xFF111827;
        boolean landscape = c.getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;

        // Each widget can be a different size, so each gets its own text size.
        for (int id : ids) {
            Bundle o = manager.getAppWidgetOptions(id);
            int width = o.getInt(landscape ? AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH
                    : AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH);
            int height = o.getInt(landscape ? AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT
                    : AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT);
            float size = Tracker.widgetTextSize(width > 0 ? width : 180, height > 0 ? height : 110,
                    meds.size(), longest);

            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
            v.setTextViewText(R.id.widget_date, date);
            v.setTextViewText(R.id.widget_status, status);
            v.setTextViewText(R.id.widget_meds, lines);
            v.setTextViewTextSize(R.id.widget_date, TypedValue.COMPLEX_UNIT_DIP, size * 0.8f);
            v.setTextViewTextSize(R.id.widget_status, TypedValue.COMPLEX_UNIT_DIP, size * 1.15f);
            v.setTextViewTextSize(R.id.widget_meds, TypedValue.COMPLEX_UNIT_DIP, size);
            v.setTextColor(R.id.widget_date, ink);
            v.setTextColor(R.id.widget_status, ink);
            v.setTextColor(R.id.widget_meds, ink);
            v.setInt(R.id.widget_root, "setBackgroundResource", background);
            v.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(c, 2, MainActivity.todayIntent(c),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
            manager.updateAppWidget(id, v);
        }
    }
}

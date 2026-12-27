package com.medcheck.app;

import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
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

    static void refresh(Context c) {
        AppWidgetManager manager = AppWidgetManager.getInstance(c);
        int[] ids = manager.getAppWidgetIds(new ComponentName(c, MedWidget.class));
        if (ids.length == 0) return;

        Tracker t = Store.load(c);
        int today = Tracker.today();
        List<Tracker.Med> meds = t.medsOn(today);
        int done = t.takenCount(today);

        StringBuilder lines = new StringBuilder();
        for (Tracker.Med med : meds) {
            if (lines.length() > 0) lines.append('\n');
            lines.append(t.isTaken(today, med.id) ? "\u2713  " : "\u2717  ").append(med.name);
        }
        boolean all = t.complete(today);

        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        v.setTextViewText(R.id.widget_date, new SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(new Date()));
        v.setTextViewText(R.id.widget_status, all ? "All taken" : done + " of " + meds.size() + " taken");
        v.setTextViewText(R.id.widget_meds, lines);
        v.setInt(R.id.widget_root, "setBackgroundResource",
                all ? R.drawable.widget_done : done > 0 ? R.drawable.widget_partial : R.drawable.widget_none);
        v.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(c, 2, MainActivity.todayIntent(c),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        manager.updateAppWidget(ids, v);
    }
}

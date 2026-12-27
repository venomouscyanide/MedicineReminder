package com.medcheck.app;

import android.content.Context;

/** Local-only storage in the app's private preferences. */
final class Store {
    static Tracker load(Context c) {
        return Tracker.parse(c.getSharedPreferences("data", Context.MODE_PRIVATE).getString("state", null));
    }

    /** Saves, then brings the widget and notification up to date. */
    static void save(Context c, Tracker t) {
        c.getSharedPreferences("data", Context.MODE_PRIVATE).edit().putString("state", t.serialize()).commit();
        MedWidget.refresh(c);
        if (t.complete(Tracker.today())) Reminders.cancelNotification(c);
    }
}

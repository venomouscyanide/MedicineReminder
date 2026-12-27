package com.medcheck.app;

import android.app.*;
import android.content.*;
import android.os.Build;
import java.util.TimeZone;

/**
 * Daily reminder and midnight widget refresh.
 * Notification channels (API 26) are reached by reflection because the build uses an API 23 android.jar.
 * In Android Studio these can be replaced with direct calls.
 */
final class Reminders {
    static final String ACTION_REMIND = "com.medcheck.app.REMIND";
    static final String ACTION_MIDNIGHT = "com.medcheck.app.MIDNIGHT";
    private static final String CHANNEL = "reminder";
    private static final int NOTIFICATION_ID = 1;

    static void scheduleAll(Context c) {
        Tracker t = Store.load(c);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        long now = System.currentTimeMillis();

        PendingIntent remind = broadcast(c, ACTION_REMIND);
        am.cancel(remind);
        if (t.reminderOn) {
            set(am, AlarmManager.RTC_WAKEUP, Tracker.nextTimeOfDay(now, t.reminderMinutes, TimeZone.getDefault()), remind);
        }
        set(am, AlarmManager.RTC, Tracker.nextTimeOfDay(now, 0, TimeZone.getDefault()), broadcast(c, ACTION_MIDNIGHT));
    }

    private static void set(AlarmManager am, int type, long at, PendingIntent pi) {
        try {
            am.setExactAndAllowWhileIdle(type, at, pi);
        } catch (SecurityException e) {   // exact alarms refused: still remind, roughly on time
            am.setAndAllowWhileIdle(type, at, pi);
        }
    }

    private static PendingIntent broadcast(Context c, String action) {
        Intent i = new Intent(c, AlarmReceiver.class).setAction(action);
        return PendingIntent.getBroadcast(c, 0, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void createChannel(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        try {
            Class<?> cls = Class.forName("android.app.NotificationChannel");
            Object channel = cls.getConstructor(String.class, CharSequence.class, int.class)
                    .newInstance(CHANNEL, "Medicine reminder", 4 /* IMPORTANCE_HIGH */);
            NotificationManager.class.getMethod("createNotificationChannel", cls)
                    .invoke(c.getSystemService(Context.NOTIFICATION_SERVICE), channel);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** Posts the reminder, unless everything for today is already ticked. */
    static void notifyIfNeeded(Context c) {
        Tracker t = Store.load(c);
        int today = Tracker.today();
        if (!t.reminderOn || t.complete(today)) return;
        StringBuilder missing = new StringBuilder();
        for (Tracker.Med m : t.medsOn(today)) {
            if (t.isTaken(today, m.id)) continue;
            if (missing.length() > 0) missing.append(", ");
            missing.append(m.name);
        }
        if (missing.length() == 0) return;

        createChannel(c);
        PendingIntent open = PendingIntent.getActivity(c, 1, MainActivity.todayIntent(c),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = new Notification.Builder(c)
                .setSmallIcon(R.drawable.ic_notify)
                .setContentTitle("Time for your medicine")
                .setContentText("Not ticked yet: " + missing)
                .setContentIntent(open)
                .setPriority(Notification.PRIORITY_HIGH)
                .setDefaults(Notification.DEFAULT_ALL)
                .setAutoCancel(true);
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                Notification.Builder.class.getMethod("setChannelId", String.class).invoke(b, CHANNEL);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }
        ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).notify(NOTIFICATION_ID, b.build());
    }

    static void cancelNotification(Context c) {
        ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(NOTIFICATION_ID);
    }
}

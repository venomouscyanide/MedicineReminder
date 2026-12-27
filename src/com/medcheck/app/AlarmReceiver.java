package com.medcheck.app;

import android.content.*;
import java.util.Calendar;
import java.util.GregorianCalendar;

/** Alarms, plus the events after which alarms must be set again (reboot, update, clock change). */
public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        String action = i.getAction();
        if (Reminders.ACTION_REMIND.equals(action)) {
            Reminders.notifyIfNeeded(c);
        } else if (Intent.ACTION_BOOT_COMPLETED.equals(action)) {
            // The phone may have been off at reminder time.
            Calendar now = new GregorianCalendar();
            int minutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
            if (minutes >= Store.load(c).reminderMinutes) Reminders.notifyIfNeeded(c);
        } else if (Reminders.ACTION_MIDNIGHT.equals(action)) {
            Reminders.cancelNotification(c);
        }
        MedWidget.refresh(c);
        Reminders.scheduleAll(c);
    }
}

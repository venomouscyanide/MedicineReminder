package com.medcheck.app;

import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

/** The calendar. Stacked when folded, side by side when unfolded. */
public class MainActivity extends Activity {
    private static final String EXTRA_TODAY = "today";
    private Tracker tracker;
    private int selected, shownToday, month;   // month = year * 12 + zero-based month
    private boolean resetToToday;
    private boolean dark;
    private BroadcastReceiver clock;
    private ScrollView screen;

    static Intent todayIntent(Context c) {
        return new Intent(c, MainActivity.class).putExtra(EXTRA_TODAY, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    }

    @Override protected void onCreate(Bundle saved) {
        dark = Store.load(this).dark;
        Ui.applyTheme(this, dark);
        super.onCreate(saved);
        selectToday();
        if (saved != null) {   // folding or unfolding recreates the screen: keep the chosen day
            selected = saved.getInt("selected", selected);
            month = saved.getInt("month", month);
        }
        Reminders.createChannel(this);
        if (saved == null && Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[] {"android.permission.POST_NOTIFICATIONS"}, 1);
        }
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("selected", selected);
        out.putInt("month", month);
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent.getBooleanExtra(EXTRA_TODAY, false)) selectToday();
    }

    @Override protected void onStart() {
        super.onStart();
        if (resetToToday) selectToday();
        resetToToday = false;
    }

    @Override protected void onStop() {
        super.onStop();
        // Every fresh visit starts on today; a fold/unfold does not count as leaving.
        resetToToday = !isChangingConfigurations();
    }

    @Override protected void onResume() {
        super.onResume();
        clock = new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) { reload(); }
        };
        IntentFilter f = new IntentFilter(Intent.ACTION_DATE_CHANGED);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        registerReceiver(clock, f);
        Reminders.scheduleAll(this);
        MedWidget.refresh(this);
        if (Store.load(this).dark != dark) {
            recreate();   // theme changed in settings
            return;
        }
        reload();
    }

    @Override protected void onPause() {
        super.onPause();
        unregisterReceiver(clock);
    }

    private void selectToday() {
        selected = shownToday = Tracker.today();
        month = monthOf(selected);
    }

    private static int monthOf(int day) { return day / 10000 * 12 + day / 100 % 100 - 1; }

    private void reload() {
        if (Tracker.today() != shownToday) {   // the date rolled over while open
            if (selected == shownToday) selectToday();
            shownToday = Tracker.today();
        }
        tracker = Store.load(this);
        render();
    }

    private void render() {
        boolean wide = getResources().getConfiguration().screenWidthDp >= 600;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        if (wide) {
            root.addView(calendar(), new LinearLayout.LayoutParams(0, -2, 3));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 2);
            p.leftMargin = Ui.dp(this, 18);
            root.addView(details(), p);
        } else {
            root.addView(calendar(), new LinearLayout.LayoutParams(-1, -2));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
            p.topMargin = Ui.dp(this, 12);
            root.addView(details(), p);
        }
        if (screen == null) {
            screen = Ui.show(this, root);
        } else {
            int pad = Ui.dp(this, 14);
            root.setPadding(pad, pad, pad, pad);
            screen.removeAllViews();
            screen.addView(root);
        }
    }

    private Button button(String label, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setOnClickListener(l);
        return b;
    }

    private View calendar() {
        LinearLayout col = Ui.column(this);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(button("\u25C0", new View.OnClickListener() {
            public void onClick(View v) { month--; render(); }
        }), new LinearLayout.LayoutParams(Ui.dp(this, 56), -2));
        Calendar first = new GregorianCalendar(month / 12, month % 12, 1);
        TextView title = Ui.text(this, new SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(first.getTime()), 20, Ui.INK);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(title, Ui.weighted());
        header.addView(button("\u25B6", new View.OnClickListener() {
            public void onClick(View v) { month++; render(); }
        }), new LinearLayout.LayoutParams(Ui.dp(this, 56), -2));
        col.addView(header);

        LinearLayout names = new LinearLayout(this);
        for (String d : new String[] {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"}) {
            TextView t = Ui.text(this, d, 12, Ui.MUTED);
            t.setGravity(Gravity.CENTER);
            names.addView(t, Ui.weighted());
        }
        col.addView(names);

        int blanks = first.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY;
        int length = first.getActualMaximum(Calendar.DAY_OF_MONTH);
        for (int week = 0; week < 6; week++) {
            LinearLayout row = new LinearLayout(this);
            for (int weekday = 0; weekday < 7; weekday++) {
                int number = week * 7 + weekday - blanks + 1;
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, Ui.dp(this, 56), 1);
                p.setMargins(Ui.dp(this, 2), Ui.dp(this, 2), Ui.dp(this, 2), Ui.dp(this, 2));
                row.addView(number >= 1 && number <= length
                        ? cell(month / 12 * 10000 + (month % 12 + 1) * 100 + number) : new View(this), p);
            }
            col.addView(row);
        }
        return col;
    }

    private View cell(final int day) {
        int total = tracker.medsOn(day).size();
        int done = tracker.takenCount(day);
        String mark = done == 0 ? " " : done == total ? "\u2713" : done + "/" + total;
        int fill = done == 0 ? Ui.GREY : done == total ? Ui.GREEN : Ui.AMBER;

        TextView t = Ui.text(this, (day % 100) + "\n" + mark, 15, Ui.INK);
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        boolean isSelected = day == selected;
        t.setBackground(Ui.box(this, fill, Ui.ACCENT, isSelected ? 3 : 0));
        if (isSelected) t.setTypeface(Typeface.DEFAULT_BOLD);
        if (day == shownToday) t.setTextColor(Ui.ACCENT);
        t.setContentDescription(day % 100 + (day == shownToday ? ", today, " : ", ") + done + " of " + total + " taken");
        t.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { selected = day; render(); }
        });
        return t;
    }

    private View details() {
        LinearLayout col = Ui.column(this);
        final int day = selected;
        List<Tracker.Med> meds = tracker.medsOn(day);
        int done = tracker.takenCount(day);
        boolean future = day > shownToday;

        String date = new SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Tracker.calendarFor(day).getTime());
        String status;
        int fill;
        if (future) { status = "Upcoming"; fill = Ui.GREY; }
        else if (meds.isEmpty()) { status = "No medicines on this day"; fill = Ui.GREY; }
        else if (done == meds.size()) { status = "\u2713 All taken"; fill = Ui.GREEN; }
        else if (done > 0) { status = done + " of " + meds.size() + " taken"; fill = Ui.AMBER; }
        else { status = day == shownToday ? "Not taken yet" : "Not ticked"; fill = Ui.RED; }

        TextView banner = Ui.text(this, (day == shownToday ? "Today \u00B7 " : "") + date + "\n" + status, 20, Ui.INK);
        banner.setGravity(Gravity.CENTER);
        banner.setTypeface(Typeface.DEFAULT_BOLD);
        banner.setPadding(Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14));
        banner.setBackground(Ui.box(this, fill, 0, 0));
        col.addView(banner);

        for (final Tracker.Med med : meds) {
            CheckBox box = new CheckBox(this);
            box.setText(med.name);
            box.setTextSize(19);
            box.setTextColor(Ui.INK);
            box.setMinHeight(Ui.dp(this, 56));
            box.setChecked(tracker.isTaken(day, med.id));
            box.setEnabled(!future);
            box.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                public void onCheckedChanged(CompoundButton b, boolean checked) {
                    tracker = Store.load(MainActivity.this);
                    tracker.setTaken(day, med.id, checked);
                    Store.save(MainActivity.this, tracker);
                    render();
                }
            });
            col.addView(box, new LinearLayout.LayoutParams(-1, -2));
        }

        if (day != shownToday) col.addView(button("Go to today", new View.OnClickListener() {
            public void onClick(View v) { selectToday(); render(); }
        }));
        col.addView(button("Medicines and reminder", new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(MainActivity.this, SettingsActivity.class)); }
        }));
        return col;
    }
}

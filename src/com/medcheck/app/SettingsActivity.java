package com.medcheck.app;

import android.app.Activity;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.*;
import java.util.*;

/** Add, remove and rename medicines; set the reminder time. Nothing changes until Save. */
public class SettingsActivity extends Activity {
    private static final class Row {
        int id;            // 0 = not saved yet
        EditText name;
    }

    private final List<Row> rows = new ArrayList<Row>();
    private final List<Integer> removed = new ArrayList<Integer>();
    private LinearLayout list;
    private int minutes;
    private Button timeButton;
    private Switch reminderSwitch;
    private RadioButton darkButton;

    @Override protected void onCreate(Bundle saved) {
        Tracker t = Store.load(this);
        Ui.applyTheme(this, t.dark);
        super.onCreate(saved);
        minutes = saved != null ? saved.getInt("minutes") : t.reminderMinutes;

        LinearLayout root = Ui.column(this);
        root.addView(heading("Daily medicines"));
        list = Ui.column(this);
        root.addView(list);
        for (Tracker.Med m : t.medsOn(Tracker.today())) addRow(m.id, m.name);

        Button add = button("+ Add medicine");
        add.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { addRow(0, ""); rows.get(rows.size() - 1).name.requestFocus(); }
        });
        root.addView(add);

        root.addView(heading("Reminder"));
        reminderSwitch = new Switch(this);
        reminderSwitch.setText("Remind me every day if not ticked");
        reminderSwitch.setTextSize(17);
        reminderSwitch.setChecked(t.reminderOn);
        root.addView(reminderSwitch);

        timeButton = button("");
        showTime();
        timeButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                new TimePickerDialog(SettingsActivity.this, new TimePickerDialog.OnTimeSetListener() {
                    public void onTimeSet(TimePicker p, int h, int m) { minutes = h * 60 + m; showTime(); }
                }, minutes / 60, minutes % 60, DateFormat.is24HourFormat(SettingsActivity.this)).show();
            }
        });
        root.addView(timeButton);

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            Button allow = button("Notifications are off. Tap to allow them");
            allow.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    startActivity(new Intent("android.settings.APPLICATION_DETAILS_SETTINGS",
                            Uri.parse("package:" + getPackageName())));
                }
            });
            root.addView(allow);
        }

        root.addView(heading("Theme"));
        RadioGroup themes = new RadioGroup(this);
        themes.setOrientation(LinearLayout.HORIZONTAL);
        RadioButton light = themeButton("Light");
        darkButton = themeButton("Dark");
        themes.addView(light);
        themes.addView(darkButton);
        themes.check(t.dark ? darkButton.getId() : light.getId());
        root.addView(themes);

        Button save = button("Save");
        save.setTextSize(19);
        save.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { save(); }
        });
        root.addView(save);
        Ui.show(this, root);
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("minutes", minutes);
    }

    private RadioButton themeButton(String label) {
        RadioButton b = new RadioButton(this);
        b.setId(View.generateViewId());
        b.setText(label);
        b.setTextSize(17);
        b.setPadding(0, 0, Ui.dp(this, 28), 0);
        return b;
    }

    private TextView heading(String s) {
        TextView t = Ui.text(this, s, 20, Ui.INK);
        t.setPadding(0, Ui.dp(this, 16), 0, Ui.dp(this, 8));
        return t;
    }

    private Button button(String s) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        return b;
    }

    private void showTime() {
        Calendar c = new GregorianCalendar(2000, 0, 1, minutes / 60, minutes % 60);
        timeButton.setText("Reminder time: " + DateFormat.getTimeFormat(this).format(c.getTime()));
    }

    private void addRow(int id, String name) {
        final Row row = new Row();
        row.id = id;
        row.name = new EditText(this);
        row.name.setText(name);
        row.name.setHint("Medicine name");
        row.name.setSingleLine(true);
        row.name.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);

        final LinearLayout line = new LinearLayout(this);
        line.addView(row.name, Ui.weighted());
        Button remove = button("Remove");
        remove.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (rows.size() == 1) { toast("Keep at least one medicine"); return; }
                rows.remove(row);
                if (row.id != 0) removed.add(row.id);
                list.removeView(line);
            }
        });
        line.addView(remove);
        rows.add(row);
        list.addView(line);
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    private void save() {
        for (Row r : rows) {
            if (r.name.getText().toString().trim().length() == 0) { toast("Every medicine needs a name"); return; }
        }
        Tracker t = Store.load(this);
        int today = Tracker.today();
        for (int id : removed) t.removeMed(id, today);
        for (Row r : rows) {
            String name = r.name.getText().toString();
            if (r.id == 0) t.addMed(name, today); else t.rename(r.id, name);
        }
        t.reminderMinutes = minutes;
        t.reminderOn = reminderSwitch.isChecked();
        t.dark = darkButton.isChecked();
        Store.save(this, t);
        Reminders.scheduleAll(this);
        finish();
    }
}

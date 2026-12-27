package com.medcheck.app;

import java.util.*;

/** All app data and date logic. No Android imports, so it can be tested on a PC. Days are yyyymmdd ints. */
public class Tracker {
    public static final int DEFAULT_REMINDER = 16 * 60;   // 4:00 PM

    public static class Med {
        public final int id;
        public String name;
        public final int from;   // first day it applies (0 = always)
        public int until;        // first day it no longer applies (MAX = still active)
        Med(int id, String name, int from, int until) {
            this.id = id; this.name = name; this.from = from; this.until = until;
        }
    }

    private final List<Med> meds = new ArrayList<Med>();
    private final Map<Integer, Set<Integer>> taken = new TreeMap<Integer, Set<Integer>>();
    public int reminderMinutes = DEFAULT_REMINDER;
    public boolean reminderOn = true;
    public boolean dark = false;

    public static Tracker createDefault() {
        Tracker t = new Tracker();
        t.meds.add(new Med(1, "Medicine A", 0, Integer.MAX_VALUE));
        t.meds.add(new Med(2, "Medicine B", 0, Integer.MAX_VALUE));
        return t;
    }

    /** Medicines that applied on the given day. */
    public List<Med> medsOn(int day) {
        List<Med> out = new ArrayList<Med>();
        for (Med m : meds) if (day >= m.from && day < m.until) out.add(m);
        return out;
    }

    public boolean isTaken(int day, int id) {
        Set<Integer> s = taken.get(day);
        return s != null && s.contains(id);
    }

    public void setTaken(int day, int id, boolean value) {
        Set<Integer> s = taken.get(day);
        if (s == null) { s = new TreeSet<Integer>(); taken.put(day, s); }
        if (value) s.add(id); else s.remove(id);
        if (s.isEmpty()) taken.remove(day);
    }

    public int takenCount(int day) {
        int n = 0;
        for (Med m : medsOn(day)) if (isTaken(day, m.id)) n++;
        return n;
    }

    public boolean complete(int day) {
        int total = medsOn(day).size();
        return total > 0 && takenCount(day) == total;
    }

    /** New medicines start today, so earlier days are not marked as missed. */
    public void addMed(String name, int today) {
        int id = 1;
        for (Med m : meds) id = Math.max(id, m.id + 1);
        meds.add(new Med(id, clean(name), today, Integer.MAX_VALUE));
    }

    /** Removing keeps the history of earlier days. */
    public void removeMed(int id, int today) {
        for (Iterator<Med> it = meds.iterator(); it.hasNext(); ) {
            Med m = it.next();
            if (m.id != id) continue;
            m.until = today;
            if (m.until <= m.from) it.remove();
        }
    }

    public void rename(int id, String name) {
        for (Med m : meds) if (m.id == id) m.name = clean(name);
    }

    private static String clean(String s) {
        return s.replace('\n', ' ').replace('\t', ' ').trim();
    }

    public String serialize() {
        StringBuilder b = new StringBuilder();
        b.append("R\t").append(reminderMinutes).append('\t').append(reminderOn ? 1 : 0).append('\n');
        b.append("T\t").append(dark ? 1 : 0).append('\n');
        for (Med m : meds)
            b.append("M\t").append(m.id).append('\t').append(m.from).append('\t').append(m.until)
             .append('\t').append(m.name).append('\n');
        for (Map.Entry<Integer, Set<Integer>> e : taken.entrySet()) {
            b.append("D\t").append(e.getKey());
            for (int id : e.getValue()) b.append('\t').append(id);
            b.append('\n');
        }
        return b.toString();
    }

    public static Tracker parse(String text) {
        if (text == null) return createDefault();
        Tracker t = new Tracker();
        for (String line : text.split("\n")) {
            String[] f = line.split("\t", -1);
            if (f[0].equals("R")) {
                t.reminderMinutes = Integer.parseInt(f[1]);
                t.reminderOn = f[2].equals("1");
            } else if (f[0].equals("T")) {
                t.dark = f[1].equals("1");
            } else if (f[0].equals("M")) {
                t.meds.add(new Med(Integer.parseInt(f[1]), f[4], Integer.parseInt(f[2]), Integer.parseInt(f[3])));
            } else if (f[0].equals("D")) {
                for (int i = 2; i < f.length; i++) t.setTaken(Integer.parseInt(f[1]), Integer.parseInt(f[i]), true);
            }
        }
        return t;
    }

    /**
     * Text size for the medicine lines that fills a widget of the given size. The date line is drawn at
     * 0.8 of it and the status at 1.15. 0.58 is a generous average character width per unit of text size.
     */
    public static float widgetTextSize(int widthDp, int heightDp, int medCount, int longestLine) {
        float byHeight = (heightDp - 16) / (1.35f * (medCount + 0.8f + 1.15f));
        float chars = Math.max(longestLine, 12 * 1.15f);   // 12 = "0 of 2 taken"
        float byWidth = (widthDp - 16) / (0.58f * chars);
        return Math.max(14f, Math.min(44f, Math.min(byHeight, byWidth)));
    }

    public static int dayOf(Calendar c) {
        return c.get(Calendar.YEAR) * 10000 + (c.get(Calendar.MONTH) + 1) * 100 + c.get(Calendar.DAY_OF_MONTH);
    }

    public static int today() { return dayOf(new GregorianCalendar()); }

    /** Noon on that day, which is safe from daylight saving jumps. */
    public static Calendar calendarFor(int day) {
        return new GregorianCalendar(day / 10000, day / 100 % 100 - 1, day % 100, 12, 0);
    }

    /** The next time the clock reads minutesOfDay, strictly after now. */
    public static long nextTimeOfDay(long now, int minutesOfDay, TimeZone zone) {
        Calendar c = new GregorianCalendar(zone);
        c.setTimeInMillis(now);
        c.set(Calendar.HOUR_OF_DAY, minutesOfDay / 60);
        c.set(Calendar.MINUTE, minutesOfDay % 60);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        if (c.getTimeInMillis() <= now) c.add(Calendar.DAY_OF_MONTH, 1);
        return c.getTimeInMillis();
    }
}

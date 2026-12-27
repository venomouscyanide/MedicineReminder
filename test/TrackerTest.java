import com.medcheck.app.Tracker;
import java.util.*;

public class TrackerTest {
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    public static void main(String[] args) {
        Tracker t = Tracker.parse(null);
        check(t.medsOn(20261227).size() == 2 && t.reminderMinutes == 960 && t.reminderOn, "defaults");
        t.setTaken(20261227, 1, true);
        check(t.takenCount(20261227) == 1 && !t.complete(20261227), "partial");
        t.setTaken(20261227, 2, true);
        check(t.complete(20261227) && !t.complete(20261228), "complete");

        t.addMed("Vit\tD\n", 20261228);
        check(t.medsOn(20261227).size() == 2 && t.complete(20261227), "adding keeps history");
        check(t.medsOn(20261228).size() == 3, "added");
        t.removeMed(1, 20261229);
        check(t.medsOn(20261228).size() == 3 && t.medsOn(20261229).size() == 2, "removing keeps history");
        t.addMed("oops", 20261229);
        t.removeMed(4, 20261229);
        check(t.medsOn(20261229).size() == 2, "add then remove same day");
        t.rename(2, "Renamed");
        t.reminderMinutes = 17 * 60 + 5;
        t.reminderOn = false;

        Tracker u = Tracker.parse(t.serialize());
        check(u.serialize().equals(t.serialize()), "round trip");
        check(u.complete(20261227) && !u.reminderOn && u.reminderMinutes == 1025, "reload values");
        check(u.medsOn(20261227).get(1).name.equals("Renamed"), "name");

        check(!t.dark && !Tracker.parse("R\t960\t1\n").dark, "light by default, including old data");
        t.dark = true;
        check(Tracker.parse(t.serialize()).dark, "dark saved");
        float small = Tracker.widgetTextSize(170, 110, 2, 13), big = Tracker.widgetTextSize(360, 250, 2, 13);
        check(small >= 14 && big > small * 1.5f && big <= 44, "widget text grows with the widget");

        TimeZone z = TimeZone.getTimeZone("America/Regina");
        Calendar c = new GregorianCalendar(z);
        c.clear(); c.set(2026, 11, 31, 15, 0);
        long before = Tracker.nextTimeOfDay(c.getTimeInMillis(), 960, z);
        check(before - c.getTimeInMillis() == 3600000L, "later today");
        check(Tracker.nextTimeOfDay(before, 960, z) - before == 86400000L, "tomorrow, across new year");
        System.out.println("All tests passed");
    }
}

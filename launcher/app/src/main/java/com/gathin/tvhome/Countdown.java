package com.gathin.tvhome;

import com.gathin.tvhome.Season.Scene;

import java.time.LocalDate;
import java.time.MonthDay;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * season_countdown (a theme, or ticked on the animation schedule's rows): the days until the next ticked event,
 * shown on Home under the date. An event's day is its own date inside its run on the schedule (Christmas Day in
 * 1 to 26 December, Easter Sunday in Good Friday to Easter Monday); a season's is the first day of its run; the
 * household's dates (seasonal_dates) count to the next of them. Pure, so it is unit-tested (CountdownTest).
 */
final class Countdown {
    /** The on-TV choice: absent means the theme's season_countdown; empty means none. */
    static final String KEY = "season_countdown";
    /** The name a pick has for the household's dates, as in the schedule's saved line. */
    static final String OWN = "own";

    /** The next ticked event: its row's scene (the date's own scene for the household's dates), its day, and how far. */
    static final class Next {
        final Scene scene;
        final LocalDate day;
        final long days;

        Next(Scene scene, LocalDate day, long days) {
            this.scene = scene;
            this.day = day;
            this.days = days;
        }
    }

    private Countdown() {
    }

    /** "christmas,easter,own": the scene keys (Season.keyOf, "bonfire" too) and "own"; anything else is skipped. */
    static Set<String> parse(String line) {
        Set<String> out = new LinkedHashSet<>();
        if (line == null) return out;
        for (String raw : line.split(",")) {
            String p = raw.trim().toLowerCase(Locale.ROOT);
            if (OWN.equals(p)) {
                out.add(OWN);
                continue;
            }
            Scene s = Season.named(p);
            if (s != Scene.NONE) out.add(Season.keyOf(s));
        }
        return out;
    }

    static String key(Set<String> picks) {
        return String.join(",", picks);
    }

    /** The pick's name for a schedule row. */
    static String keyOf(SeasonSchedule.Slot s) {
        return s.own() ? OWN : Season.keyOf(s.scene);
    }

    /** The day a holiday is itself, in a year; null for the seasons and the household's scenes. */
    static LocalDate holiday(Scene scene, int year) {
        switch (scene) {
            case NEW_YEAR: return LocalDate.of(year, 1, 1);
            case VALENTINE: return LocalDate.of(year, 2, 14);
            case ST_PATRICKS: return LocalDate.of(year, 3, 17);
            case PANCAKE_DAY: return Season.easter(year).minusDays(47);
            case MOTHERS_DAY: return Season.easter(year).minusDays(21);
            case EASTER: return Season.easter(year);
            case FATHERS_DAY: return Season.fathersDay(year);
            case HALLOWEEN: return LocalDate.of(year, 10, 31);
            case FIREWORKS: return LocalDate.of(year, 11, 5);
            case CHRISTMAS: return LocalDate.of(year, 12, 25);
            default: return null;
        }
    }

    /**
     * The event's day in the run that starts in {@code year}: the holiday's own date when the run holds it, else (a
     * season, or a run moved off its holiday) the run's first day.
     */
    static LocalDate day(SeasonSchedule.Slot s, int year) {
        LocalDate a = s.start.on(year), b = s.end(year);
        for (int y = a.getYear(); y <= b.getYear(); y++) {
            LocalDate h = holiday(s.scene, y);
            if (h != null && !h.isBefore(a) && !h.isAfter(b)) return h;
        }
        return a;
    }

    /** The row's next day on or after {@code today}; null for the household's dates when there are none. */
    static Next next(SeasonSchedule.Slot s, LocalDate today, Map<MonthDay, Scene> own) {
        LocalDate best = null;
        Scene scene = s.scene;
        if (s.own()) {
            for (Map.Entry<MonthDay, Scene> e : own.entrySet()) {
                for (int y = today.getYear(); y <= today.getYear() + 1; y++) {
                    LocalDate d = e.getKey().atYear(y);
                    if (d.isBefore(today)) continue;
                    if (best == null || d.isBefore(best)) {
                        best = d;
                        scene = e.getValue();
                    }
                    break;
                }
            }
        } else {
            // A run that starts last year may hold this year's day (New Year, 31 December to 1 January).
            for (int y = today.getYear() - 1; y <= today.getYear() + 1; y++) {
                LocalDate d = day(s, y);
                if (!d.isBefore(today) && (best == null || d.isBefore(best))) best = d;
            }
        }
        return best == null ? null : new Next(scene, best, ChronoUnit.DAYS.between(today, best));
    }

    /** The days a ticked row counts to that fall in {@code year}, for the schedule's chart. */
    static List<LocalDate> daysIn(SeasonSchedule.Slot s, int year, Map<MonthDay, Scene> own) {
        List<LocalDate> out = new ArrayList<>();
        if (s.own()) {
            for (MonthDay md : own.keySet()) out.add(md.atYear(year));
        } else {
            for (int y = year - 1; y <= year; y++) {
                LocalDate d = day(s, y);
                if (d.getYear() == year && !out.contains(d)) out.add(d);
            }
        }
        Collections.sort(out);
        return out;
    }

    /** The soonest of the ticked rows, the higher row on a tie; null when nothing is ticked. */
    static Next soonest(SeasonSchedule schedule, Set<String> picks, LocalDate today, Map<MonthDay, Scene> own) {
        Next best = null;
        for (SeasonSchedule.Slot s : schedule.slots) {
            if (!picks.contains(keyOf(s))) continue;
            Next n = next(s, today, own);
            if (n != null && (best == null || n.days < best.days)) best = n;
        }
        return best;
    }
}

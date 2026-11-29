package com.gathin.tvhome;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.gathin.tvhome.Season.Scene;

import java.time.LocalDate;
import java.time.MonthDay;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import org.junit.Test;

public class CountdownTest {
    private static final Map<MonthDay, Scene> NONE = Collections.emptyMap();

    private static SeasonSchedule.Slot slot(SeasonSchedule s, Scene scene) {
        for (SeasonSchedule.Slot x : s.slots) if (x.scene == scene) return x;
        throw new AssertionError(scene);
    }

    private static Set<String> picks(String... keys) {
        return new LinkedHashSet<>(Arrays.asList(keys));
    }

    @Test
    public void christmasCountsToChristmasDayNotTheRunsEnds() {
        SeasonSchedule.Slot xmas = slot(SeasonSchedule.DEFAULT, Scene.CHRISTMAS);
        Countdown.Next n = Countdown.next(xmas, LocalDate.of(2026, 11, 29), NONE);
        assertEquals(LocalDate.of(2026, 12, 25), n.day);
        assertEquals(26, n.days);
        assertEquals(0, Countdown.next(xmas, LocalDate.of(2026, 12, 25), NONE).days);
        // Boxing Day, still in the run: the next is a year away.
        assertEquals(LocalDate.of(2027, 12, 25), Countdown.next(xmas, LocalDate.of(2026, 12, 26), NONE).day);
    }

    @Test
    public void movableFeastsAndTheNewYearRunOverMidnight() {
        assertEquals(LocalDate.of(2027, 3, 28),
                Countdown.next(slot(SeasonSchedule.DEFAULT, Scene.EASTER), LocalDate.of(2026, 11, 29), NONE).day);
        assertEquals(LocalDate.of(2027, 3, 7),
                Countdown.next(slot(SeasonSchedule.DEFAULT, Scene.MOTHERS_DAY), LocalDate.of(2026, 11, 29), NONE).day);
        SeasonSchedule.Slot ny = slot(SeasonSchedule.DEFAULT, Scene.NEW_YEAR);
        assertEquals(LocalDate.of(2027, 1, 1), Countdown.next(ny, LocalDate.of(2026, 12, 31), NONE).day);
        assertEquals(0, Countdown.next(ny, LocalDate.of(2027, 1, 1), NONE).days);
    }

    @Test
    public void aSeasonCountsToItsFirstDayAsTheScheduleHasIt() {
        assertEquals(LocalDate.of(2027, 6, 1),
                Countdown.next(slot(SeasonSchedule.DEFAULT, Scene.SUMMER), LocalDate.of(2026, 11, 29), NONE).day);
        int i = SeasonSchedule.DEFAULT.slots.indexOf(slot(SeasonSchedule.DEFAULT, Scene.SUMMER));
        SeasonSchedule moved = SeasonSchedule.DEFAULT.shifted(i, SeasonSchedule.BOTH, 10, 2026);
        assertEquals(LocalDate.of(2027, 6, 11),
                Countdown.next(slot(moved, Scene.SUMMER), LocalDate.of(2026, 11, 29), NONE).day);
    }

    @Test
    public void aHolidayMovedOffItsDateCountsToItsNewDay() {
        int i = SeasonSchedule.DEFAULT.slots.indexOf(slot(SeasonSchedule.DEFAULT, Scene.ST_PATRICKS));
        SeasonSchedule moved = SeasonSchedule.DEFAULT.shifted(i, SeasonSchedule.BOTH, 2, 2026);
        assertEquals(LocalDate.of(2027, 3, 19),
                Countdown.next(slot(moved, Scene.ST_PATRICKS), LocalDate.of(2026, 11, 29), NONE).day);
    }

    @Test
    public void theHouseholdsDatesCountToTheNextOne() {
        Map<MonthDay, Scene> own = new HashMap<>();
        own.put(MonthDay.of(4, 21), Scene.BIRTHDAY);
        own.put(MonthDay.of(12, 10), Scene.ANNIVERSARY);
        SeasonSchedule.Slot mine = SeasonSchedule.DEFAULT.slots.get(0);
        Countdown.Next n = Countdown.next(mine, LocalDate.of(2026, 11, 29), own);
        assertEquals(Scene.ANNIVERSARY, n.scene);
        assertEquals(11, n.days);
        assertEquals(Scene.BIRTHDAY, Countdown.next(mine, LocalDate.of(2026, 12, 11), own).scene);
        assertNull(Countdown.next(mine, LocalDate.of(2026, 12, 11), NONE));
    }

    @Test
    public void homeShowsTheSoonestTickedOne() {
        LocalDate today = LocalDate.of(2026, 11, 29);
        Countdown.Next n = Countdown.soonest(SeasonSchedule.DEFAULT, picks("easter", "christmas"), today, NONE);
        assertEquals(Scene.CHRISTMAS, n.scene);
        assertNull(Countdown.soonest(SeasonSchedule.DEFAULT, picks(), today, NONE));
        assertNull(Countdown.soonest(SeasonSchedule.DEFAULT, picks("own"), today, NONE));
    }

    @Test
    public void theSavedLineSkipsWhatItDoesNotKnow() {
        assertEquals("christmas,fireworks,own", Countdown.key(Countdown.parse(" Christmas, bonfire ,own,unicorns,,")));
        assertTrue(Countdown.parse("").isEmpty());
        assertTrue(Countdown.parse(null).isEmpty());
    }

    @Test
    public void theChartMarksEachDayInTheYearShown() {
        assertEquals(Collections.singletonList(LocalDate.of(2026, 1, 1)),
                Countdown.daysIn(slot(SeasonSchedule.DEFAULT, Scene.NEW_YEAR), 2026, NONE));
        assertEquals(Collections.singletonList(LocalDate.of(2026, 12, 25)),
                Countdown.daysIn(slot(SeasonSchedule.DEFAULT, Scene.CHRISTMAS), 2026, NONE));
    }
}

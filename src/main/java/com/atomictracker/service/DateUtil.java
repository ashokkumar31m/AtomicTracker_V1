package com.atomictracker.service;

import com.atomictracker.config.UserTime;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

final class DateUtil {
    private DateUtil() {}

    /** Client sends its own local date; fall back to server date. */
    static LocalDate orToday(LocalDate d) { return d != null ? d : UserTime.today(); }

    static LocalDate weekStart(LocalDate d) { return d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)); }
    static LocalDate weekEnd(LocalDate d) { return d.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)); }

    /** Allow a one-day tolerance for timezone differences, but no real future check-ins. */
    static void requireNotFuture(LocalDate d) {
        if (d.isAfter(UserTime.today().plusDays(1))) {
            throw new IllegalArgumentException("You can't mark things complete in the future");
        }
    }
}

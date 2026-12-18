package com.atomictracker.config;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

/**
 * "Now" in the CURRENT USER's timezone (sent by the browser in the X-Timezone header),
 * instead of the server's clock (UTC on AWS). Use these instead of LocalDate.now() / LocalDateTime.now().
 */
public final class UserTime {
    private static final ThreadLocal<ZoneId> ZONE = new ThreadLocal<>();

    private UserTime() {}

    static void set(ZoneId z) { ZONE.set(z); }
    static void clear() { ZONE.remove(); }

    public static ZoneId zone() { ZoneId z = ZONE.get(); return z != null ? z : ZoneId.systemDefault(); }
    public static LocalDateTime now() { return LocalDateTime.now(zone()); }
    public static LocalDate today() { return LocalDate.now(zone()); }
    public static LocalTime time() { return LocalTime.now(zone()); }
}

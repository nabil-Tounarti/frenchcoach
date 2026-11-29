package com.frenchcoach.common;

import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.WeekFields;
import java.util.Locale;

@Service
public class DayService {

    private static final Locale FRENCH = Locale.FRANCE;
    private static final DateTimeFormatter LONG_DATE = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", FRENCH);
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("d MMM", FRENCH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm", FRENCH);

    private final Clock clock;

    public DayService(Clock clock) {
        this.clock = clock;
    }

    public LocalDate today() {
        return LocalDate.now(clock);
    }

    public LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    public Instant instant() {
        return Instant.now(clock);
    }

    public String weekKey(LocalDate date) {
        WeekFields weeks = WeekFields.ISO;
        int week = date.get(weeks.weekOfWeekBasedYear());
        int year = date.get(weeks.weekBasedYear());
        return String.format("%d-W%02d", year, week);
    }

    public LocalDate weekStart(LocalDate date) {
        return date.with(DayOfWeek.MONDAY);
    }

    public String frenchDate(LocalDate date) {
        String value = date.format(LONG_DATE);
        return value.isEmpty() ? value : Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    public String shortDate(LocalDate date) {
        return date.format(SHORT_DATE);
    }

    public String time(Instant instant) {
        return LocalDateTime.ofInstant(instant, clock.getZone()).format(TIME);
    }

    public Instant startOfDay(LocalDate date) {
        return date.atStartOfDay(clock.getZone()).toInstant();
    }
}

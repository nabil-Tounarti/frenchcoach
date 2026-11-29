package com.frenchcoach.anki;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class Sm2ServiceTest {

    private final Sm2Service sm2 = new Sm2Service();
    private final LocalDate today = LocalDate.of(2026, 11, 28);

    @Test
    void firstSuccessfulReviewSchedulesOneDay() {
        Sm2Service.Schedule schedule = sm2.next(2.5, 0, 0, 0, 5, today);

        assertThat(schedule.intervalDays()).isEqualTo(1);
        assertThat(schedule.repetitions()).isEqualTo(1);
        assertThat(schedule.easeFactor()).isEqualTo(2.6);
        assertThat(schedule.dueDate()).isEqualTo(today.plusDays(1));
    }

    @Test
    void secondSuccessfulReviewSchedulesSixDays() {
        Sm2Service.Schedule schedule = sm2.next(2.6, 1, 1, 0, 5, today);

        assertThat(schedule.intervalDays()).isEqualTo(6);
        assertThat(schedule.repetitions()).isEqualTo(2);
        assertThat(schedule.easeFactor()).isEqualTo(2.7);
    }

    @Test
    void thirdSuccessfulReviewMultipliesIntervalByEase() {
        Sm2Service.Schedule schedule = sm2.next(2.7, 6, 2, 0, 5, today);

        assertThat(schedule.intervalDays()).isEqualTo(17);
        assertThat(schedule.easeFactor()).isEqualTo(2.8);
    }

    @Test
    void failureResetsRepetitionsAndCountsLapse() {
        Sm2Service.Schedule schedule = sm2.next(2.5, 30, 4, 1, 2, today);

        assertThat(schedule.repetitions()).isZero();
        assertThat(schedule.intervalDays()).isEqualTo(1);
        assertThat(schedule.lapses()).isEqualTo(2);
    }

    @Test
    void easeNeverDropsBelowFloor() {
        Sm2Service.Schedule schedule = sm2.next(1.3, 10, 3, 0, 0, today);

        assertThat(schedule.easeFactor()).isGreaterThanOrEqualTo(1.3);
        assertThat(schedule.intervalDays()).isEqualTo(1);
    }

    @Test
    void qualityIsClamped() {
        Sm2Service.Schedule high = sm2.next(2.5, 0, 0, 0, 99, today);
        Sm2Service.Schedule low = sm2.next(2.5, 0, 0, 0, -4, today);

        assertThat(high.easeFactor()).isEqualTo(2.6);
        assertThat(low.repetitions()).isZero();
        assertThat(low.lapses()).isEqualTo(1);
    }
}

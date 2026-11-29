package com.frenchcoach.anki;

import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
public class Sm2Service {

    public record Schedule(double easeFactor, int intervalDays, int repetitions, int lapses, LocalDate dueDate) {
    }

    /**
     * SM-2 scheduling. Grades: 0 = blackout, 1 = wrong, 2 = hard fail,
     * 3 = correct with difficulty, 4 = correct, 5 = perfect.
     */
    public Schedule next(double easeFactor, int intervalDays, int repetitions, int lapses,
                         int quality, LocalDate today) {
        int grade = Math.max(0, Math.min(5, quality));
        double ease = Math.max(1.3, easeFactor + (0.1 - (5 - grade) * (0.08 + (5 - grade) * 0.02)));

        int nextRepetitions;
        int nextInterval;
        int nextLapses = lapses;

        if (grade < 3) {
            nextRepetitions = 0;
            nextInterval = 1;
            nextLapses = lapses + 1;
        } else {
            nextRepetitions = repetitions + 1;
            if (repetitions == 0) {
                nextInterval = 1;
            } else if (repetitions == 1) {
                nextInterval = 6;
            } else {
                nextInterval = (int) Math.round(Math.max(1, intervalDays) * ease);
            }
        }
        nextInterval = Math.max(1, nextInterval);
        return new Schedule(round(ease), nextInterval, nextRepetitions, nextLapses, today.plusDays(nextInterval));
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}

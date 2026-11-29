package com.frenchcoach.register;

import java.time.LocalDate;
import java.util.List;

public record RegisterTodayDto(
        LocalDate date,
        RegisterExerciseDto exercise,
        List<RegisterAttemptDto> attempts,
        List<String> completedRegisters
) {
}

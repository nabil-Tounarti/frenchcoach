package com.frenchcoach.register;

import java.time.LocalDate;
import java.util.List;

public record RegisterExerciseDto(
        Long id,
        LocalDate day,
        String baseText,
        String focus,
        String themeTitle,
        List<RegisterOptionDto> options
) {
}

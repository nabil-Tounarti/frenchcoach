package com.frenchcoach.register;

import com.frenchcoach.common.model.CorrectionDto;

import java.util.List;

public record RegisterFeedbackDto(
        int score,
        String feedback,
        List<CorrectionDto> corrections,
        String modelAnswer
) {
}

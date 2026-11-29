package com.frenchcoach.writing;

import com.frenchcoach.common.model.VocabularyDto;

import java.util.List;

public record WritingFeedbackDto(
        int score,
        String summary,
        List<String> strengths,
        List<ImprovementDto> improvements,
        String correctedText,
        List<VocabularyDto> vocabulary
) {
}

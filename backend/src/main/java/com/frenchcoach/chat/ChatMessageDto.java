package com.frenchcoach.chat;

import com.frenchcoach.common.model.CorrectionDto;
import com.frenchcoach.common.model.VocabularyDto;

import java.time.Instant;
import java.util.List;

public record ChatMessageDto(
        Long id,
        String role,
        String content,
        List<CorrectionDto> corrections,
        List<VocabularyDto> vocabulary,
        Instant createdAt
) {
}

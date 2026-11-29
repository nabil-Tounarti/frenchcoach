package com.frenchcoach.chat;

import java.util.List;

public record ChatSendResponse(
        ChatMessageDto userMessage,
        ChatMessageDto assistantMessage,
        int addedToAnki,
        List<String> addedCards,
        int pendingErrors
) {
}

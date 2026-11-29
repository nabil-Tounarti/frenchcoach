package com.frenchcoach.chat;

import java.time.LocalDate;
import java.util.List;

public record ChatTodayDto(LocalDate date, String themeTitle, List<ChatMessageDto> messages) {
}

package com.frenchcoach.today;

public record ProgressItemDto(
        String key,
        String label,
        String route,
        boolean done,
        String detail,
        int percent
) {
}

package com.frenchcoach.chunks;

public record ChunkDto(
        Long id,
        int index,
        String text,
        String meaning,
        String register,
        String example,
        boolean addedToAnki
) {
}

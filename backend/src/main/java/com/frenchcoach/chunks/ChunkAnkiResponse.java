package com.frenchcoach.chunks;

import com.frenchcoach.anki.AnkiCardDto;

public record ChunkAnkiResponse(ChunkDto chunk, AnkiCardDto card, boolean created) {
}

package com.frenchcoach.anki;

public record QuickAddResponse(AnkiCardDto card, boolean created) {
}

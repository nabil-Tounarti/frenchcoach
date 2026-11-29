package com.frenchcoach.anki;

public record InboxAddResponse(ErrorEntryDto entry, AnkiCardDto card) {
}

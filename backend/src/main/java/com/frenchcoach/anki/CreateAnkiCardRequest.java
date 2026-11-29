package com.frenchcoach.anki;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateAnkiCardRequest(
        @NotBlank(message = "Le recto est obligatoire")
        @Size(max = 2000, message = "Le recto est trop long")
        String front,
        @NotBlank(message = "Le verso est obligatoire")
        @Size(max = 4000, message = "Le verso est trop long")
        String back,
        @Size(max = 4000, message = "L'explication est trop longue")
        String explanation,
        @Size(max = 4000, message = "L'exemple est trop long")
        String example,
        List<String> synonyms,
        List<String> tags,
        String source
) {
}

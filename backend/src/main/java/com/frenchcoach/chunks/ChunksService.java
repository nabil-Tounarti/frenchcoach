package com.frenchcoach.chunks;

import com.frenchcoach.anki.AnkiCard;
import com.frenchcoach.anki.AnkiCardDto;
import com.frenchcoach.anki.AnkiService;
import com.frenchcoach.common.SingleFlight;
import com.frenchcoach.common.DayService;
import com.frenchcoach.common.NotFoundException;
import com.frenchcoach.common.TextUtil;
import com.frenchcoach.llm.LlmJsonService;
import com.frenchcoach.theme.ThemeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class ChunksService {

    private final ChunkRepository chunks;
    private final ThemeService themes;
    private final LlmJsonService llm;
    private final AnkiService anki;
    private final DayService days;

    public ChunksService(ChunkRepository chunks,
                         ThemeService themes,
                         LlmJsonService llm,
                         AnkiService anki,
                         DayService days) {
        this.chunks = chunks;
        this.themes = themes;
        this.llm = llm;
        this.anki = anki;
        this.days = days;
    }

    @SingleFlight
    @Transactional
    public ChunksTodayDto today() {
        LocalDate day = days.today();
        List<Chunk> daily = chunks.findByDayOrderByIdxAsc(day);
        if (daily.isEmpty()) {
            daily = generate(day);
        }
        return new ChunksTodayDto(day, themes.titleFor(day), daily.stream().map(this::toDto).toList());
    }

    @SingleFlight
    @Transactional
    public ChunkAnkiResponse addToAnki(int index) {
        LocalDate day = days.today();
        Chunk chunk = chunks.findByDayAndIdx(day, index)
                .orElseThrow(() -> new NotFoundException("Chunk introuvable pour aujourd'hui : " + index));
        if (chunk.isAddedToAnki()) {
            return new ChunkAnkiResponse(toDto(chunk), null, false);
        }
        Optional<AnkiCard> card = anki.addIfAbsent(
                chunk.getText(),
                chunk.getMeaning(),
                "Expression de registre " + chunk.getRegister().toLowerCase(Locale.FRENCH)
                        + ". " + chunk.getMeaning(),
                chunk.getExample(),
                List.of(),
                List.of("chunk", chunk.getRegister().toLowerCase(Locale.FRENCH)),
                "CHUNK");
        chunk.setAddedToAnki(true);
        chunks.save(chunk);
        return new ChunkAnkiResponse(toDto(chunk), card.map(this::toCardDto).orElse(null), card.isPresent());
    }

    public long addedCount(LocalDate day) {
        return chunks.countByDayAndAddedToAnkiTrue(day);
    }

    public long totalCount(LocalDate day) {
        return chunks.findByDayOrderByIdxAsc(day).size();
    }

    private List<Chunk> generate(LocalDate day) {
        String themeTitle = themes.titleFor(day);
        List<SeedChunk> seeds = llmChunks(themeTitle);
        if (seeds.size() < 9) {
            seeds = ChunksCatalog.daily(day.toEpochDay()).stream()
                    .map(s -> new SeedChunk(s.text(), s.meaning(), s.register(), s.example()))
                    .toList();
        }
        List<Chunk> result = new ArrayList<>();
        int index = 0;
        for (SeedChunk seed : seeds) {
            Chunk chunk = new Chunk();
            chunk.setDay(day);
            chunk.setIdx(index++);
            chunk.setText(seed.text());
            chunk.setMeaning(seed.meaning());
            chunk.setRegister(normaliseRegister(seed.register()));
            chunk.setExample(seed.example());
            chunk.setThemeTitle(themeTitle);
            chunk.setCreatedAt(days.instant());
            result.add(chunks.save(chunk));
        }
        return result;
    }

    private List<SeedChunk> llmChunks(String themeTitle) {
        String system = """
                Tu es professeur de français spécialiste du lexique et des registres. Tu prépares un apprenant B2
                qui vise le C2. Tu produis des « chunks » : des séquences formulaires prêtes à l'emploi, réellement
                utilisées par les francophones, avec une nuance de registre claire.
                Tu réponds UNIQUEMENT avec un objet JSON valide.
                """;
        String user = """
                Thème de la semaine : %s.
                Génère exactement 12 chunks en français : 4 en registre ARGOT (oral, familier mais pas vulgaire),
                4 en registre NEUTRE (courant, poli), 4 en registre SOUTENU (écrit formel, C1/C2).
                Chaque chunk doit être une expression courte (2 à 7 mots), utile et naturelle.
                Format JSON :
                {"chunks":[{"text":"l'expression","meaning":"sens en français simple","register":"ARGOT|NEUTRE|SOUTENU","example":"une phrase d'exemple naturelle"}]}
                """.formatted(themeTitle);
        return llm.complete(system, user, ChunksPayload.class, false)
                .map(payload -> payload.chunks() == null ? List.<SeedChunk>of() : payload.chunks())
                .orElse(List.of());
    }

    private String normaliseRegister(String register) {
        if (register == null) {
            return "NEUTRE";
        }
        String upper = register.strip().toUpperCase(Locale.FRENCH);
        return switch (upper) {
            case "ARGOT", "NEUTRE", "SOUTENU" -> upper;
            case "FAMILIER" -> "ARGOT";
            case "FORMEL", "C1", "C2" -> "SOUTENU";
            default -> "NEUTRE";
        };
    }

    private ChunkDto toDto(Chunk chunk) {
        return new ChunkDto(chunk.getId(), chunk.getIdx(), chunk.getText(), chunk.getMeaning(),
                chunk.getRegister(), chunk.getExample(), chunk.isAddedToAnki());
    }

    private AnkiCardDto toCardDto(AnkiCard card) {
        return anki.toDto(card);
    }

    public record SeedChunk(String text, String meaning, String register, String example) {
    }

    public record ChunksPayload(List<SeedChunk> chunks) {
    }
}

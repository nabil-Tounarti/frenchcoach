package com.frenchcoach.anki;

import com.frenchcoach.chunks.ChunksCatalog;
import com.frenchcoach.common.TextUtil;
import com.frenchcoach.llm.LlmJsonService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Builds complete flashcards: definition, French explanation, natural example
 * and synonyms. Uses the LLM when configured, otherwise falls back to the
 * curated chunk catalogue and the conversation context.
 */
@Service
public class AnkiEnricher {

    private final LlmJsonService llm;

    public AnkiEnricher(LlmJsonService llm) {
        this.llm = llm;
    }

    public record Enrichment(String definition, String explanation, String example, List<String> synonyms) {
    }

    public record EnrichmentPayload(String definition, String explanation, String example, List<String> synonyms) {
    }

    public Enrichment enrich(String term, String context) {
        String cleanTerm = term == null ? "" : term.strip();
        if (cleanTerm.isBlank()) {
            return new Enrichment("", "", "", List.of());
        }

        Optional<EnrichmentPayload> generated = generate(cleanTerm, context);
        Enrichment fallback = fallback(cleanTerm, context);
        if (generated.isEmpty()) {
            return fallback;
        }
        EnrichmentPayload payload = generated.get();
        return new Enrichment(
                firstNonBlank(payload.definition(), fallback.definition()),
                firstNonBlank(payload.explanation(), fallback.explanation()),
                firstNonBlank(payload.example(), fallback.example()),
                payload.synonyms() == null || payload.synonyms().isEmpty() ? fallback.synonyms() : cleanSynonyms(payload.synonyms())
        );
    }

    private Optional<EnrichmentPayload> generate(String term, String context) {
        String system = """
                Tu es un lexicographe français spécialiste du français contemporain.
                Tu expliques un mot ou une expression à un apprenant de niveau B2 qui vise le C2.
                Tes explications sont précises, nuancées et naturelles, jamais scolaires.
                IMPORTANT : Tu DOIS toujours fournir une explication en français, un exemple concret,
                et 2-4 synonymes. Ne laisse jamais ces champs vides.
                Tu réponds UNIQUEMENT avec un objet JSON valide, sans commentaire ni balise Markdown.
                """;
        String user = """
                Mot ou expression : « %s »
                Contexte où l'apprenant l'a rencontré : %s

                Produis exactement cette structure avec TOUS les champs remplis :
                {
                  "definition": "définition courte et claire, en français (obligatoire)",
                  "explanation": "2-3 phrases en français : nuance, registre, piège éventuel, quand l'utiliser (obligatoire)",
                  "example": "une phrase naturelle et concrète qui emploie le mot ou l'expression (obligatoire)",
                  "synonyms": ["2 à 4 synonymes ou expressions proches, en français (obligatoire)"]
                }
                """.formatted(term, context == null || context.isBlank() ? "(aucun contexte)" : TextUtil.truncate(context, 1500));
        return llm.complete(system, user, EnrichmentPayload.class, true)
                .filter(payload -> payload.definition() != null && !payload.definition().isBlank());
    }

    private Enrichment fallback(String term, String context) {
        Optional<ChunksCatalog.Seed> match = lookupChunk(term);
        String example = sentenceFor(term, context);
        if (match.isPresent()) {
            ChunksCatalog.Seed chunk = match.get();
            return new Enrichment(
                    chunk.meaning(),
                    "Expression de registre " + chunk.register().toLowerCase(Locale.FRENCH)
                            + ". " + chunk.meaning(),
                    firstNonBlank(example, chunk.example()),
                    List.of()
            );
        }
        return new Enrichment(
                "Expression à réemployer en contexte.",
                "Repérée dans ta conversation. Observe son usage, puis réutilise-la dans une phrase personnelle pour l'ancrer.",
                firstNonBlank(example, "Je voudrais réutiliser « " + term + " » dans une conversation."),
                List.of()
        );
    }

    private Optional<ChunksCatalog.Seed> lookupChunk(String term) {
        String needle = normalise(term);
        if (needle.length() < 3) {
            return Optional.empty();
        }
        return ChunksCatalog.all().stream()
                .filter(seed -> {
                    String text = normalise(seed.text());
                    return text.equals(needle)
                            || (needle.length() >= 5 && (text.contains(needle) || needle.contains(text)));
                })
                .findFirst();
    }

    private String sentenceFor(String term, String context) {
        if (context == null || context.isBlank()) {
            return "";
        }
        String needle = term.toLowerCase(Locale.FRENCH);
        for (String sentence : context.split("(?<=[.!?…])\\s+|\\n+")) {
            String clean = sentence.strip();
            if (clean.length() > 3 && clean.toLowerCase(Locale.FRENCH).contains(needle)) {
                return TextUtil.truncate(clean, 400);
            }
        }
        return "";
    }

    private List<String> cleanSynonyms(List<String> synonyms) {
        return synonyms.stream()
                .filter(synonym -> synonym != null && !synonym.isBlank())
                .map(String::strip)
                .distinct()
                .limit(4)
                .toList();
    }

    private String firstNonBlank(String candidate, String fallback) {
        return candidate == null || candidate.isBlank() ? fallback : candidate.strip();
    }

    private String normalise(String value) {
        return value == null ? "" : value.toLowerCase(Locale.FRENCH).replaceAll("\\s+", " ").strip();
    }
}

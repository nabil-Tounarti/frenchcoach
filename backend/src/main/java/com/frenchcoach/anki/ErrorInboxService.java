package com.frenchcoach.anki;

import com.frenchcoach.common.DayService;
import com.frenchcoach.common.NotFoundException;
import com.frenchcoach.common.SingleFlight;
import com.frenchcoach.common.TextUtil;
import com.frenchcoach.common.model.CorrectionDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Central place where every service reports its corrections. Nothing enters the
 * study deck automatically: the learner reviews the inbox from the Anki page and
 * adds a complete card in one click.
 */
@Service
public class ErrorInboxService {

    private final ErrorEntryRepository repository;
    private final AnkiService anki;
    private final AnkiEnricher enricher;
    private final DayService days;

    public ErrorInboxService(ErrorEntryRepository repository,
                             AnkiService anki,
                             AnkiEnricher enricher,
                             DayService days) {
        this.repository = repository;
        this.anki = anki;
        this.enricher = enricher;
        this.days = days;
    }

    @Transactional
    public int recordAll(String source, List<CorrectionDto> corrections, String context) {
        if (corrections == null || corrections.isEmpty()) {
            return 0;
        }
        int recorded = 0;
        List<ErrorEntry> pending = repository.findByStatusOrderByCreatedAtDesc(ErrorEntry.PENDING);
        for (CorrectionDto correction : corrections) {
            if (correction == null) {
                continue;
            }
            String original = correction.original() == null ? "" : correction.original().strip();
            String corrected = correction.corrected() == null ? "" : correction.corrected().strip();
            if (original.isBlank() || corrected.isBlank() || sameText(original, corrected)) {
                continue;
            }
            boolean duplicate = pending.stream().anyMatch(entry ->
                    sameText(entry.getSource(), source)
                            && sameText(entry.getOriginal(), original)
                            && sameText(entry.getCorrected(), corrected));
            if (duplicate) {
                continue;
            }
            ErrorEntry entry = new ErrorEntry();
            entry.setSource(source);
            entry.setOriginal(TextUtil.truncate(original, 1000));
            entry.setCorrected(TextUtil.truncate(corrected, 1000));
            entry.setExplanation(correction.explanation());
            entry.setContext(context == null ? null : TextUtil.truncate(context, 4000));
            entry.setType(correction.type());
            entry.setStatus(ErrorEntry.PENDING);
            entry.setErrorDay(days.today());
            entry.setCreatedAt(days.instant());
            repository.save(entry);
            pending.add(entry);
            recorded++;
        }
        return recorded;
    }

    @Transactional(readOnly = true)
    public List<ErrorEntryDto> inbox() {
        return repository.findByStatusOrderByCreatedAtDesc(ErrorEntry.PENDING)
                .stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public long pendingCount() {
        return repository.countByStatus(ErrorEntry.PENDING);
    }

    @SingleFlight
    @Transactional
    public InboxAddResponse add(Long id) {
        ErrorEntry entry = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Erreur introuvable : " + id));
        if (ErrorEntry.ADDED.equals(entry.getStatus()) && entry.getCardId() != null) {
            AnkiCard existing = anki.findByFront(frontFor(entry)).orElse(null);
            if (existing != null) {
                return new InboxAddResponse(toDto(entry), toCardDto(existing));
            }
        }

        AnkiEnricher.Enrichment enrichment = enricher.enrich(entry.getCorrected(), entry.getContext());
        String explanation = entry.getExplanation() == null || entry.getExplanation().isBlank()
                ? enrichment.explanation() : entry.getExplanation();
        String example = enrichment.example();
        List<String> synonyms = enrichment.synonyms();
        List<String> tags = List.of(
                "erreur",
                entry.getType() == null || entry.getType().isBlank() ? "langue" : entry.getType().toLowerCase(Locale.FRENCH),
                entry.getSource().toLowerCase(Locale.FRENCH));

        Optional<AnkiCard> created = anki.addIfAbsent(
                frontFor(entry),
                entry.getCorrected(),
                explanation,
                example,
                synonyms,
                tags,
                entry.getSource());
        AnkiCard card = created.orElseGet(() -> anki.findByFront(frontFor(entry)).orElse(null));
        if (card == null) {
            throw new IllegalStateException("Impossible de créer la carte Anki");
        }

        entry.setStatus(ErrorEntry.ADDED);
        entry.setCardId(card.getId());
        repository.save(entry);
        return new InboxAddResponse(toDto(entry), toCardDto(card));
    }

    @Transactional
    public void dismiss(Long id) {
        ErrorEntry entry = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Erreur introuvable : " + id));
        entry.setStatus(ErrorEntry.DISMISSED);
        repository.save(entry);
    }

    /**
     * Single words are shown as-is (spelling cards); longer extracts become a
     * "fix this" prompt so the learner actively recalls the correction.
     */
    private String frontFor(ErrorEntry entry) {
        String original = entry.getOriginal() == null ? "" : entry.getOriginal().strip();
        if (original.isBlank()) {
            return TextUtil.truncate(entry.getCorrected(), 500);
        }
        if (!original.contains(" ") && original.length() <= 60) {
            return TextUtil.truncate(original, 500);
        }
        return TextUtil.truncate("Corrige : « " + original + " »", 500);
    }

    private boolean sameText(String left, String right) {
        return left != null && right != null
                && left.strip().toLowerCase(Locale.FRENCH).equals(right.strip().toLowerCase(Locale.FRENCH));
    }

    private ErrorEntryDto toDto(ErrorEntry entry) {
        return new ErrorEntryDto(
                entry.getId(),
                entry.getSource(),
                entry.getOriginal(),
                entry.getCorrected(),
                entry.getExplanation(),
                entry.getContext(),
                entry.getType(),
                entry.getStatus(),
                entry.getCardId(),
                entry.getErrorDay(),
                entry.getCreatedAt()
        );
    }

    private AnkiCardDto toCardDto(AnkiCard card) {
        return anki.toDto(card);
    }
}

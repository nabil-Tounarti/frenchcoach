package com.frenchcoach.anki;

import com.frenchcoach.common.DayService;
import com.frenchcoach.common.JsonStore;
import com.frenchcoach.common.NotFoundException;
import com.frenchcoach.common.SingleFlight;
import com.frenchcoach.common.TextUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class AnkiService {

    private final AnkiCardRepository cards;
    private final AnkiReviewRepository reviews;
    private final Sm2Service sm2;
    private final DayService days;
    private final JsonStore json;
    private final AnkiEnricher enricher;

    public AnkiService(AnkiCardRepository cards,
                       AnkiReviewRepository reviews,
                       Sm2Service sm2,
                       DayService days,
                       JsonStore json,
                       AnkiEnricher enricher) {
        this.cards = cards;
        this.reviews = reviews;
        this.sm2 = sm2;
        this.days = days;
        this.json = json;
        this.enricher = enricher;
    }

    @Transactional
    public AnkiTodayDto today() {
        LocalDate day = days.today();
        List<AnkiCardDto> due = cards.findByDueDateLessThanEqualOrderByDueDateAsc(day)
                .stream().map(this::toDto).toList();
        return new AnkiTodayDto(day, due, stats(day));
    }

    @Transactional(readOnly = true)
    public AnkiStatsDto stats(LocalDate day) {
        LocalDate today = day == null ? days.today() : day;
        long total = cards.count();
        long due = cards.countByDueDateLessThanEqual(today);
        long reviewedToday = reviews.countByDay(today);
        long newToday = cards.countByCreatedAtGreaterThanEqual(days.startOfDay(today));
        var since = days.instant().minusSeconds(30L * 24 * 3600);
        long reviewed = reviews.countByReviewedAtAfter(since);
        long success = reviews.countByReviewedAtAfterAndQualityGreaterThanEqual(since, 3);
        double retention = reviewed == 0 ? 0.0 : Math.round(success * 1000.0 / reviewed) / 10.0;
        return new AnkiStatsDto(total, due, reviewedToday, newToday, retention);
    }

    @Transactional(readOnly = true)
    public List<AnkiCardDto> browse(String q, String source, String tag, boolean dueOnly) {
        LocalDate today = days.today();
        String needle = q == null ? "" : q.strip().toLowerCase(Locale.FRENCH);
        String wantedSource = source == null ? "" : source.strip().toLowerCase(Locale.FRENCH);
        String wantedTag = tag == null ? "" : tag.strip().toLowerCase(Locale.FRENCH);

        return cards.findAll().stream()
                .filter(card -> !dueOnly || (card.getDueDate() != null && !card.getDueDate().isAfter(today)))
                .filter(card -> wantedSource.isBlank()
                        || (card.getSource() != null && card.getSource().toLowerCase(Locale.FRENCH).equals(wantedSource)))
                .filter(card -> wantedTag.isBlank() || TextUtil.splitTags(card.getTags()).stream()
                        .anyMatch(t -> t.toLowerCase(Locale.FRENCH).equals(wantedTag)))
                .filter(card -> needle.isBlank()
                        || contains(card.getFront(), needle)
                        || contains(card.getBack(), needle)
                        || contains(card.getExample(), needle)
                        || contains(card.getTags(), needle))
                .sorted(Comparator.comparing(AnkiCard::getDueDate, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(AnkiCard::getId))
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public AnkiCardDto create(CreateAnkiCardRequest request) {
        AnkiCard card = new AnkiCard();
        card.setFront(request.front().strip());
        card.setBack(request.back().strip());
        card.setExplanation(request.explanation() == null ? null : request.explanation().strip());
        card.setSynonyms(json.write(request.synonyms() == null ? List.of() : request.synonyms()));
        card.setExample(request.example() == null ? null : request.example().strip());
        card.setTags(TextUtil.joinTags(request.tags() == null || request.tags().isEmpty()
                ? List.of("manuel") : request.tags()));
        card.setSource(request.source() == null || request.source().isBlank()
                ? "MANUAL" : request.source().strip().toUpperCase(Locale.FRENCH));
        card.setEaseFactor(2.5);
        card.setIntervalDays(0);
        card.setRepetitions(0);
        card.setLapses(0);
        card.setDueDate(days.today());
        card.setCreatedAt(days.instant());
        return toDto(cards.save(card));
    }

    @Transactional
    public AnkiReviewResponse review(Long id, int quality) {
        AnkiCard card = cards.findById(id)
                .orElseThrow(() -> new NotFoundException("Carte introuvable : " + id));
        double previousEase = card.getEaseFactor();
        int previousInterval = card.getIntervalDays();
        Sm2Service.Schedule schedule = sm2.next(
                card.getEaseFactor(),
                card.getIntervalDays(),
                card.getRepetitions(),
                card.getLapses(),
                quality,
                days.today());
        card.setEaseFactor(schedule.easeFactor());
        card.setIntervalDays(schedule.intervalDays());
        card.setRepetitions(schedule.repetitions());
        card.setLapses(schedule.lapses());
        card.setDueDate(schedule.dueDate());
        card.setLastReviewedAt(days.instant());
        cards.save(card);

        AnkiReview review = new AnkiReview();
        review.setCardId(card.getId());
        review.setDay(days.today());
        review.setQuality(quality);
        review.setPreviousInterval(previousInterval);
        review.setNewInterval(schedule.intervalDays());
        review.setPreviousEase(previousEase);
        review.setNewEase(schedule.easeFactor());
        review.setReviewedAt(days.instant());
        reviews.save(review);

        AnkiReviewDto reviewDto = new AnkiReviewDto(review.getId(), card.getId(), quality, previousInterval,
                schedule.intervalDays(), previousEase, schedule.easeFactor(), review.getReviewedAt());
        return new AnkiReviewResponse(toDto(card), reviewDto, stats(days.today()));
    }

    @Transactional
    public void delete(Long id) {
        if (!cards.existsById(id)) {
            throw new NotFoundException("Carte introuvable : " + id);
        }
        cards.deleteById(id);
    }

    /**
     * Adds a card if no card with the same recto exists yet.
     *
     * @return the created card, or empty when the card already existed
     */
    @Transactional
    @SingleFlight
    public Optional<AnkiCard> addIfAbsent(String front, String back, String example, List<String> tags, String source) {
        return addIfAbsent(front, back, null, example, List.of(), tags, source);
    }

    /**
     * Adds a complete card if no card with the same recto exists yet.
     */
    @Transactional
    @SingleFlight
    public Optional<AnkiCard> addIfAbsent(String front,
                                          String back,
                                          String explanation,
                                          String example,
                                          List<String> synonyms,
                                          List<String> tags,
                                          String source) {
        if (front == null || front.isBlank()) {
            return Optional.empty();
        }
        String cleanFront = TextUtil.truncate(front.strip(), 500);
        if (cards.findFirstByFrontIgnoreCase(cleanFront).isPresent()) {
            return Optional.empty();
        }
        AnkiCard card = new AnkiCard();
        card.setFront(cleanFront);
        card.setBack(back == null || back.isBlank() ? "À compléter" : TextUtil.truncate(back.strip(), 4000));
        card.setExplanation(explanation == null ? null : explanation.strip());
        card.setSynonyms(json.write(synonyms == null ? List.of() : synonyms));
        card.setExample(example == null ? null : example.strip());
        card.setTags(TextUtil.joinTags(tags));
        card.setSource(source);
        card.setEaseFactor(2.5);
        card.setDueDate(days.today());
        card.setCreatedAt(days.instant());
        return Optional.of(cards.save(card));
    }

    /**
     * Adds a word or expression selected by the learner, with a complete card
     * (definition, French explanation, example, synonyms).
     */
    @SingleFlight
    @Transactional
    public QuickAddResponse quickAdd(QuickAddRequest request) {
        String term = TextUtil.truncate(request.term().strip(), 200);
        Optional<AnkiCard> existing = cards.findFirstByFrontIgnoreCase(term);
        if (existing.isPresent()) {
            return new QuickAddResponse(toDto(existing.get()), false);
        }
        AnkiEnricher.Enrichment enrichment = enricher.enrich(term, request.context());
        String source = request.source() == null || request.source().isBlank()
                ? "MANUAL" : request.source().strip().toUpperCase(Locale.FRENCH);
        String definition = enrichment.definition() == null || enrichment.definition().isBlank()
                ? "Expression à réemployer en contexte." : enrichment.definition();

        AnkiCard card = new AnkiCard();
        card.setFront(term);
        card.setBack(TextUtil.truncate(definition, 4000));
        card.setExplanation(enrichment.explanation());
        card.setSynonyms(json.write(enrichment.synonyms() == null ? List.of() : enrichment.synonyms()));
        card.setExample(enrichment.example());
        card.setTags(TextUtil.joinTags(List.of("vocabulaire", source.toLowerCase(Locale.FRENCH))));
        card.setSource(source);
        card.setEaseFactor(2.5);
        card.setDueDate(days.today());
        card.setCreatedAt(days.instant());
        return new QuickAddResponse(toDto(cards.save(card)), true);
    }

    @Transactional(readOnly = true)
    public Optional<AnkiCard> findByFront(String front) {
        if (front == null || front.isBlank()) {
            return Optional.empty();
        }
        return cards.findFirstByFrontIgnoreCase(front.strip());
    }

    private boolean contains(String value, String needle) {
        return value != null && value.toLowerCase(Locale.FRENCH).contains(needle);
    }

    public AnkiCardDto toDto(AnkiCard card) {
        return new AnkiCardDto(
                card.getId(),
                card.getFront(),
                card.getBack(),
                card.getExplanation(),
                json.readList(card.getSynonyms(), String.class),
                card.getExample(),
                TextUtil.splitTags(card.getTags()),
                card.getSource(),
                card.getEaseFactor(),
                card.getIntervalDays(),
                card.getRepetitions(),
                card.getLapses(),
                card.getDueDate(),
                card.getCreatedAt(),
                card.getLastReviewedAt()
        );
    }
}

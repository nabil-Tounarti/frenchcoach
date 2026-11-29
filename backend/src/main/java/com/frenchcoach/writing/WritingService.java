package com.frenchcoach.writing;

import com.frenchcoach.anki.AnkiEnricher;
import com.frenchcoach.anki.AnkiService;
import com.frenchcoach.anki.ErrorInboxService;
import com.frenchcoach.common.SingleFlight;
import com.frenchcoach.common.DayService;
import com.frenchcoach.common.JsonStore;
import com.frenchcoach.common.TextUtil;
import com.frenchcoach.common.correction.FrenchCorrector;
import com.frenchcoach.common.model.CorrectionDto;
import com.frenchcoach.common.model.VocabularyDto;
import com.frenchcoach.theme.ThemeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class WritingService {

    private final WritingPromptRepository prompts;
    private final WritingSubmissionRepository submissions;
    private final WritingCoach coach;
    private final ThemeService themes;
    private final AnkiService anki;
    private final AnkiEnricher enricher;
    private final ErrorInboxService errorInbox;
    private final FrenchCorrector corrector;
    private final JsonStore json;
    private final DayService days;

    public WritingService(WritingPromptRepository prompts,
                          WritingSubmissionRepository submissions,
                          WritingCoach coach,
                          ThemeService themes,
                          AnkiService anki,
                          AnkiEnricher enricher,
                          ErrorInboxService errorInbox,
                          FrenchCorrector corrector,
                          JsonStore json,
                          DayService days) {
        this.prompts = prompts;
        this.submissions = submissions;
        this.coach = coach;
        this.themes = themes;
        this.anki = anki;
        this.enricher = enricher;
        this.errorInbox = errorInbox;
        this.corrector = corrector;
        this.json = json;
        this.days = days;
    }

    @SingleFlight
    @Transactional
    public WritingTodayDto today() {
        LocalDate day = days.today();
        WritingPrompt prompt = prompts.findByDay(day).orElseGet(() -> createPrompt(day));
        List<WritingSubmissionDto> submissionDtos = submissions.findByPromptIdOrderByCreatedAtAsc(prompt.getId())
                .stream().map(this::toDto).toList();
        return new WritingTodayDto(day, toDto(prompt), submissionDtos, !submissionDtos.isEmpty());
    }

    @SingleFlight
    @Transactional
    public WritingTodayDto submit(WritingSubmissionRequest request) {
        LocalDate day = days.today();
        WritingPrompt prompt = prompts.findByDay(day).orElseGet(() -> createPrompt(day));
        List<WritingSubmission> existing = submissions.findByPromptIdOrderByCreatedAtAsc(prompt.getId());
        String previousText = existing.isEmpty() ? null : existing.get(existing.size() - 1).getText();
        int attempt = existing.size() + 1;

        String text = request.text().strip();
        WritingFeedbackDto feedback = coach.feedback(text, prompt, previousText, attempt);

        WritingSubmission submission = new WritingSubmission();
        submission.setPromptId(prompt.getId());
        submission.setDay(day);
        submission.setAttemptNumber(attempt);
        submission.setText(text);
        submission.setWordCount(TextUtil.wordCount(text));
        submission.setFeedbackJson(json.write(feedback));
        submission.setCreatedAt(days.instant());
        submissions.save(submission);

        for (VocabularyDto vocabulary : feedback.vocabulary()) {
            AnkiEnricher.Enrichment enrichment = enricher.enrich(vocabulary.term(), vocabulary.example());
            anki.addIfAbsent(
                    vocabulary.term(),
                    firstNonBlank(enrichment.definition(), vocabulary.translation()),
                    enrichment.explanation(),
                    firstNonBlank(enrichment.example(), vocabulary.example()),
                    enrichment.synonyms(),
                    List.of("vocabulaire", "ecrit"),
                    "WRITING");
        }
        // Errors do not become cards on their own: they wait in the Anki inbox,
        // where the learner reviews them and decides what enters the deck.
        FrenchCorrector.Analysis analysis = corrector.analyze(text, true);
        errorInbox.recordAll("WRITING", analysis.corrections(), text);

        return today();
    }

    public long submissionCount(LocalDate day) {
        return submissions.countByDay(day);
    }

    public Integer bestScore(LocalDate day) {
        return submissions.findByDay(day).stream()
                .map(s -> json.read(s.getFeedbackJson(), WritingFeedbackDto.class, null))
                .filter(f -> f != null)
                .map(WritingFeedbackDto::score)
                .max(Integer::compareTo)
                .orElse(null);
    }

    private String firstNonBlank(String candidate, String fallback) {
        return candidate == null || candidate.isBlank() ? fallback : candidate;
    }

    private WritingPrompt createPrompt(LocalDate day) {
        WritingCatalog.SeedPrompt seed = WritingCatalog.forDay(day.toEpochDay());
        String themeTitle = themes.titleFor(day);
        WritingPrompt prompt = new WritingPrompt();
        prompt.setDay(day);
        prompt.setTitle(seed.title());
        prompt.setPrompt(seed.prompt());
        prompt.setMinWords(300);
        prompt.setMaxWords(400);
        prompt.setTipsJson(json.write(seed.tips()));
        prompt.setThemeTitle(themeTitle);
        prompt.setCreatedAt(days.instant());
        return prompts.save(prompt);
    }

    private WritingPromptDto toDto(WritingPrompt prompt) {
        return new WritingPromptDto(
                prompt.getId(),
                prompt.getDay(),
                prompt.getTitle(),
                prompt.getPrompt(),
                prompt.getMinWords(),
                prompt.getMaxWords(),
                json.readList(prompt.getTipsJson(), String.class),
                prompt.getThemeTitle()
        );
    }

    private WritingSubmissionDto toDto(WritingSubmission submission) {
        WritingFeedbackDto feedback = json.read(submission.getFeedbackJson(), WritingFeedbackDto.class, null);
        return new WritingSubmissionDto(
                submission.getId(),
                submission.getAttemptNumber(),
                submission.getText(),
                submission.getWordCount(),
                feedback,
                submission.getCreatedAt()
        );
    }
}

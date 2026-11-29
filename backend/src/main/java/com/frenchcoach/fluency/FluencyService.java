package com.frenchcoach.fluency;

import com.frenchcoach.common.SingleFlight;
import com.frenchcoach.common.DayService;
import com.frenchcoach.common.TextUtil;
import com.frenchcoach.llm.LlmJsonService;
import com.frenchcoach.theme.ThemeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class FluencyService {

    private static final List<FluencyRoundDto> ROUNDS = List.of(
            new FluencyRoundDto(1, "4 minutes", 240),
            new FluencyRoundDto(2, "3 minutes", 180),
            new FluencyRoundDto(3, "2 minutes", 120)
    );

    private final FluencyExerciseRepository exercises;
    private final FluencyAttemptRepository attempts;
    private final ThemeService themes;
    private final LlmJsonService llm;
    private final DayService days;

    public FluencyService(FluencyExerciseRepository exercises,
                          FluencyAttemptRepository attempts,
                          ThemeService themes,
                          LlmJsonService llm,
                          DayService days) {
        this.exercises = exercises;
        this.attempts = attempts;
        this.themes = themes;
        this.llm = llm;
        this.days = days;
    }

    @SingleFlight
    @Transactional
    public FluencyTodayDto today() {
        LocalDate day = days.today();
        FluencyExercise exercise = exercises.findByDay(day).orElseGet(() -> create(day));
        List<FluencyAttemptDto> attemptDtos = attempts.findByExerciseIdOrderByCreatedAtAsc(exercise.getId())
                .stream().map(this::toDto).toList();
        Integer best = attemptDtos.stream().map(FluencyAttemptDto::wpm).max(Integer::compareTo).orElse(null);
        return new FluencyTodayDto(day, exercise.getTitle(), exercise.getText(), exercise.getWordCount(),
                exercise.getThemeTitle(), ROUNDS, attemptDtos, best, !attemptDtos.isEmpty());
    }

    @SingleFlight
    @Transactional
    public FluencyTodayDto submit(FluencyAttemptRequest request) {
        LocalDate day = days.today();
        FluencyExercise exercise = exercises.findByDay(day).orElseGet(() -> create(day));
        double minutes = request.durationSeconds() / 60.0;
        int wpm = minutes <= 0 ? 0 : (int) Math.round(request.wordCountSpoken() / minutes);

        FluencyAttempt attempt = new FluencyAttempt();
        attempt.setExerciseId(exercise.getId());
        attempt.setDay(day);
        attempt.setRound(request.round());
        attempt.setDurationSeconds(request.durationSeconds());
        attempt.setWordCountSpoken(request.wordCountSpoken());
        attempt.setWpm(wpm);
        attempt.setTranscript(request.transcript());
        attempt.setCreatedAt(days.instant());
        attempts.save(attempt);
        return today();
    }

    public long attemptCount(LocalDate day) {
        return attempts.countByDay(day);
    }

    public Integer bestWpm(LocalDate day) {
        return attempts.findByDay(day).stream().map(FluencyAttempt::getWpm).max(Integer::compareTo).orElse(null);
    }

    private FluencyExercise create(LocalDate day) {
        String themeTitle = themes.titleFor(day);
        FluencyCatalog.SeedText seed = FluencyCatalog.forDay(day.toEpochDay());
        String title = seed.title();
        String text = seed.text();

        String system = """
                Tu es professeur de français et coach d'expression orale pour un apprenant de niveau B2 qui vise le C2.
                Tu écris un texte fluide, naturel et exigeant, avec des connecteurs variés, des nuances de sens
                et un vocabulaire précis. Pas de listes, pas de titres intermédiaires.
                Tu réponds UNIQUEMENT avec un objet JSON valide.
                """;
        String user = """
                Thème de la semaine : %s.
                Écris un texte en français de 300 à 450 mots, en 4 ou 5 paragraphes, adapté à l'exercice 4/3/2 :
                l'apprenant doit pouvoir le lire à voix haute puis le restituer de mémoire.
                Le texte doit avoir une thèse claire, un exemple concret et une conclusion nuancée.
                Format JSON attendu : {"title": "titre court", "text": "le texte complet"}
                """.formatted(themeTitle);
        var generated = llm.complete(system, user, FluencyPayload.class, false);
        if (generated.isPresent() && generated.get().text() != null
                && TextUtil.wordCount(generated.get().text()) >= 250) {
            title = generated.get().title() == null || generated.get().title().isBlank()
                    ? title : generated.get().title();
            text = generated.get().text().strip();
        }

        FluencyExercise exercise = new FluencyExercise();
        exercise.setDay(day);
        exercise.setTitle(title);
        exercise.setText(text);
        exercise.setWordCount(TextUtil.wordCount(text));
        exercise.setThemeTitle(themeTitle);
        exercise.setCreatedAt(days.instant());
        return exercises.save(exercise);
    }

    private FluencyAttemptDto toDto(FluencyAttempt attempt) {
        return new FluencyAttemptDto(attempt.getId(), attempt.getRound(), attempt.getDurationSeconds(),
                attempt.getWordCountSpoken(), attempt.getWpm(), attempt.getTranscript(), attempt.getCreatedAt());
    }

    public record FluencyPayload(String title, String text) {
    }
}

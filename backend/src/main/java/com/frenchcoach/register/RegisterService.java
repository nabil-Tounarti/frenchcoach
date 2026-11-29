package com.frenchcoach.register;

import com.frenchcoach.anki.ErrorInboxService;
import com.frenchcoach.common.SingleFlight;
import com.frenchcoach.common.DayService;
import com.frenchcoach.common.JsonStore;
import com.frenchcoach.llm.LlmJsonService;
import com.frenchcoach.theme.ThemeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class RegisterService {

    private static final List<RegisterOptionDto> OPTIONS = List.of(
            new RegisterOptionDto("ARGOT", "Argot", "Oral, familier, expressif — sans vulgarité."),
            new RegisterOptionDto("NEUTRE", "Neutre", "Courant, clair et poli : le registre de tous les jours."),
            new RegisterOptionDto("SOUTENU", "Soutenu", "Écrit formel, précis et nuancé (C1/C2).")
    );

    private final RegisterExerciseRepository exercises;
    private final RegisterAttemptRepository attempts;
    private final RegisterCoach coach;
    private final ThemeService themes;
    private final LlmJsonService llm;
    private final ErrorInboxService errorInbox;
    private final JsonStore json;
    private final DayService days;

    public RegisterService(RegisterExerciseRepository exercises,
                           RegisterAttemptRepository attempts,
                           RegisterCoach coach,
                           ThemeService themes,
                           LlmJsonService llm,
                           ErrorInboxService errorInbox,
                           JsonStore json,
                           DayService days) {
        this.exercises = exercises;
        this.attempts = attempts;
        this.coach = coach;
        this.themes = themes;
        this.llm = llm;
        this.errorInbox = errorInbox;
        this.json = json;
        this.days = days;
    }

    @SingleFlight
    @Transactional
    public RegisterTodayDto today() {
        LocalDate day = days.today();
        RegisterExercise exercise = exercises.findByDay(day).orElseGet(() -> create(day));
        List<RegisterAttemptDto> attemptDtos = attempts.findByExerciseIdOrderByCreatedAtAsc(exercise.getId())
                .stream().map(this::toDto).toList();
        List<String> completed = attemptDtos.stream().map(RegisterAttemptDto::register).distinct().toList();
        return new RegisterTodayDto(day, toDto(exercise), attemptDtos, completed);
    }

    @SingleFlight
    @Transactional
    public RegisterTodayDto submit(RegisterAttemptRequest request) {
        LocalDate day = days.today();
        RegisterExercise exercise = exercises.findByDay(day).orElseGet(() -> create(day));
        String register = request.register().strip().toUpperCase(Locale.FRENCH);
        Map<String, String> variations = variations(exercise);
        RegisterFeedbackDto feedback = coach.feedback(exercise, register, request.text().strip(), variations);

        RegisterAttempt attempt = new RegisterAttempt();
        attempt.setExerciseId(exercise.getId());
        attempt.setDay(day);
        attempt.setRegister(register);
        attempt.setText(request.text().strip());
        attempt.setFeedbackJson(json.write(feedback));
        attempt.setCreatedAt(days.instant());
        attempts.save(attempt);
        errorInbox.recordAll("REGISTER", feedback.corrections(), request.text().strip());
        return today();
    }

    public long distinctRegisters(LocalDate day) {
        return attempts.countDistinctRegisters(day);
    }

    public long attemptCount(LocalDate day) {
        return attempts.countByDay(day);
    }

    private RegisterExercise create(LocalDate day) {
        String themeTitle = themes.titleFor(day);
        RegisterCatalog.Seed seed = RegisterCatalog.forDay(day.toEpochDay());
        String baseText = seed.baseText();
        String focus = seed.focus();
        Map<String, String> variations = new LinkedHashMap<>(seed.variations());

        String system = """
                Tu es professeur de français, spécialiste des registres de langue. Tu prépares un apprenant B2
                qui vise le C2. Tu rédiges un court texte de départ en registre neutre, puis trois réécritures
                fidèles au sens : argot (oral, familier, sans vulgarité), neutre et soutenu (C1/C2).
                Tu réponds UNIQUEMENT avec un objet JSON valide.
                """;
        String user = """
                Thème de la semaine : %s.
                Écris un texte de départ de 50 à 80 mots sur ce thème, puis ses trois réécritures.
                Format JSON :
                {"baseText":"...","focus":"le point de vocabulaire travaillé","argot":"...","neutre":"...","soutenu":"..."}
                """.formatted(themeTitle);
        var generated = llm.complete(system, user, RegisterPayload.class, false);
        if (generated.isPresent()) {
            RegisterPayload payload = generated.get();
            if (payload.baseText() != null && payload.argot() != null && payload.neutre() != null
                    && payload.soutenu() != null) {
                baseText = payload.baseText().strip();
                focus = payload.focus() == null || payload.focus().isBlank() ? focus : payload.focus().strip();
                variations.put("ARGOT", payload.argot().strip());
                variations.put("NEUTRE", payload.neutre().strip());
                variations.put("SOUTENU", payload.soutenu().strip());
            }
        }

        RegisterExercise exercise = new RegisterExercise();
        exercise.setDay(day);
        exercise.setBaseText(baseText);
        exercise.setFocus(focus);
        exercise.setVariationsJson(json.write(variations));
        exercise.setThemeTitle(themeTitle);
        exercise.setCreatedAt(days.instant());
        return exercises.save(exercise);
    }

    private Map<String, String> variations(RegisterExercise exercise) {
        Map<String, String> parsed = json.read(exercise.getVariationsJson(), Map.class, Map.of());
        Map<String, String> result = new LinkedHashMap<>();
        parsed.forEach((key, value) -> result.put(String.valueOf(key), String.valueOf(value)));
        return result;
    }

    private RegisterExerciseDto toDto(RegisterExercise exercise) {
        return new RegisterExerciseDto(
                exercise.getId(),
                exercise.getDay(),
                exercise.getBaseText(),
                exercise.getFocus(),
                exercise.getThemeTitle(),
                OPTIONS
        );
    }

    private RegisterAttemptDto toDto(RegisterAttempt attempt) {
        RegisterFeedbackDto feedback = json.read(attempt.getFeedbackJson(), RegisterFeedbackDto.class, null);
        return new RegisterAttemptDto(attempt.getId(), attempt.getRegister(), attempt.getText(),
                feedback, attempt.getCreatedAt());
    }

    public record RegisterPayload(String baseText, String focus, String argot, String neutre, String soutenu) {
    }
}

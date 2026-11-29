package com.frenchcoach.chat;

import com.frenchcoach.anki.ErrorInboxService;
import com.frenchcoach.common.DayService;
import com.frenchcoach.common.JsonStore;
import com.frenchcoach.common.SingleFlight;
import com.frenchcoach.common.correction.FrenchCorrector;
import com.frenchcoach.common.model.CorrectionDto;
import com.frenchcoach.common.model.VocabularyDto;
import com.frenchcoach.llm.LlmJsonService;
import com.frenchcoach.theme.ThemeDto;
import com.frenchcoach.theme.ThemeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class ChatService {

    private static final String USER = "USER";
    private static final String ASSISTANT = "ASSISTANT";

    private static final List<String> FALLBACK_REPLIES = List.of(
            "Ah ouais, je vois ce que tu veux dire. Et concrètement, ça se passe comment autour de toi ?",
            "Ça me parle. Perso, j'ai l'impression qu'on en parle beaucoup mais qu'on agit peu. Tu es d'accord ?",
            "Intéressant, tu m'apprends un truc. Qu'est-ce qui t'a fait penser à ça ?",
            "Je te suis. Et si tu devais convaincre quelqu'un qui pense le contraire, tu lui dirais quoi ?",
            "Pas faux. Ça change quoi dans ton quotidien, honnêtement ?",
            "Ok, je comprends mieux. Raconte-moi la dernière fois où tu as vécu ça.",
            "C'est vrai que c'est pas simple. Toi, tu ferais quoi à la place des gens concernés ?",
            "Ha, ça m'arrive aussi. Tu trouves que c'est une question de choix personnel ou de système ?",
            "Bonne remarque. Qu'est-ce qui te rend le plus optimiste là-dessus ?",
            "Je vois. Et dans cinq ans, tu penses que ça aura changé dans quel sens ?"
    );

    private final ChatMessageRepository repository;
    private final ThemeService themes;
    private final FrenchCorrector corrector;
    private final LlmJsonService llm;
    private final JsonStore json;
    private final ErrorInboxService errorInbox;
    private final DayService days;

    public ChatService(ChatMessageRepository repository,
                       ThemeService themes,
                       FrenchCorrector corrector,
                       LlmJsonService llm,
                       JsonStore json,
                       ErrorInboxService errorInbox,
                       DayService days) {
        this.repository = repository;
        this.themes = themes;
        this.corrector = corrector;
        this.llm = llm;
        this.json = json;
        this.errorInbox = errorInbox;
        this.days = days;
    }

    @SingleFlight
    @Transactional
    public ChatTodayDto today() {
        LocalDate day = days.today();
        List<ChatMessage> messages = repository.findByDayOrderByCreatedAtAsc(day);
        if (messages.isEmpty()) {
            messages = List.of(greeting(day));
        }
        String themeTitle = themes.titleFor(day);
        return new ChatTodayDto(day, themeTitle, messages.stream().map(this::toDto).toList());
    }

    @SingleFlight
    @Transactional
    public ChatSendResponse send(ChatSendRequest request) {
        LocalDate day = days.today();
        ThemeDto theme = themes.current();
        List<ChatMessage> history = repository.findByDayOrderByCreatedAtAsc(day);
        if (history.isEmpty()) {
            history = List.of(greeting(day));
        }

        String content = request.content().strip();
        ChatMessage userMessage = new ChatMessage();
        userMessage.setDay(day);
        userMessage.setRole(USER);
        userMessage.setContent(content);
        userMessage.setCorrectionsJson(json.write(List.of()));
        userMessage.setVocabularyJson(json.write(List.of()));
        userMessage.setCreatedAt(days.instant());
        repository.save(userMessage);

        CoachReply reply = coach(theme, history, content);

        // Corrections belong to the learner's message: the UI shows them right
        // under what was written, like a friend annotating your text.
        userMessage.setCorrectionsJson(json.write(reply.corrections()));
        repository.save(userMessage);

        ChatMessage assistantMessage = new ChatMessage();
        assistantMessage.setDay(day);
        assistantMessage.setRole(ASSISTANT);
        assistantMessage.setContent(reply.reply());
        assistantMessage.setCorrectionsJson(json.write(List.of()));
        assistantMessage.setVocabularyJson(json.write(reply.vocabulary()));
        assistantMessage.setCreatedAt(days.instant());
        repository.save(assistantMessage);

        int pending = errorInbox.recordAll("CHAT", reply.corrections(), content);

        return new ChatSendResponse(
                toDto(userMessage),
                toDto(assistantMessage),
                0,
                List.of(),
                pending);
    }

    public long userMessageCount(LocalDate day) {
        return repository.countByDayAndRole(day, USER);
    }

    private CoachReply coach(ThemeDto theme, List<ChatMessage> history, String content) {
        String system = """
                Tu es Léo, un ami francophone cultivé. Tu discutes avec un ami qui apprend le français (B2 vers C2).
                Tu parles comme dans une vraie conversation : ton naturel, chaleureux, parfois taquin, jamais professoral.
                Tu rebondis sur ce qu'il dit, tu donnes ton avis ou une anecdote courte, puis tu poses UNE question concrète.
                Tu restes sur le thème de la semaine sans le réciter ni faire un cours.
                Tes réponses font 1 à 3 phrases maximum. Pas de listes, pas de titres, pas de formule d'exercice.
                Tu ne parles JAMAIS des corrections dans "reply" : elles vont uniquement dans le tableau "corrections".
                Corrige seulement les erreurs réelles (grammaire, lexique, orthographe, registre involontaire),
                avec bienveillance et précision. Si le message est correct, "corrections" est vide.
                Tu peux proposer 0 à 2 expressions utiles du thème dans "vocabulary".
                Tu réponds UNIQUEMENT avec un objet JSON valide :
                {"reply": "ta réponse naturelle", "corrections": [{"original": "extrait fautif", "corrected": "version corrigée", "type": "grammaire|vocabulaire|orthographe|registre", "explanation": "explication courte en français"}], "vocabulary": [{"term": "expression utile", "translation": "traduction anglaise", "example": "une phrase d'exemple"}]}
                """;

        StringBuilder transcript = new StringBuilder();
        List<ChatMessage> recent = history.size() > 12 ? history.subList(history.size() - 12, history.size()) : history;
        for (ChatMessage message : recent) {
            transcript.append(USER.equals(message.getRole()) ? "Ami : " : "Léo : ")
                    .append(truncate(message.getContent(), 600)).append('\n');
        }
        String user = """
                Thème de la semaine : %s
                Mots-clés du thème : %s
                Conversation récente :
                %s
                Nouveau message de l'ami : %s
                """.formatted(
                theme.title(),
                String.join(", ", theme.keywords()),
                transcript,
                content);

        var generated = llm.complete(system, user, CoachPayload.class, false);
        if (generated.isPresent() && generated.get().reply() != null && !generated.get().reply().isBlank()) {
            CoachPayload payload = generated.get();
            List<CorrectionDto> corrections = payload.corrections() == null ? List.of() : payload.corrections();
            List<VocabularyDto> vocabulary = payload.vocabulary() == null ? List.of() : payload.vocabulary();
            return new CoachReply(payload.reply().strip(), corrections, vocabulary);
        }

        FrenchCorrector.Analysis analysis = corrector.analyze(content, false);
        String reply = FALLBACK_REPLIES.get(Math.floorMod(history.size(), FALLBACK_REPLIES.size()));
        return new CoachReply(reply, analysis.corrections(), List.of());
    }

    private ChatMessage greeting(LocalDate day) {
        String themeTitle = themes.titleFor(day);
        ChatMessage message = new ChatMessage();
        message.setDay(day);
        message.setRole(ASSISTANT);
        message.setContent("Hey ! Cette semaine, on parle de « " + themeTitle
                + " ». Ça t'inspire quoi ? Raconte-moi un truc que tu as vu, lu ou vécu là-dessus.");
        message.setCorrectionsJson(json.write(List.of()));
        message.setVocabularyJson(json.write(List.of()));
        message.setCreatedAt(days.instant());
        return repository.save(message);
    }

    private ChatMessageDto toDto(ChatMessage message) {
        return new ChatMessageDto(
                message.getId(),
                message.getRole(),
                message.getContent(),
                json.readList(message.getCorrectionsJson(), CorrectionDto.class),
                json.readList(message.getVocabularyJson(), VocabularyDto.class),
                message.getCreatedAt()
        );
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return "";
        }
        String trimmed = value.strip();
        return trimmed.length() <= max ? trimmed : trimmed.substring(0, max - 1).strip() + "…";
    }

    private record CoachReply(String reply, List<CorrectionDto> corrections, List<VocabularyDto> vocabulary) {
    }

    public record CoachPayload(String reply, List<CorrectionDto> corrections, List<VocabularyDto> vocabulary) {
    }
}

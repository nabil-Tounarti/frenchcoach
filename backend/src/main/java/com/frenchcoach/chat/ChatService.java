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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    private static final String USER = "USER";
    private static final String ASSISTANT = "ASSISTANT";

    private static final List<String> FALLBACK_REPLIES = List.of(
            "Ah ouais, je vois ce que tu veux dire. Et toi, tu en penses quoi, honnêtement ?",
            "Franchement, ça me parle. Qu'est-ce qui t'a marqué là-dedans ?",
            "C'est clair. Et autour de toi, les gens en parlent comment ?",
            "Pas faux. Tu aurais un exemple concret à me raconter ?",
            "Ha, intéressant. Et si tu devais convaincre quelqu'un qui pense le contraire, tu lui dirais quoi ?",
            "Je vois. Ça change quoi dans ton quotidien, concrètement ?",
            "Bonne question. Perso, j'ai l'impression que ça dépend des gens. Et toi ?",
            "Ok, je te suis. Raconte-moi la dernière fois où tu as vu ça."
    );

    private final ChatMessageRepository repository;
    private final ThemeService themes;
    private final LlmJsonService llm;
    private final JsonStore json;
    private final ErrorInboxService errorInbox;
    private final DayService days;
    private final ChatPrompt chatPrompt;
    private final FrenchCorrector corrector;

    public ChatService(ChatMessageRepository repository,
                       ThemeService themes,
                       LlmJsonService llm,
                       JsonStore json,
                       ErrorInboxService errorInbox,
                       DayService days,
                       ChatPrompt chatPrompt,
                       FrenchCorrector corrector) {
        this.repository = repository;
        this.themes = themes;
        this.llm = llm;
        this.json = json;
        this.errorInbox = errorInbox;
        this.days = days;
        this.chatPrompt = chatPrompt;
        this.corrector = corrector;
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
    public ChatTodayDto restart() {
        LocalDate day = days.today();
        repository.deleteByDay(day);
        List<ChatMessage> messages = List.of(greeting(day));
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
        // Determine if this is a new conversation (only greeting) or continuation
        boolean isNewConversation = history.size() <= 1;
        String system = isNewConversation
                ? chatPrompt.buildNewConversationPrompt(theme)
                : chatPrompt.buildContinuationPrompt(theme);

        // Optimize token usage: limit history to last 6 messages for better context focus
        StringBuilder transcript = new StringBuilder();
        List<ChatMessage> recent = history.size() > 6 ? history.subList(history.size() - 6, history.size()) : history;
        for (ChatMessage message : recent) {
            transcript.append(USER.equals(message.getRole()) ? "Ami : " : "Léo : ")
                    .append(truncate(message.getContent(), 300)).append('\n');
        }

        String user = chatPrompt.buildUserMessage(theme, transcript.toString(), content);

        // Use quality model for chat to get better contextual understanding
        var generated = llm.complete(system, user, CoachPayload.class, true);
        if (generated.isPresent() && generated.get().reply() != null && !generated.get().reply().isBlank()) {
            CoachPayload payload = generated.get();
            List<CorrectionDto> corrections = new ArrayList<>(
                    payload.corrections() == null ? List.of() : payload.corrections());
            // The LLM sometimes ignores small accents/apostrophes. Add the
            // deterministic catches that it did not already cover.
            for (CorrectionDto local : corrector.analyze(content, false).corrections()) {
                boolean covered = corrections.stream().anyMatch(existing ->
                        overlaps(existing.original(), local.original()));
                if (!covered) {
                    corrections.add(local);
                }
            }
            List<VocabularyDto> vocabulary = payload.vocabulary() == null ? List.of() : payload.vocabulary();
            return new CoachReply(plainText(payload.reply()), corrections, vocabulary);
        }

        // Offline mode: keep the conversation going with a natural friend-like
        // reply and rule-based corrections, so the app stays usable without a key.
        log.warn("LLM unavailable for chat; using local fallback reply.");
        FrenchCorrector.Analysis analysis = corrector.analyze(content, false);
        String reply = FALLBACK_REPLIES.get(Math.floorMod(history.size(), FALLBACK_REPLIES.size()));
        return new CoachReply(reply, analysis.corrections(), List.of());
    }

    private ChatMessage greeting(LocalDate day) {
        String themeTitle = themes.titleFor(day);
        String greeting = "Salut ! Cette semaine on cause de « " + themeTitle + " ». "
                + "J'ai plein de trucs à te raconter là-dessus. T'as envie de parler de quoi ?";
        ChatMessage message = new ChatMessage();
        message.setDay(day);
        message.setRole(ASSISTANT);
        message.setContent(greeting);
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

    /**
     * LLMs sometimes slip Markdown into a supposedly casual chat reply. Strip it
     * so the bubble always reads like a text message, never like a document.
     */
    private String plainText(String reply) {
        if (reply == null) {
            return "";
        }
        return reply
                .replaceAll("\\*\\*(.+?)\\*\\*", "$1")
                .replaceAll("__(.+?)__", "$1")
                .replaceAll("(?m)^#{1,6}\\s*", "")
                .replaceAll("\\*(\\S(?:.*?\\S)?)\\*", "$1")
                .replaceAll("_(\\S(?:.*?\\S)?)_", "$1")
                .replaceAll("`([^`]+)`", "$1")
                .replaceAll("(?m)^\\s*[-*]\\s+", "")
                .replaceAll("\\[([^\\]]+)]\\([^)]*\\)", "$1")
                .strip();
    }

    private boolean overlaps(String left, String right) {
        if (left == null || right == null) {
            return false;
        }
        String a = left.strip().toLowerCase(Locale.FRENCH);
        String b = right.strip().toLowerCase(Locale.FRENCH);
        return !a.isEmpty() && !b.isEmpty() && (a.contains(b) || b.contains(a));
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

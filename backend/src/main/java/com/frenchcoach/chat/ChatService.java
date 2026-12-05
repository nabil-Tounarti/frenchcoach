package com.frenchcoach.chat;

import com.frenchcoach.anki.ErrorInboxService;
import com.frenchcoach.common.DayService;
import com.frenchcoach.common.JsonStore;
import com.frenchcoach.common.SingleFlight;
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
import java.util.List;

@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    private static final String USER = "USER";
    private static final String ASSISTANT = "ASSISTANT";

    private final ChatMessageRepository repository;
    private final ThemeService themes;
    private final LlmJsonService llm;
    private final JsonStore json;
    private final ErrorInboxService errorInbox;
    private final DayService days;
    private final ChatPrompt chatPrompt;

    public ChatService(ChatMessageRepository repository,
                       ThemeService themes,
                       LlmJsonService llm,
                       JsonStore json,
                       ErrorInboxService errorInbox,
                       DayService days,
                       ChatPrompt chatPrompt) {
        this.repository = repository;
        this.themes = themes;
        this.llm = llm;
        this.json = json;
        this.errorInbox = errorInbox;
        this.days = days;
        this.chatPrompt = chatPrompt;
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
            List<CorrectionDto> corrections = payload.corrections() == null ? List.of() : payload.corrections();
            List<VocabularyDto> vocabulary = payload.vocabulary() == null ? List.of() : payload.vocabulary();
            return new CoachReply(payload.reply().strip(), corrections, vocabulary);
        }

        // No fallback - throw exception so user knows LLM is not working
        log.error("LLM failed to generate chat response. Check GEMINI_API_KEY configuration.");
        throw new RuntimeException("Le coach IA n'est pas disponible. Vérifiez la configuration de l'API.");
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

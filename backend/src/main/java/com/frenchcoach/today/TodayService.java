package com.frenchcoach.today;

import com.frenchcoach.anki.AnkiService;
import com.frenchcoach.anki.AnkiStatsDto;
import com.frenchcoach.chat.ChatMessageRepository;
import com.frenchcoach.chunks.ChunkRepository;
import com.frenchcoach.common.DayService;
import com.frenchcoach.common.JsonStore;
import com.frenchcoach.fluency.FluencyAttempt;
import com.frenchcoach.fluency.FluencyAttemptRepository;
import com.frenchcoach.register.RegisterAttemptRepository;
import com.frenchcoach.theme.ThemeService;
import com.frenchcoach.writing.WritingFeedbackDto;
import com.frenchcoach.writing.WritingSubmission;
import com.frenchcoach.writing.WritingSubmissionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class TodayService {

    private final ThemeService themes;
    private final FluencyAttemptRepository fluencyAttempts;
    private final ChatMessageRepository chatMessages;
    private final WritingSubmissionRepository writingSubmissions;
    private final ChunkRepository chunks;
    private final RegisterAttemptRepository registerAttempts;
    private final AnkiService anki;
    private final ActivityRepository activity;
    private final JsonStore json;
    private final DayService days;

    public TodayService(ThemeService themes,
                        FluencyAttemptRepository fluencyAttempts,
                        ChatMessageRepository chatMessages,
                        WritingSubmissionRepository writingSubmissions,
                        ChunkRepository chunks,
                        RegisterAttemptRepository registerAttempts,
                        AnkiService anki,
                        ActivityRepository activity,
                        JsonStore json,
                        DayService days) {
        this.themes = themes;
        this.fluencyAttempts = fluencyAttempts;
        this.chatMessages = chatMessages;
        this.writingSubmissions = writingSubmissions;
        this.chunks = chunks;
        this.registerAttempts = registerAttempts;
        this.anki = anki;
        this.activity = activity;
        this.json = json;
        this.days = days;
    }

    @Transactional(readOnly = true)
    public TodayDto today() {
        LocalDate day = days.today();
        AnkiStatsDto ankiStats = anki.stats(day);

        long fluencyCount = fluencyAttempts.countByDay(day);
        Integer bestWpm = fluencyAttempts.findByDay(day).stream()
                .map(FluencyAttempt::getWpm).max(Integer::compareTo).orElse(null);
        List<ProgressItemDto> progress = new ArrayList<>();
        progress.add(new ProgressItemDto(
                "fluency", "Fluence 4/3/2", "/fluency",
                fluencyCount >= 3,
                fluencyCount + "/3 passages" + (bestWpm == null ? "" : " · " + bestWpm + " mots/min"),
                (int) Math.min(100, Math.round(fluencyCount * 100.0 / 3))));

        long chatCount = chatMessages.countByDayAndRole(day, "USER");
        progress.add(new ProgressItemDto(
                "chat", "Chat avec Léo", "/chat",
                chatCount >= 3,
                chatCount + "/3 messages",
                (int) Math.min(100, Math.round(chatCount * 100.0 / 3))));

        List<WritingSubmission> submissions = writingSubmissions.findByDay(day);
        Integer bestScore = submissions.stream()
                .map(s -> json.read(s.getFeedbackJson(), WritingFeedbackDto.class, null))
                .filter(f -> f != null)
                .map(WritingFeedbackDto::score)
                .max(Integer::compareTo)
                .orElse(null);
        progress.add(new ProgressItemDto(
                "writing", "Écriture du jour", "/writing",
                !submissions.isEmpty(),
                submissions.isEmpty()
                        ? "Aucune version"
                        : submissions.size() + " version(s)" + (bestScore == null ? "" : " · meilleur score " + bestScore),
                submissions.isEmpty() ? 0 : 100));

        long addedChunks = chunks.countByDayAndAddedToAnkiTrue(day);
        int totalChunks = Math.max(12, chunks.findByDayOrderByIdxAsc(day).size());
        progress.add(new ProgressItemDto(
                "chunks", "Chunks du jour", "/chunks",
                addedChunks >= 3,
                addedChunks + "/" + totalChunks + " ajoutés à Anki",
                (int) Math.min(100, Math.round(addedChunks * 100.0 / 3))));

        long registers = registerAttempts.countDistinctRegisters(day);
        progress.add(new ProgressItemDto(
                "register", "Jeux de registre", "/register",
                registers >= 3,
                registers + "/3 registres explorés",
                (int) Math.min(100, Math.round(registers * 100.0 / 3))));

        progress.add(new ProgressItemDto(
                "anki", "Révisions Anki", "/anki",
                ankiStats.due() == 0,
                ankiStats.due() == 0
                        ? "Tout est révisé"
                        : ankiStats.due() + " carte(s) à réviser · " + ankiStats.reviewedToday() + " faite(s)",
                ankiStats.due() == 0 ? 100 : (ankiStats.reviewedToday() > 0 ? 50 : 0)));

        int completed = (int) progress.stream().filter(ProgressItemDto::done).count();
        return new TodayDto(
                day,
                days.frenchDate(day),
                themes.current(),
                progress,
                completed,
                progress.size(),
                streak(day),
                ankiStats
        );
    }

    private int streak(LocalDate today) {
        Set<LocalDate> activeDays = new HashSet<>(activity.activityDays());
        if (activeDays.isEmpty()) {
            return 0;
        }
        LocalDate cursor = activeDays.contains(today) ? today : today.minusDays(1);
        if (!activeDays.contains(cursor)) {
            return 0;
        }
        int streak = 0;
        while (activeDays.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }
}

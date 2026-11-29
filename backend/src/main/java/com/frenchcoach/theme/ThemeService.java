package com.frenchcoach.theme;

import com.frenchcoach.common.SingleFlight;
import com.frenchcoach.common.DayService;
import com.frenchcoach.common.JsonStore;
import com.frenchcoach.llm.LlmJsonService;
import com.frenchcoach.news.NewsArticle;
import com.frenchcoach.news.NewsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class ThemeService {

    private final WeeklyThemeRepository repository;
    private final NewsService newsService;
    private final LlmJsonService llm;
    private final JsonStore json;
    private final DayService days;

    public ThemeService(WeeklyThemeRepository repository,
                        NewsService newsService,
                        LlmJsonService llm,
                        JsonStore json,
                        DayService days) {
        this.repository = repository;
        this.newsService = newsService;
        this.llm = llm;
        this.json = json;
        this.days = days;
    }

    @SingleFlight
    @Transactional
    public ThemeDto current() {
        return ensure(days.today(), false);
    }

    @SingleFlight
    @Transactional
    public ThemeDto regenerate() {
        return ensure(days.today(), true);
    }

    public String titleFor(LocalDate day) {
        return repository.findByWeekKey(days.weekKey(day))
                .map(WeeklyTheme::getTitle)
                .orElseGet(() -> ThemeCatalog.forDate(day).title());
    }

    @Transactional
    public ThemeDto ensure(LocalDate day, boolean force) {
        String weekKey = days.weekKey(day);
        Optional<WeeklyTheme> existing = repository.findByWeekKey(weekKey);
        if (existing.isPresent() && !force) {
            return toDto(existing.get());
        }
        WeeklyTheme theme = existing.orElseGet(WeeklyTheme::new);
        theme.setWeekKey(weekKey);
        theme.setWeekStart(days.weekStart(day));
        if (theme.getCreatedAt() == null) {
            theme.setCreatedAt(days.instant());
        }

        ThemeCatalog.SeedTheme seed = ThemeCatalog.forDate(day);
        List<NewsArticle> headlines = newsService.headlines();

        Optional<ThemePayload> generated = generate(day, seed, headlines);
        if (generated.isPresent()) {
            ThemePayload payload = generated.get();
            theme.setTitle(payload.title());
            theme.setSummary(payload.summary());
            theme.setKeywordsJson(json.write(payload.keywords() == null ? List.of() : payload.keywords()));
            theme.setArticlesJson(json.write(payload.articles() == null ? List.of() : payload.articles()));
            theme.setGeneratedByLlm(true);
        } else {
            theme.setTitle(seed.title());
            theme.setSummary(seed.summary());
            theme.setKeywordsJson(json.write(seed.keywords()));
            List<ArticleDto> articles = seed.articles().stream()
                    .map(a -> new ArticleDto(a.title(), a.source(), a.url(), a.summary()))
                    .toList();
            theme.setArticlesJson(json.write(articles));
            theme.setGeneratedByLlm(false);
        }
        repository.save(theme);
        return toDto(theme);
    }

    private Optional<ThemePayload> generate(LocalDate day, ThemeCatalog.SeedTheme seed, List<NewsArticle> headlines) {
        StringBuilder news = new StringBuilder();
        for (NewsArticle article : headlines) {
            news.append("- ").append(article.title());
            if (!article.description().isBlank()) {
                news.append(" : ").append(article.description());
            }
            news.append('\n');
        }
        if (news.isEmpty()) {
            news.append("(aucune actualité disponible, appuie-toi sur ta culture générale)\n");
        }
        String system = """
                Tu es un professeur de français pour un apprenant de niveau B2 qui vise un niveau C2.
                Tu conçois un thème hebdomadaire stimulant, ancré dans l'actualité, propice au débat et au travail
                de la langue (lexique précis, nuances, registres).
                Tu réponds UNIQUEMENT avec un objet JSON valide, sans commentaire, sans balise Markdown.
                """;
        String user = """
                Date de la semaine : %s (semaine %s).
                Thème de secours (si l'actualité ne t'inspire pas) : %s.

                Titres d'actualité disponibles :
                %s

                Produis un thème hebdomadaire en français avec exactement cette structure :
                {
                  "title": "titre accrocheur de 8 à 14 mots",
                  "summary": "3 à 4 phrases qui présentent les enjeux et pourquoi le thème est intéressant pour un apprenant B2-C2",
                  "keywords": ["10 à 14 expressions ou mots-clés utiles, en français, avec déterminant si pertinent"],
                  "articles": [
                    {"title": "titre de l'article", "source": "Le Monde", "url": "https://...", "summary": "une phrase"}
                  ]
                }
                Les articles doivent être réels et issus des titres fournis. Donne 3 articles maximum.
                """.formatted(days.frenchDate(day), days.weekKey(day), seed.title(), news);
        return llm.complete(system, user, ThemePayload.class, true);
    }

    private ThemeDto toDto(WeeklyTheme theme) {
        List<String> keywords = json.readList(theme.getKeywordsJson(), String.class);
        List<ArticleDto> articles = json.readList(theme.getArticlesJson(), ArticleDto.class);
        List<String> headlines = newsService.headlines().stream()
                .limit(5)
                .map(NewsArticle::title)
                .toList();
        return new ThemeDto(
                theme.getId(),
                theme.getWeekKey(),
                theme.getWeekStart(),
                theme.getTitle(),
                theme.getSummary(),
                keywords,
                articles,
                headlines,
                theme.isGeneratedByLlm()
        );
    }

    public record ThemePayload(String title, String summary, List<String> keywords, List<ArticleDto> articles) {
    }
}

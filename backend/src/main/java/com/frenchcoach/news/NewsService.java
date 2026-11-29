package com.frenchcoach.news;

import com.frenchcoach.common.AppProperties;
import com.frenchcoach.common.TextUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class NewsService {

    private static final Logger log = LoggerFactory.getLogger(NewsService.class);
    private static final Duration CACHE_TTL = Duration.ofMinutes(30);

    private final AppProperties properties;
    private final RestClient client;

    private List<NewsArticle> cache = List.of();
    private Instant cachedAt = Instant.EPOCH;

    public NewsService(AppProperties properties) {
        this.properties = properties;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(6));
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.client = RestClient.builder().requestFactory(factory).build();
    }

    public synchronized List<NewsArticle> headlines() {
        if (!cache.isEmpty() && cachedAt.plus(CACHE_TTL).isAfter(Instant.now())) {
            return cache;
        }
        List<NewsArticle> articles = new ArrayList<>();
        for (String feed : properties.getNews().getFeeds()) {
            try {
                byte[] xml = client.get().uri(feed).retrieve().body(byte[].class);
                if (xml != null) {
                    articles.addAll(parse(xml, sourceName(feed)));
                }
            } catch (Exception e) {
                log.info("News feed unavailable ({}): {}", feed, e.getMessage());
            }
        }
        List<NewsArticle> deduped = dedupe(articles);
        if (!deduped.isEmpty()) {
            cache = deduped;
            cachedAt = Instant.now();
        }
        return cache;
    }

    private List<NewsArticle> parse(byte[] xml, String source) {
        List<NewsArticle> result = new ArrayList<>();
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setExpandEntityReferences(false);
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document document = builder.parse(new ByteArrayInputStream(xml));
            NodeList items = document.getElementsByTagName("item");
            for (int i = 0; i < items.getLength() && result.size() < 12; i++) {
                Element item = (Element) items.item(i);
                String title = TextUtil.stripHtml(text(item, "title"));
                String description = TextUtil.stripHtml(text(item, "description"));
                String link = text(item, "link").trim();
                if (!title.isBlank()) {
                    result.add(new NewsArticle(title, TextUtil.truncate(description, 260), link, source));
                }
            }
        } catch (Exception e) {
            log.info("Unable to parse feed {}: {}", source, e.getMessage());
        }
        return result;
    }

    private String text(Element item, String tag) {
        NodeList nodes = item.getElementsByTagName(tag);
        return nodes.getLength() == 0 ? "" : nodes.item(0).getTextContent();
    }

    private String sourceName(String feed) {
        if (feed.contains("lemonde.fr")) {
            return "Le Monde";
        }
        try {
            return java.net.URI.create(feed).getHost();
        } catch (Exception e) {
            return "Actualités";
        }
    }

    private List<NewsArticle> dedupe(List<NewsArticle> articles) {
        Set<String> seen = new LinkedHashSet<>();
        List<NewsArticle> result = new ArrayList<>();
        for (NewsArticle article : articles) {
            String key = article.title().toLowerCase();
            if (seen.add(key)) {
                result.add(article);
            }
        }
        return result;
    }
}

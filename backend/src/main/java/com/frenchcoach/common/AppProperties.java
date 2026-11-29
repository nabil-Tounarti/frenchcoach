package com.frenchcoach.common;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String timezone = "Europe/Paris";
    private String corsOrigins = "http://localhost:4200";
    private News news = new News();

    public String getTimezone() {
        return timezone;
    }

    public void setTimezone(String timezone) {
        this.timezone = timezone;
    }

    public String getCorsOrigins() {
        return corsOrigins;
    }

    public void setCorsOrigins(String corsOrigins) {
        this.corsOrigins = corsOrigins;
    }

    public News getNews() {
        return news;
    }

    public void setNews(News news) {
        this.news = news;
    }

    public static class News {
        private List<String> feeds = new ArrayList<>();

        public List<String> getFeeds() {
            return feeds;
        }

        public void setFeeds(List<String> feeds) {
            this.feeds = feeds;
        }
    }
}

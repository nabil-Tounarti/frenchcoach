package com.frenchcoach.chat;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "chat_messages")
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "practice_day", nullable = false)
    private LocalDate day;

    @Column(nullable = false, length = 20)
    private String role;

    @Lob
    private String content;

    @Lob
    private String correctionsJson;

    @Lob
    private String vocabularyJson;

    private Instant createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDate getDay() {
        return day;
    }

    public void setDay(LocalDate day) {
        this.day = day;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getCorrectionsJson() {
        return correctionsJson;
    }

    public void setCorrectionsJson(String correctionsJson) {
        this.correctionsJson = correctionsJson;
    }

    public String getVocabularyJson() {
        return vocabularyJson;
    }

    public void setVocabularyJson(String vocabularyJson) {
        this.vocabularyJson = vocabularyJson;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}

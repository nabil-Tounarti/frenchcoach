package com.frenchcoach.anki;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Central error inbox. Every service reports its corrections here instead of
 * silently creating flashcards. The learner decides what enters the deck, and
 * Anki enriches the card with the right answer, an explanation, an example and
 * synonyms.
 */
@Entity
@Table(name = "anki_error_inbox")
public class ErrorEntry {

    public static final String PENDING = "PENDING";
    public static final String ADDED = "ADDED";
    public static final String DISMISSED = "DISMISSED";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 40)
    private String source;

    @Column(nullable = false, length = 1000)
    private String original;

    @Column(nullable = false, length = 1000)
    private String corrected;

    @Lob
    private String explanation;

    @Lob
    private String context;

    @Column(length = 60)
    private String type;

    @Column(nullable = false, length = 20)
    private String status = PENDING;

    private Long cardId;

    @Column(name = "error_day")
    private LocalDate errorDay;

    private Instant createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getOriginal() {
        return original;
    }

    public void setOriginal(String original) {
        this.original = original;
    }

    public String getCorrected() {
        return corrected;
    }

    public void setCorrected(String corrected) {
        this.corrected = corrected;
    }

    public String getExplanation() {
        return explanation;
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }

    public String getContext() {
        return context;
    }

    public void setContext(String context) {
        this.context = context;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Long getCardId() {
        return cardId;
    }

    public void setCardId(Long cardId) {
        this.cardId = cardId;
    }

    public LocalDate getErrorDay() {
        return errorDay;
    }

    public void setErrorDay(LocalDate errorDay) {
        this.errorDay = errorDay;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}

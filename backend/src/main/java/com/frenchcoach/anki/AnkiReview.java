package com.frenchcoach.anki;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "anki_reviews")
public class AnkiReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long cardId;

    @Column(name = "practice_day", nullable = false)
    private LocalDate day;

    private int quality;

    private int previousInterval;

    private int newInterval;

    private double previousEase;

    private double newEase;

    private Instant reviewedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getCardId() {
        return cardId;
    }

    public void setCardId(Long cardId) {
        this.cardId = cardId;
    }

    public LocalDate getDay() {
        return day;
    }

    public void setDay(LocalDate day) {
        this.day = day;
    }

    public int getQuality() {
        return quality;
    }

    public void setQuality(int quality) {
        this.quality = quality;
    }

    public int getPreviousInterval() {
        return previousInterval;
    }

    public void setPreviousInterval(int previousInterval) {
        this.previousInterval = previousInterval;
    }

    public int getNewInterval() {
        return newInterval;
    }

    public void setNewInterval(int newInterval) {
        this.newInterval = newInterval;
    }

    public double getPreviousEase() {
        return previousEase;
    }

    public void setPreviousEase(double previousEase) {
        this.previousEase = previousEase;
    }

    public double getNewEase() {
        return newEase;
    }

    public void setNewEase(double newEase) {
        this.newEase = newEase;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(Instant reviewedAt) {
        this.reviewedAt = reviewedAt;
    }
}

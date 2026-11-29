package com.frenchcoach.anki;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public interface AnkiReviewRepository extends JpaRepository<AnkiReview, Long> {

    long countByDay(LocalDate day);

    List<AnkiReview> findByCardIdOrderByReviewedAtDesc(Long cardId);

    long countByReviewedAtAfter(Instant instant);

    long countByReviewedAtAfterAndQualityGreaterThanEqual(Instant instant, int quality);
}

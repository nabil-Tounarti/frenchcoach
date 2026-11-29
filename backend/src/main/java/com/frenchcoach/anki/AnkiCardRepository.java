package com.frenchcoach.anki;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AnkiCardRepository extends JpaRepository<AnkiCard, Long> {

    List<AnkiCard> findByDueDateLessThanEqualOrderByDueDateAsc(LocalDate day);

    List<AnkiCard> findAllByOrderByDueDateAsc();

    long countByDueDateLessThanEqual(LocalDate day);

    long countByCreatedAtGreaterThanEqual(Instant instant);

    Optional<AnkiCard> findFirstByFrontIgnoreCase(String front);
}

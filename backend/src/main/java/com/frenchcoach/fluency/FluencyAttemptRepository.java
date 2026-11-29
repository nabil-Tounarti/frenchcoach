package com.frenchcoach.fluency;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface FluencyAttemptRepository extends JpaRepository<FluencyAttempt, Long> {

    List<FluencyAttempt> findByExerciseIdOrderByCreatedAtAsc(Long exerciseId);

    List<FluencyAttempt> findByDay(LocalDate day);

    long countByDay(LocalDate day);
}

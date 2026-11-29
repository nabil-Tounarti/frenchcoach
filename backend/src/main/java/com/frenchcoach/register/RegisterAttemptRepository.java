package com.frenchcoach.register;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface RegisterAttemptRepository extends JpaRepository<RegisterAttempt, Long> {

    List<RegisterAttempt> findByExerciseIdOrderByCreatedAtAsc(Long exerciseId);

    long countByDay(LocalDate day);

    @Query("select count(distinct a.register) from RegisterAttempt a where a.day = :day")
    long countDistinctRegisters(@Param("day") LocalDate day);
}

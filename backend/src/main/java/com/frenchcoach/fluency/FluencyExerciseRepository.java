package com.frenchcoach.fluency;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface FluencyExerciseRepository extends JpaRepository<FluencyExercise, Long> {

    Optional<FluencyExercise> findByDay(LocalDate day);
}

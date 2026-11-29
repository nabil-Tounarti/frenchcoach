package com.frenchcoach.register;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RegisterExerciseRepository extends JpaRepository<RegisterExercise, Long> {

    Optional<RegisterExercise> findByDay(LocalDate day);
}

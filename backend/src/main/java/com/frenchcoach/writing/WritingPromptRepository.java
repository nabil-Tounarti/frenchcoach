package com.frenchcoach.writing;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface WritingPromptRepository extends JpaRepository<WritingPrompt, Long> {

    Optional<WritingPrompt> findByDay(LocalDate day);
}

package com.frenchcoach.writing;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface WritingSubmissionRepository extends JpaRepository<WritingSubmission, Long> {

    List<WritingSubmission> findByPromptIdOrderByCreatedAtAsc(Long promptId);

    long countByDay(LocalDate day);

    List<WritingSubmission> findByDay(LocalDate day);
}

package com.frenchcoach.anki;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ErrorEntryRepository extends JpaRepository<ErrorEntry, Long> {

    List<ErrorEntry> findByStatusOrderByCreatedAtDesc(String status);

    long countByStatus(String status);
}

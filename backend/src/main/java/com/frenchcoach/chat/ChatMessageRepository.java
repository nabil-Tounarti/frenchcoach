package com.frenchcoach.chat;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage> findByDayOrderByCreatedAtAsc(LocalDate day);

    long countByDayAndRole(LocalDate day, String role);
}

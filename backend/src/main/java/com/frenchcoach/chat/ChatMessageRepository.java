package com.frenchcoach.chat;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage> findByDayOrderByCreatedAtAsc(LocalDate day);

    long countByDayAndRole(LocalDate day, String role);

    @Modifying
    @Query("DELETE FROM ChatMessage m WHERE m.day = :day")
    void deleteByDay(@Param("day") LocalDate day);
}

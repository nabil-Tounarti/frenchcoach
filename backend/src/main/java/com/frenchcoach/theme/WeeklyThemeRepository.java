package com.frenchcoach.theme;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface WeeklyThemeRepository extends JpaRepository<WeeklyTheme, Long> {

    Optional<WeeklyTheme> findByWeekKey(String weekKey);
}

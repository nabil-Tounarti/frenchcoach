package com.frenchcoach.today;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public class ActivityRepository {

    private final JdbcTemplate jdbc;

    public ActivityRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<LocalDate> activityDays() {
        String sql = """
                select distinct practice_day from (
                    select practice_day from fluency_attempts
                    union all select practice_day from register_attempts
                    union all select practice_day from writing_submissions
                    union all select practice_day from chat_messages where role = 'USER'
                    union all select practice_day from anki_reviews
                ) activity
                order by practice_day desc
                """;
        return jdbc.query(sql, (rs, rowNum) -> rs.getDate("practice_day").toLocalDate());
    }
}

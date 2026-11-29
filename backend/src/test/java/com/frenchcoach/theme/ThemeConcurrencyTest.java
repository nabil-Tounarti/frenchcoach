package com.frenchcoach.theme;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Reproduces the first-load race: the Angular shell and the dashboard both
 * request /api/today at the same time, which used to create the weekly theme
 * twice and violate the unique week_key constraint.
 */
@SpringBootTest
@ActiveProfiles("test")
class ThemeConcurrencyTest {

    @Autowired
    private ThemeService themes;

    @Autowired
    private WeeklyThemeRepository repository;

    @Test
    void concurrentFirstLoadCreatesASingleTheme() throws Exception {
        repository.deleteAll();

        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Long>> futures = new ArrayList<>();
        try {
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    start.await(5, TimeUnit.SECONDS);
                    return themes.current().id();
                }));
            }
            start.countDown();

            Set<Long> ids = new HashSet<>();
            for (Future<Long> future : futures) {
                ids.add(future.get(30, TimeUnit.SECONDS));
            }

            assertThat(ids).hasSize(1);
            assertThat(repository.count()).isEqualTo(1);
        } finally {
            pool.shutdownNow();
        }
    }
}

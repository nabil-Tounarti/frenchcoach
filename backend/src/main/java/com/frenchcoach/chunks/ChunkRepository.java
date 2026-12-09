package com.frenchcoach.chunks;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ChunkRepository extends JpaRepository<Chunk, Long> {

    List<Chunk> findByDayOrderByIdxAsc(LocalDate day);

    long countByDay(LocalDate day);

    Optional<Chunk> findByDayAndIdx(LocalDate day, int idx);

    long countByDayAndAddedToAnkiTrue(LocalDate day);
}

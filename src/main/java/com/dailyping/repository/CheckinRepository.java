package com.dailyping.repository;

import com.dailyping.model.Checkin;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CheckinRepository extends JpaRepository<Checkin, Long> {
    Optional<Checkin> findByParentIdAndCheckinDate(Long parentId, LocalDate date);
    List<Checkin> findByParentIdOrderByCheckinDateDesc(Long parentId);
    List<Checkin> findByParentIdAndCheckinDateBetweenOrderByCheckinDateAsc(Long parentId, LocalDate start, LocalDate end);
    long countByParentIdAndCheckinDateBetween(Long parentId, LocalDate start, LocalDate end);
}

package com.dailyping.repository;

import com.dailyping.model.Parent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ParentRepository extends JpaRepository<Parent, Long> {
    Optional<Parent> findByCheckinToken(String checkinToken);
    List<Parent> findByFamilyId(Long familyId);
}

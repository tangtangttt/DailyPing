package com.dailyping.repository;

import com.dailyping.model.Family;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface FamilyRepository extends JpaRepository<Family, Long> {
    Optional<Family> findByAccessToken(String accessToken);
}

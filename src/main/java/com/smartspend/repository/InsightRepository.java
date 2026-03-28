package com.smartspend.repository;

import com.smartspend.model.Insight;
import com.smartspend.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InsightRepository extends JpaRepository<Insight, Long> {

    // All insights for a user, most recent first
    List<Insight> findByUserOrderByGeneratedAtDesc(User user);

    // Most recent insight for the dashboard card
    Optional<Insight> findTopByUserOrderByGeneratedAtDesc(User user);
}

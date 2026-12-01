package com.lacouf.rsbjwt.repository;

import com.lacouf.rsbjwt.model.InternEvaluation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InternEvaluationRepository extends JpaRepository<InternEvaluation, Long> {

    boolean existsByJobApplicationId(Long jobApplicationId);
}

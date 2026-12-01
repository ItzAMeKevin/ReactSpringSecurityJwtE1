package com.lacouf.rsbjwt.repository;

import com.lacouf.rsbjwt.model.InternEvaluation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface InternEvaluationRepository extends JpaRepository<InternEvaluation, Long> {

    boolean existsByJobApplicationId(Long jobApplicationId);

    @Query("""
        SELECT e FROM InternEvaluation e
        JOIN FETCH e.jobApplication ja
        JOIN FETCH ja.student
        JOIN FETCH ja.jobOffer jo
        JOIN FETCH jo.employer
        ORDER BY e.submittedAt DESC
        """)
    List<InternEvaluation> findAllWithApplication();
}

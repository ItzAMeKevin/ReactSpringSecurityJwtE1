package com.lacouf.rsbjwt.repository;

import com.lacouf.rsbjwt.model.InternEvaluation;
import com.lacouf.rsbjwt.model.Programe;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface InternEvaluationRepository extends JpaRepository<InternEvaluation, Long> {

    boolean existsByJobApplicationId(Long jobApplicationId);

    @Query("""
        SELECT e FROM InternEvaluation e
        JOIN FETCH e.jobApplication ja
        JOIN FETCH ja.student s
        JOIN FETCH ja.jobOffer jo
        JOIN FETCH jo.employer
        WHERE s.programe = :programe
        ORDER BY e.submittedAt DESC
        """)
    List<InternEvaluation> findAllWithApplicationByPrograme(@Param("programe") Programe programe);
}

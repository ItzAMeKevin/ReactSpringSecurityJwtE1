package com.lacouf.rsbjwt.repository;

import com.lacouf.rsbjwt.model.Contract;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ContractRepository extends JpaRepository<Contract, Long> {

    @Query("""
            SELECT DISTINCT c FROM Contract c
            JOIN c.jobApplication ja
            WHERE ja.student.credentials.email = :email
               OR ja.jobOffer.employer.credentials.email = :email
               OR c.manager.credentials.email = :email
            """)
    List<Contract> findAllForUserEmail(@Param("email") String email);

    @Query("""
            SELECT c FROM Contract c
            JOIN c.jobApplication ja
            WHERE c.id = :id
              AND (ja.student.credentials.email = :email OR ja.jobOffer.employer.credentials.email = :email)
            """)
    Optional<Contract> findByIdForSignatory(@Param("id") Long id, @Param("email") String email);

    Optional<Contract> findByIdAndManager_Credentials_Email(Long id, String email);

    Optional<Contract> findByJobApplication_IdAndManager_Credentials_Email(Long jobApplicationId, String email);
}

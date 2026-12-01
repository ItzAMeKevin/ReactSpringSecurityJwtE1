package com.lacouf.rsbjwt.repository;

import com.lacouf.rsbjwt.model.Manager;
import com.lacouf.rsbjwt.model.Programe;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ManagerRepository extends JpaRepository<Manager, Long> {
    Optional<Manager> findFirstByFirstNameAndLastName(String firstName, String lastName);
    Optional<Manager> findByMatricule(String matricule);
    Optional<Manager> findByCredentialsEmail(String email);
    Optional<Manager> findFirstBy();
    List<Manager> findAllByPrograme(Programe programe);

    @Query("SELECT m.programe FROM Manager m WHERE m.credentials.email = :email")
    Optional<Programe> findProgrameByEmail(@Param("email") String email);
}

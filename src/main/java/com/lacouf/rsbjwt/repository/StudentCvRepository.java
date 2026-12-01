package com.lacouf.rsbjwt.repository;

import com.lacouf.rsbjwt.model.Programe;
import com.lacouf.rsbjwt.model.Status;
import com.lacouf.rsbjwt.model.StudentCv;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

import com.lacouf.rsbjwt.model.Student;

public interface StudentCvRepository extends JpaRepository<StudentCv, Long> {
    List<StudentCv> findAllByStudent_IdOrderByUploadedAtDesc(Long studentId);

    Optional<StudentCv> findByIdAndStudent_Id(Long id, Long studentId);


    List<StudentCv> findByStudentCredentialsEmailOrderByUploadedAtDesc(String studentEmail);

    List<StudentCv> findAllByStatusAndStudent_ProgrameOrderByUploadedAtAsc(Status status, Programe programe);

    Optional<StudentCv> findFirstByStudentCredentialsEmailOrderByUploadedAtDesc(String studentEmail);

    boolean existsByStudentAndStatus(Student student, Status status);

}

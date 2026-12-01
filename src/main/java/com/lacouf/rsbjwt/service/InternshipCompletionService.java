package com.lacouf.rsbjwt.service;

import com.lacouf.rsbjwt.model.JobApplication;
import com.lacouf.rsbjwt.model.NotificationType;
import com.lacouf.rsbjwt.model.Student;
import com.lacouf.rsbjwt.repository.InternEvaluationRepository;
import com.lacouf.rsbjwt.repository.InternshipSiteEvaluationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class InternshipCompletionService {

    private final InternEvaluationRepository internEvaluationRepository;
    private final InternshipSiteEvaluationRepository siteEvaluationRepository;
    private final SystemeService systemeService;

    public void completeIfFullyEvaluated(JobApplication application) {
        Long applicationId = application.getId();
        if (internEvaluationRepository.existsByJobApplicationId(applicationId)
                && siteEvaluationRepository.existsByJobApplicationId(applicationId)) {
            application.completeInternship();
            notifyInternshipCompleted(application);
        }
    }

    private void notifyInternshipCompleted(JobApplication application) {
        Student student = application.getStudent();
        systemeService.notifyUsers(List.of(application.getJobOffer().getEmployer()), NotificationType.EVALUATION,
                application.getId(),
                "notification.types.INTERNSHIP_COMPLETED_EMPLOYER.message|" + student.getFirstName() + " " + student.getLastName());
        systemeService.notifyUsers(List.of(student), NotificationType.EVALUATION, application.getId(),
                "notification.types.INTERNSHIP_COMPLETED_STUDENT.message");
    }
}

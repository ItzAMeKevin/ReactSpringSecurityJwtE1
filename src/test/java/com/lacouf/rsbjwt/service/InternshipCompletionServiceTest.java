package com.lacouf.rsbjwt.service;

import com.lacouf.rsbjwt.model.Employer;
import com.lacouf.rsbjwt.model.JobApplication;
import com.lacouf.rsbjwt.model.JobOffer;
import com.lacouf.rsbjwt.model.NotificationType;
import com.lacouf.rsbjwt.model.Status;
import com.lacouf.rsbjwt.model.Student;
import com.lacouf.rsbjwt.repository.InternEvaluationRepository;
import com.lacouf.rsbjwt.repository.InternshipSiteEvaluationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InternshipCompletionServiceTest {

    @Mock private InternEvaluationRepository internEvaluationRepository;
    @Mock private InternshipSiteEvaluationRepository siteEvaluationRepository;
    @Mock private SystemeService systemeService;
    @InjectMocks private InternshipCompletionService service;

    private JobApplication application;
    private Employer employer;
    private Student student;

    @BeforeEach
    void workingApplication() {
        employer = new Employer();
        student = new Student();
        student.setFirstName("Sophie");
        student.setLastName("Tremblay");
        JobOffer offer = new JobOffer();
        offer.setEmployer(employer);
        application = new JobApplication();
        application.setId(4L);
        application.setStatus(Status.WORKING);
        application.setJobOffer(offer);
        application.setStudent(student);
    }

    @Test
    void completesTheInternshipWhenBothEvaluationsAreSubmitted() {
        when(internEvaluationRepository.existsByJobApplicationId(4L)).thenReturn(true);
        when(siteEvaluationRepository.existsByJobApplicationId(4L)).thenReturn(true);

        service.completeIfFullyEvaluated(application);

        assertEquals(Status.COMPLETED, application.getStatus());
    }

    @Test
    void notifiesTheEmployerAndTheStudentWhenTheInternshipIsCompleted() {
        when(internEvaluationRepository.existsByJobApplicationId(4L)).thenReturn(true);
        when(siteEvaluationRepository.existsByJobApplicationId(4L)).thenReturn(true);

        service.completeIfFullyEvaluated(application);

        verify(systemeService).notifyUsers(List.of(employer), NotificationType.EVALUATION, 4L,
                "notification.types.INTERNSHIP_COMPLETED_EMPLOYER.message|Sophie Tremblay");
        verify(systemeService).notifyUsers(List.of(student), NotificationType.EVALUATION, 4L,
                "notification.types.INTERNSHIP_COMPLETED_STUDENT.message");
    }

    @Test
    void staysInProgressWhenOnlyTheInternEvaluationIsSubmitted() {
        when(internEvaluationRepository.existsByJobApplicationId(4L)).thenReturn(true);
        when(siteEvaluationRepository.existsByJobApplicationId(4L)).thenReturn(false);

        service.completeIfFullyEvaluated(application);

        assertEquals(Status.WORKING, application.getStatus());
        verifyNoInteractions(systemeService);
    }

    @Test
    void staysInProgressWhenNoEvaluationIsSubmitted() {
        service.completeIfFullyEvaluated(application);

        assertEquals(Status.WORKING, application.getStatus());
    }
}

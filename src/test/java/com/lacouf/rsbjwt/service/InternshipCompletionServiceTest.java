package com.lacouf.rsbjwt.service;

import com.lacouf.rsbjwt.model.JobApplication;
import com.lacouf.rsbjwt.model.Status;
import com.lacouf.rsbjwt.repository.InternEvaluationRepository;
import com.lacouf.rsbjwt.repository.InternshipSiteEvaluationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InternshipCompletionServiceTest {

    @Mock private InternEvaluationRepository internEvaluationRepository;
    @Mock private InternshipSiteEvaluationRepository siteEvaluationRepository;
    @InjectMocks private InternshipCompletionService service;

    private JobApplication application;

    @BeforeEach
    void workingApplication() {
        application = new JobApplication();
        application.setId(4L);
        application.setStatus(Status.WORKING);
    }

    @Test
    void completesTheInternshipWhenBothEvaluationsAreSubmitted() {
        when(internEvaluationRepository.existsByJobApplicationId(4L)).thenReturn(true);
        when(siteEvaluationRepository.existsByJobApplicationId(4L)).thenReturn(true);

        service.completeIfFullyEvaluated(application);

        assertEquals(Status.COMPLETED, application.getStatus());
    }

    @Test
    void staysInProgressWhenOnlyTheInternEvaluationIsSubmitted() {
        when(internEvaluationRepository.existsByJobApplicationId(4L)).thenReturn(true);
        when(siteEvaluationRepository.existsByJobApplicationId(4L)).thenReturn(false);

        service.completeIfFullyEvaluated(application);

        assertEquals(Status.WORKING, application.getStatus());
    }

    @Test
    void staysInProgressWhenNoEvaluationIsSubmitted() {
        service.completeIfFullyEvaluated(application);

        assertEquals(Status.WORKING, application.getStatus());
    }
}

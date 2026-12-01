package com.lacouf.rsbjwt.service;

import com.lacouf.rsbjwt.model.JobApplication;
import com.lacouf.rsbjwt.repository.InternEvaluationRepository;
import com.lacouf.rsbjwt.repository.InternshipSiteEvaluationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class InternshipCompletionService {

    private final InternEvaluationRepository internEvaluationRepository;
    private final InternshipSiteEvaluationRepository siteEvaluationRepository;

    public void completeIfFullyEvaluated(JobApplication application) {
        Long applicationId = application.getId();
        if (internEvaluationRepository.existsByJobApplicationId(applicationId)
                && siteEvaluationRepository.existsByJobApplicationId(applicationId)) {
            application.completeInternship();
        }
    }
}

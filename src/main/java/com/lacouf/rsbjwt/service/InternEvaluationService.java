package com.lacouf.rsbjwt.service;

import com.lacouf.rsbjwt.exception.ApplicationNotFoundException;
import com.lacouf.rsbjwt.exception.InvalidStateTransitionException;
import com.lacouf.rsbjwt.exception.OfferAlreadyProcessedException;
import com.lacouf.rsbjwt.exception.UserNotFoundException;
import com.lacouf.rsbjwt.model.Employer;
import com.lacouf.rsbjwt.model.InternEvaluation;
import com.lacouf.rsbjwt.model.JobApplication;
import com.lacouf.rsbjwt.model.JobOffer;
import com.lacouf.rsbjwt.model.NotificationType;
import com.lacouf.rsbjwt.model.Programe;
import com.lacouf.rsbjwt.model.Status;
import com.lacouf.rsbjwt.model.Student;
import com.lacouf.rsbjwt.repository.InternEvaluationRepository;
import com.lacouf.rsbjwt.repository.JobApplicationRepository;
import com.lacouf.rsbjwt.repository.ManagerRepository;
import com.lacouf.rsbjwt.service.dto.InternEvaluationDto;
import com.lacouf.rsbjwt.service.dto.PendingInternEvaluationDto;
import com.lacouf.rsbjwt.service.dto.SubmittedInternEvaluationDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class InternEvaluationService {

    private final EmployerService employerService;
    private final JobApplicationRepository jobApplicationRepository;
    private final InternEvaluationRepository evaluationRepository;
    private final SystemeService systemeService;
    private final ManagerRepository managerRepository;
    private final InternshipCompletionService completionService;

    @Transactional(readOnly = true)
    public List<PendingInternEvaluationDto> getPendingEvaluations(String employerEmail) {
        Employer employer = employerService.findEmployerByEmail(employerEmail);
        return jobApplicationRepository.findWorkingWithoutInternEvaluation(employer.getId()).stream()
                .map(this::toPendingDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SubmittedInternEvaluationDto> getSubmittedEvaluations(String managerEmail) {
        Programe programe = managerRepository.findProgrameByEmail(managerEmail)
                .orElseThrow(UserNotFoundException::new);
        return evaluationRepository.findAllWithApplicationByPrograme(programe).stream()
                .map(this::toSubmittedDto)
                .toList();
    }

    @Transactional
    public void submitEvaluation(Long applicationId, InternEvaluationDto dto, String employerEmail) {
        Employer employer = employerService.findEmployerByEmail(employerEmail);
        JobApplication application = jobApplicationRepository.findById(applicationId)
                .orElseThrow(ApplicationNotFoundException::new);
        if (!application.getJobOffer().getEmployer().getId().equals(employer.getId())) {
            throw new ApplicationNotFoundException();
        }
        if (application.getStatus() != Status.WORKING) {
            throw new InvalidStateTransitionException("errors.applicationNotWorking");
        }
        if (evaluationRepository.existsByJobApplicationId(applicationId)) {
            throw new OfferAlreadyProcessedException("errors.evaluationAlreadySubmitted");
        }
        InternEvaluation saved = evaluationRepository.save(buildEvaluation(dto, application));
        notifyManagers(saved, application);
        completionService.completeIfFullyEvaluated(application);
    }

    private void notifyManagers(InternEvaluation evaluation, JobApplication application) {
        Student intern = application.getStudent();
        String message = "notification.types.EVAL_SUBMITTED.message"
                + "|" + intern.getFirstName() + " " + intern.getLastName()
                + "|" + application.getJobOffer().getTitle()
                + "|" + LocalDate.now();
        systemeService.notifyManagers(intern.getPrograme(), NotificationType.EVALUATION, evaluation.getId(), message);
    }

    private SubmittedInternEvaluationDto toSubmittedDto(InternEvaluation evaluation) {
        JobOffer offer = evaluation.getJobApplication().getJobOffer();
        Student intern = evaluation.getJobApplication().getStudent();
        return new SubmittedInternEvaluationDto(
                evaluation.getId(),
                intern.getFirstName(),
                intern.getLastName(),
                offer.getEmployer().getCompanyName(),
                offer.getTitle(),
                Map.copyOf(evaluation.getRatings()),
                evaluation.getGlobalAppraisal(),
                evaluation.getAppraisalDetails(),
                evaluation.getDiscussedWithIntern(),
                evaluation.getSupervisionHoursPerWeek(),
                evaluation.getWelcomeAgain(),
                evaluation.getComments(),
                evaluation.getEvaluatorName(),
                evaluation.getEvaluatorRole(),
                evaluation.getSignature(),
                evaluation.getSignatureDate(),
                evaluation.getSubmittedAt());
    }

    private PendingInternEvaluationDto toPendingDto(JobApplication application) {
        JobOffer offer = application.getJobOffer();
        LocalDate start = offer.getStartingDate();
        LocalDate end = offer.getEndDate();
        return new PendingInternEvaluationDto(
                application.getId(),
                application.getStudent().getFirstName(),
                application.getStudent().getLastName(),
                offer.getTitle(),
                start == null ? null : start.toString(),
                end == null ? null : end.toString());
    }

    private InternEvaluation buildEvaluation(InternEvaluationDto dto, JobApplication application) {
        InternEvaluation evaluation = new InternEvaluation();
        evaluation.setJobApplication(application);
        evaluation.setRatings(new HashMap<>(dto.ratings()));
        evaluation.setGlobalAppraisal(dto.globalAppraisal());
        evaluation.setAppraisalDetails(dto.appraisalDetails());
        evaluation.setDiscussedWithIntern(dto.discussedWithIntern());
        evaluation.setSupervisionHoursPerWeek(dto.supervisionHoursPerWeek());
        evaluation.setWelcomeAgain(dto.welcomeAgain());
        evaluation.setComments(dto.comments());
        evaluation.setEvaluatorName(dto.evaluatorName());
        evaluation.setEvaluatorRole(dto.evaluatorRole());
        evaluation.setSignature(dto.signature());
        evaluation.setSignatureDate(dto.signatureDate());
        return evaluation;
    }

}

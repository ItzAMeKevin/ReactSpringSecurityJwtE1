package com.lacouf.rsbjwt.service;

import com.lacouf.rsbjwt.exception.*;
import com.lacouf.rsbjwt.mapper.*;
import com.lacouf.rsbjwt.model.*;
import com.lacouf.rsbjwt.repository.*;
import com.lacouf.rsbjwt.service.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class GestionnaireService {

    private final JobOfferRepository jobOfferRepository;

    private final NotificationRepository notificationRepository;

    private final SystemeService systemeService;

    private final InternshipCompletionService completionService;

    private final StudentCvRepository studentCvRepository;

    private final JobApplicationRepository jobApplicationRepository;

    private final CvMapper cvMapper;

    private final JobOfferMapper jobOfferMapper;

    private final CandidatureMapper candidatureMapper;

    private final JobApplicationSuiviMapper jobApplicationSuiviMapper;

    private final ContractRepository contractRepository;

    private final ContractMapper contractMapper;

    private final StudentRepository studentRepository;

    private final EmployerRepository employerRepository;

    private final ManagerRepository managerRepository;

    private final InternshipSiteEvaluationRepository evaluationRepository;


    @Transactional(readOnly = true)
    public List<PendingCvDto> getPendingCvs(String managerEmail) {
        return studentCvRepository
                .findAllByStatusAndStudent_ProgrameOrderByUploadedAtAsc(Status.PENDING, programeOf(managerEmail))
                .stream()
                .map(cvMapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public byte[] getCvContent(String managerEmail, Long cvId) {
        return findCvInProgramme(programeOf(managerEmail), cvId).getContent();
    }

    @Transactional
    public PendingCvDto acceptCv(String managerEmail, Long cvId) {
        StudentCv cv = findCvInProgramme(programeOf(managerEmail), cvId);
        cv.setStatus(Status.ACCEPTED);
        studentCvRepository.save(cv);
        this.notificationRepository.save(Notification.builder()
                .message("notification.types.CV_ACCEPTED.message")
                .user(cv.getStudent())
                .notificationType(NotificationType.CV)
                .referenceId(cv.getId())
                .build());
        return cvMapper.toDto(cv);
    }

    @Transactional
    public void declineCv(String managerEmail, Long cvId, FeedbackDto feedbackRequest) {
        StudentCv cv = findCvInProgramme(programeOf(managerEmail), cvId);
        cv.setStatus(Status.DECLINED);
        cv.setReviewFeedback(feedbackRequest.getFeedback());
        studentCvRepository.save(cv);
        this.notificationRepository.save(Notification.builder()
                .message("notification.types.CV_DECLINED.message")
                .user(cv.getStudent())
                .notificationType(NotificationType.CV)
                .referenceId(cv.getId())
                .build());
    }


    @Transactional(readOnly = true)
    public List<JobOfferDto> getPendingOffers(String managerEmail) {
        return jobOfferMapper.toDtoListJobOffers(
                jobOfferRepository.findAllByStatusAndPrograme(Status.PENDING, programeOf(managerEmail)));
    }


    @Transactional
    public JobOfferDto acceptOffer(String managerEmail, Long id) throws JobOfferNotFoundException, InvalidStateTransitionException {
        return changeOfferStatus(managerEmail, id, Status.ACCEPTED, "notification.types.JOB_OFFER_ACCEPTED.message", null);
    }

    @Transactional
    public JobOfferDto refuseOffer(String managerEmail, Long id, FeedbackDto feedbackRequest) throws JobOfferNotFoundException, InvalidStateTransitionException {
        return changeOfferStatus(managerEmail, id, Status.DECLINED, "notification.types.JOB_OFFER_DECLINED.message", feedbackRequest.getFeedback());
    }

    @Transactional(readOnly = true)
    public List<JobApplicationSuiviDto> getAllCandidatures(String managerEmail) {
        return jobApplicationSuiviMapper.toDtoList(
                jobApplicationRepository.findAllWithStudentAndOfferByPrograme(programeOf(managerEmail)));
    }

    private JobOfferDto changeOfferStatus(String managerEmail, Long id, Status newStatus, String messageKey, String feedback) throws JobOfferNotFoundException, InvalidStateTransitionException {
        JobOffer offer = findOfferInProgramme(programeOf(managerEmail), id);

        if (offer.getStatus() != Status.PENDING) {
            throw new InvalidStateTransitionException("errors.jobOfferInvalidState");
        }

        offer.setStatus(newStatus);
        if (feedback != null) {
            offer.setRefusalFeedback(feedback);
        }
        jobOfferRepository.save(offer);

        notificationRepository.save(Notification.builder()
                .message(messageKey)
                .user(offer.getEmployer())
                .notificationType(NotificationType.JOB_OFFER)
                .referenceId(offer.getId())
                .build());

        if (newStatus == Status.ACCEPTED) {
            systemeService.notifyStudentsOfOffer(offer.getId(), "notification.types.JOB_OFFER_AVAILABLE.message");
        }

        return jobOfferMapper.toDtoSimple(offer);
    }

    @Transactional
    public ContractDto createContract(CandidatureDto candidatureDto, String managerEmail) {
        Manager manager = getManagerByEmail(managerEmail);
        JobApplication jobApplication = findApplicationInProgramme(manager.getPrograme(), candidatureDto.id());
        if (jobApplication.getContract() != null) {
            Manager contractManager = jobApplication.getContract().getManager();
            if (contractManager == null
                    || !managerEmail.equals(contractManager.getCredentials().getEmail())) {
                throw new UserNotFoundException();
            }
            return contractMapper.toDto(jobApplication.getContract());
        }

        Long jobOfferId = jobApplication.getJobOffer().getId();
        Long studentId = jobApplication.getStudent().getId();        
        Long employerId = jobApplication.getJobOffer().getEmployer().getId();

        JobOffer jobOffer = getJobOfferById(jobOfferId);
        Student student = getStudentById(studentId);
        Employer employer = getEmployerById(employerId);

        byte[] pdf;
        try {
            pdf = ContractPdfGenerator.generate(jobOffer, student, employer, manager);
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not generate the internship contract PDF", exception);
        }

        Contract contract = new Contract();
        contract.setContent(pdf);
        contract.setFileName("contrat-stage-" + studentId + ".pdf");
        contract.setContentType("application/pdf");
        contract.setSize(pdf.length);
        contract.setStatus(Status.UNSIGNED);
        contract.setUploadedAt(Instant.now());
        contract.setStudent(student);
        contract.setEmployer(employer);
        contract.setManager(manager);
        contract.setSignature(null);
        contract.setSignedByStudent(false);
        contract.setSignedByEmployer(false);
        contract.setSignedByManager(false);

        student.setContract(contract);
        employer.setContract(contract);
        manager.setContract(contract);

        contract = contractRepository.save(contract);
        studentRepository.save(student);
        employerRepository.save(employer);
        managerRepository.save(manager);

        jobApplication.setContract(contract);
        jobApplication.awaitSignatures();
        jobApplicationRepository.save(jobApplication);

        notificationRepository.save(Notification.builder()
                .message("notification.types.CONTRACT_TO_SIGN_STUDENT.message|" + employer.getCompanyName())
                .user(student)
                .notificationType(NotificationType.CONTRACT)
                .referenceId(contract.getId())
                .build());
        notificationRepository.save(Notification.builder()
                .message("notification.types.CONTRACT_TO_SIGN_EMPLOYER.message|" + student.getFullName())
                .user(employer)
                .notificationType(NotificationType.CONTRACT)
                .referenceId(contract.getId())
                .build());

        return contractMapper.toDto(contract);

    }

    private Student getStudentById(Long studentId) {
        return studentRepository.findById(studentId)
                .orElseThrow(UserNotFoundException::new);
    }

    private Employer getEmployerById(Long employerId) {
        return employerRepository.findById(employerId)
                .orElseThrow(UserNotFoundException::new);
    }

    private Programe programeOf(String managerEmail) {
        return managerRepository.findProgrameByEmail(managerEmail)
                .orElseThrow(UserNotFoundException::new);
    }

    private StudentCv findCvInProgramme(Programe programe, Long cvId) {
        return studentCvRepository.findById(cvId)
                .filter(cv -> cv.getStudent().getPrograme() == programe)
                .orElseThrow(() -> new CvException("errors.cvNotFound"));
    }

    private JobOffer findOfferInProgramme(Programe programe, Long offerId) {
        return jobOfferRepository.findById(offerId)
                .filter(offer -> offer.getPrograme() == programe)
                .orElseThrow(() -> new JobOfferNotFoundException("errors.jobOfferNotFound"));
    }

    private JobApplication findApplicationInProgramme(Programe programe, Long applicationId) {
        return jobApplicationRepository.findById(applicationId)
                .filter(application -> application.getStudent().getPrograme() == programe)
                .orElseThrow(ApplicationNotFoundException::new);
    }

    private Manager getManagerByEmail(String managerEmail) {
        return managerRepository.findByCredentialsEmail(managerEmail)
                .orElseThrow(UserNotFoundException::new);
    }

    private JobOffer getJobOfferById(Long jobOfferId) {
        return jobOfferRepository.findById(jobOfferId)
                .orElseThrow(() -> new JobOfferNotFoundException("errors.jobOfferNotFound"));
    }

    // ── Internship Site Evaluation ────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<PendingInternshipSiteDto> getPendingInternshipSites(String managerEmail) {
        return jobApplicationRepository
                .findByStatusAndProgrameWithoutEvaluation(Status.WORKING, programeOf(managerEmail)).stream()
                .map(this::toPendingInternshipSiteDto)
                .toList();
    }

    @Transactional
    public void submitInternshipSiteEvaluation(String managerEmail, Long applicationId, InternshipSiteEvaluationDto dto) {
        JobApplication application = findApplicationInProgramme(programeOf(managerEmail), applicationId);
        if (application.getStatus() != Status.WORKING) {
            throw new InvalidStateTransitionException("errors.applicationNotWorking");
        }
        if (evaluationRepository.existsByJobApplicationId(applicationId)) {
            throw new OfferAlreadyProcessedException("errors.evaluationAlreadySubmitted");
        }
        evaluationRepository.save(buildEvaluation(dto, application));
        completionService.completeIfFullyEvaluated(application);
    }

    private PendingInternshipSiteDto toPendingInternshipSiteDto(JobApplication application) {
        Student student = application.getStudent();
        JobOffer offer = application.getJobOffer();
        String startDate = offer.getStartingDate() != null ? offer.getStartingDate().toString() : null;
        return new PendingInternshipSiteDto(
                application.getId(),
                student.getFirstName(),
                student.getLastName(),
                offer.getEmployer().getCompanyName(),
                startDate
        );
    }

    private InternshipSiteEvaluation buildEvaluation(InternshipSiteEvaluationDto dto, JobApplication application) {
        InternshipSiteEvaluation evaluation = new InternshipSiteEvaluation();
        evaluation.setJobApplication(application);
        evaluation.setCompanyName(dto.nomEntreprise());
        evaluation.setContactPerson(dto.personneContact());
        evaluation.setAddress(dto.adresse());
        evaluation.setPhone(dto.telephone());
        evaluation.setCity(dto.ville());
        evaluation.setFax(dto.telecopieur());
        evaluation.setPostalCode(dto.codePostal());
        evaluation.setInternName(dto.nomStagiaire());
        evaluation.setInternshipDate(dto.dateStage());
        evaluation.setInternshipNumber(parseIntSafe(dto.stageNumero()));
        evaluation.setTasks(dto.taches());
        evaluation.setOnboarding(dto.accueil());
        evaluation.setSupervision(dto.encadrement());
        evaluation.setSupervisionHoursMonth1(parseIntSafe(dto.heuresMois1()));
        evaluation.setSupervisionHoursMonth2(parseIntSafe(dto.heuresMois2()));
        evaluation.setSupervisionHoursMonth3(parseIntSafe(dto.heuresMois3()));
        evaluation.setSalary(dto.salaire());
        evaluation.setHourlyRate(dto.salaireParHeure());
        evaluation.setCommunication(dto.communication());
        evaluation.setEquipment(dto.equipement());
        evaluation.setWorkload(dto.volume());
        evaluation.setHealthSafety(dto.hygiene());
        evaluation.setWorkAtmosphere(dto.climat());
        evaluation.setPublicTransit(dto.transport());
        evaluation.setComments(dto.commentaires());
        evaluation.setPreferredInternshipNumber(parseIntSafe(dto.stagePrivilegie()));
        evaluation.setMaxInterns(dto.nbStagiaires());
        evaluation.setWelcomeSameIntern("oui".equalsIgnoreCase(dto.memeStagiaire()));
        evaluation.setHasVariableShifts("oui".equalsIgnoreCase(dto.quartsVariables()));
        evaluation.setShift1Start(dto.quart1De());
        evaluation.setShift1End(dto.quart1A());
        evaluation.setShift2Start(dto.quart2De());
        evaluation.setShift2End(dto.quart2A());
        evaluation.setShift3Start(dto.quart3De());
        evaluation.setShift3End(dto.quart3A());
        evaluation.setTeacherSignature(dto.signature());
        evaluation.setSignatureDate(dto.dateSignature());
        return evaluation;
    }

    private static Integer parseIntSafe(String value) {
        if (value == null || value.isBlank()) return null;
        try { return Integer.parseInt(value); } catch (NumberFormatException e) { return null; }
    }
}

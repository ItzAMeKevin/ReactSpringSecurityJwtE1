package com.lacouf.rsbjwt.service;

import com.lacouf.rsbjwt.mapper.JobApplicationSuiviMapper;
import com.lacouf.rsbjwt.mapper.CvMapper;
import com.lacouf.rsbjwt.mapper.CandidatureMapper;
import com.lacouf.rsbjwt.mapper.ContractMapper;
import com.lacouf.rsbjwt.mapper.JobOfferMapper;
import com.lacouf.rsbjwt.model.*;
import com.lacouf.rsbjwt.model.auth.Credentials;
import com.lacouf.rsbjwt.repository.*;
import com.lacouf.rsbjwt.exception.*;
import com.lacouf.rsbjwt.model.InternshipSiteEvaluation;
import com.lacouf.rsbjwt.repository.InternshipSiteEvaluationRepository;
import org.springframework.test.util.ReflectionTestUtils;
import com.lacouf.rsbjwt.service.dto.*;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GestionnaireServiceTest {

    @Mock private JobOfferRepository jobOfferRepository;
    @Mock private NotificationRepository notificationRepository;
    @Mock private SystemeService systemeService;
    @Mock private InternshipCompletionService completionService;
    @Mock private StudentCvRepository studentCvRepository;
    @Mock private JobApplicationRepository jobApplicationRepository;
    @Mock private CvMapper cvMapper;
    @Mock private JobOfferMapper jobOfferMapper;
    @Mock private JobApplicationSuiviMapper jobApplicationSuiviMapper;
    @Mock private CandidatureMapper candidatureMapper;
    @Mock private ContractRepository contractRepository;
    @Mock private ContractMapper contractMapper;
    @Mock private StudentRepository studentRepository;
    @Mock private EmployerRepository employerRepository;
    @Mock private ManagerRepository managerRepository;
    @Mock private InternshipSiteEvaluationRepository evaluationRepository;
    @InjectMocks private GestionnaireService service;

    private static final String MANAGER = "manager@example.com";

    @BeforeEach
    void managerOfInformatique() {
        lenient().when(managerRepository.findProgrameByEmail(MANAGER))
                .thenReturn(Optional.of(Programe.TECHNIQUES_INFORMATIQUE));
        lenient().when(managerRepository.findByCredentialsEmail(MANAGER))
                .thenReturn(Optional.of(managerOf(Programe.TECHNIQUES_INFORMATIQUE)));
    }

    private static Manager managerOf(Programe programe) {
        Manager manager = new Manager();
        manager.setPrograme(programe);
        return manager;
    }

    private static Student studentOf(Programe programe) {
        Student student = new Student();
        student.setPrograme(programe);
        return student;
    }

    @Test
    void getsPendingCvsAndContent() {
        StudentCv cv = new StudentCv();
        cv.setStudent(studentOf(Programe.TECHNIQUES_INFORMATIQUE));
        cv.setContent(new byte[]{1, 2});
        PendingCvDto dto = PendingCvDto.builder().id(1L).build();
        when(studentCvRepository.findAllByStatusAndStudent_ProgrameOrderByUploadedAtAsc(Status.PENDING, Programe.TECHNIQUES_INFORMATIQUE)).thenReturn(List.of(cv));
        when(cvMapper.toDto(cv)).thenReturn(dto);

        assertEquals(List.of(dto), service.getPendingCvs(MANAGER));
        when(studentCvRepository.findById(1L)).thenReturn(Optional.of(cv));
        assertArrayEquals(new byte[]{1, 2}, service.getCvContent(MANAGER, 1L));
    }

    @Test
    void rejectsMissingCvContent() {
        when(studentCvRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(CvException.class, () -> service.getCvContent(MANAGER, 1L));
    }

    @Test
    void acceptsAndDeclinesCvWithNotifications() {
        Student student = studentOf(Programe.TECHNIQUES_INFORMATIQUE);
        StudentCv cv = new StudentCv();
        cv.setId(4L);
        cv.setStudent(student);
        when(studentCvRepository.findById(4L)).thenReturn(Optional.of(cv));
        when(cvMapper.toDto(cv)).thenReturn(PendingCvDto.builder().id(4L).build());

        assertEquals(4L, service.acceptCv(MANAGER, 4L).getId());
        assertEquals(Status.ACCEPTED, cv.getStatus());
        verify(studentCvRepository).save(cv);
        verify(notificationRepository).save(any(Notification.class));

        FeedbackDto feedback = new FeedbackDto("Needs changes");
        service.declineCv(MANAGER, 4L, feedback);
        assertEquals(Status.DECLINED, cv.getStatus());
        assertEquals("Needs changes", cv.getReviewFeedback());
        verify(studentCvRepository, times(2)).findById(4L);
    }

    @Test
    void changesOfferStatusAndRejectsInvalidOffers() throws Throwable {
        JobOffer offer = new JobOffer();
        offer.setId(8L);
        offer.setPrograme(Programe.TECHNIQUES_INFORMATIQUE);
        offer.setStatus(Status.PENDING);
        offer.setEmployer(new Employer());
        JobOfferDto dto = JobOfferDto.builder().id(8L).build();
        when(jobOfferRepository.findById(8L)).thenReturn(Optional.of(offer));
        when(jobOfferMapper.toDtoSimple(offer)).thenReturn(dto);

        assertEquals(dto, service.acceptOffer(MANAGER, 8L));
        assertEquals(Status.ACCEPTED, offer.getStatus());
        verify(systemeService).notifyStudentsOfOffer(8L, "notification.types.JOB_OFFER_AVAILABLE.message");

        assertThrows(InvalidStateTransitionException.class, () -> service.refuseOffer(MANAGER, 8L, new FeedbackDto("feedback")));
        when(jobOfferRepository.findById(9L)).thenReturn(Optional.empty());
        assertThrows(JobOfferNotFoundException.class, () -> service.acceptOffer(MANAGER, 9L));
    }

    @Test
    void refusesOfferWithFeedback() throws Throwable {
        JobOffer offer = new JobOffer();
        offer.setId(10L);
        offer.setPrograme(Programe.TECHNIQUES_INFORMATIQUE);
        offer.setStatus(Status.PENDING);
        offer.setEmployer(new Employer());
        JobOfferDto dto = JobOfferDto.builder().id(10L).build();
        when(jobOfferRepository.findById(10L)).thenReturn(Optional.of(offer));
        when(jobOfferMapper.toDtoSimple(offer)).thenReturn(dto);

        FeedbackDto feedback = new FeedbackDto("Not suitable");
        assertEquals(dto, service.refuseOffer(MANAGER, 10L, feedback));
        assertEquals(Status.DECLINED, offer.getStatus());
        assertEquals("Not suitable", offer.getRefusalFeedback());
        verify(systemeService, never()).notifyStudentsOfOffer(any(), any());
        verify(jobOfferRepository).save(offer);
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    void createsAndPersistsGeneratedContractPdf() throws Exception {
        Student student = new Student();
        student.setFirstName("Alex");
        student.setLastName("Student");
        Employer employer = new Employer();
        employer.setCompanyName("Example Company");
        Manager manager = managerOf(Programe.TECHNIQUES_INFORMATIQUE);
        manager.setFirstName("Morgan");
        manager.setLastName("Manager");
        byte[] signatureImage;
        try (ByteArrayOutputStream imageOutput = new ByteArrayOutputStream()) {
            ImageIO.write(new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB), "png", imageOutput);
            signatureImage = imageOutput.toByteArray();
        }
        manager.setSignature(new Signature(signatureImage));
        JobOffer offer = validOffer();
        offer.setEmployer(employer);

        JobApplication application = makeJobApplication(1L, 2L, 4L);
        application.setStatus(Status.AWAITING_CONTRACT);
        when(jobApplicationRepository.findById(5L)).thenReturn(Optional.of(application));
        when(jobOfferRepository.findById(4L)).thenReturn(Optional.of(offer));
        when(studentRepository.findById(1L)).thenReturn(Optional.of(student));
        when(employerRepository.findById(2L)).thenReturn(Optional.of(employer));
        when(managerRepository.findByCredentialsEmail(MANAGER)).thenReturn(Optional.of(manager));
        when(contractRepository.save(any(Contract.class))).thenAnswer(invocation -> invocation.getArgument(0));
        ContractDto expectedDto = ContractDto.builder().id(10L).build();
        when(contractMapper.toDto(any(Contract.class))).thenReturn(expectedDto);

        ContractDto result = service.createContract(
                new CandidatureDto(5L, null, null, null, null, null), MANAGER);

        assertSame(expectedDto, result);
        org.mockito.ArgumentCaptor<Contract> contractCaptor = org.mockito.ArgumentCaptor.forClass(Contract.class);
        verify(contractRepository).save(contractCaptor.capture());
        Contract savedContract = contractCaptor.getValue();
        assertEquals("contrat-stage-1.pdf", savedContract.getFileName());
        assertEquals("application/pdf", savedContract.getContentType());
        assertEquals(Status.UNSIGNED, savedContract.getStatus());
        assertEquals(savedContract.getContent().length, savedContract.getSize());
        assertSame(student, savedContract.getStudent());
        assertSame(employer, savedContract.getEmployer());
        assertSame(manager, savedContract.getManager());
        assertFalse(savedContract.isSignedByStudent());
        assertFalse(savedContract.isSignedByEmployer());
        assertFalse(savedContract.isSignedByManager());
        assertSame(savedContract, student.getContract());
        assertSame(savedContract, employer.getContract());
        assertSame(savedContract, manager.getContract());

        try (var document = Loader.loadPDF(savedContract.getContent())) {
            String pdfText = new PDFTextStripper().getText(document);
            assertTrue(document.getNumberOfPages() >= 4);
            assertTrue(pdfText.contains("Alex Student"));
            assertTrue(pdfText.contains("Example Company"));
            assertTrue(pdfText.contains("04/05/2026"));
        }
        verify(studentRepository).save(student);
        verify(employerRepository).save(employer);
        verify(managerRepository).save(manager);
        assertEquals(Status.AWAITING_SIGNATURES, application.getStatus());
        assertSame(savedContract, application.getContract());
        verify(jobApplicationRepository).save(application);
    }

    @Test
    void createContractRejectsMissingApplicationOrRequiredParty() {
        CandidatureDto dto = new CandidatureDto(5L, null, null, null, null, null);

        when(jobApplicationRepository.findById(5L)).thenReturn(Optional.empty());
        assertThrows(ApplicationNotFoundException.class, () -> service.createContract(dto, MANAGER));

        when(jobApplicationRepository.findById(5L)).thenReturn(Optional.of(makeJobApplication(1L, 2L, 4L)));
        when(jobOfferRepository.findById(4L)).thenReturn(Optional.empty());
        assertThrows(JobOfferNotFoundException.class, () -> service.createContract(dto, MANAGER));

        when(jobOfferRepository.findById(4L)).thenReturn(Optional.of(validOffer()));
        when(studentRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(UserNotFoundException.class, () -> service.createContract(dto, MANAGER));

        verifyNoInteractions(contractRepository, employerRepository);
    }

    @Test
    void createContractDoesNotPersistWhenOfferDataCannotRender() {
        JobOffer offer = validOffer();
        offer.setSalary(null);
        Employer employer = new Employer();
        employer.setCompanyName("Example Company");
        offer.setEmployer(employer);
        when(jobApplicationRepository.findById(5L)).thenReturn(Optional.of(makeJobApplication(1L, 2L, 4L)));
        when(jobOfferRepository.findById(4L)).thenReturn(Optional.of(offer));
        when(studentRepository.findById(1L)).thenReturn(Optional.of(new Student()));
        when(employerRepository.findById(2L)).thenReturn(Optional.of(employer));
        when(managerRepository.findByCredentialsEmail(MANAGER)).thenReturn(Optional.of(managerOf(Programe.TECHNIQUES_INFORMATIQUE)));

        assertThrows(IllegalArgumentException.class, () ->
                service.createContract(
                        new CandidatureDto(5L, null, null, null, null, null), MANAGER));
        verifyNoInteractions(contractRepository);
    }

    @Test
    void returnsAllCandidaturesAndEmptyList() {
        Student student = new Student();
        student.setFirstName("Jane");
        student.setLastName("Doe");
        student.setMatricule("1234567");
        student.setCredentials(Credentials.builder()
                .email("jane@test.com").password("x").role(Role.STUDENT).build());

        StudentCv cv = new StudentCv();
        cv.setStudent(student);

        Employer employer = new Employer();
        employer.setCompanyName("Acme");

        JobOffer offer = new JobOffer();
        offer.setTitle("Developer");
        offer.setEmployer(employer);
        offer.setDurationInWeeks(12);

        JobApplication application = new JobApplication();
        application.setId(1L);
        application.setStudentCv(cv);
        application.setJobOffer(offer);
        application.setStatus(Status.PENDING);

        when(jobApplicationRepository.findAllWithStudentAndOfferByPrograme(Programe.TECHNIQUES_INFORMATIQUE)).thenReturn(List.of(application));
        StudentDetailsDto studentDetails =
                new StudentDetailsDto(2L, "Jane", "Doe", "1234567", "jane@test.com", Programe.TECHNIQUES_INFORMATIQUE);
        JobOfferDetailDTO offerDetails =
                JobOfferDetailDTO.builder().id(3L).title("Developer").companyName("Acme").durationInWeeks(12).build();
        when(jobApplicationSuiviMapper.toDtoList(List.of(application)))
                .thenReturn(List.of(new JobApplicationSuiviDto(
                        1L, Status.PENDING, null, null, studentDetails, offerDetails, null)));
        List<JobApplicationSuiviDto> result = service.getAllCandidatures(MANAGER);
        assertEquals(1, result.size());
        JobApplicationSuiviDto dto = result.get(0);
        assertEquals(1L, dto.id());
        assertEquals("Jane", dto.student().firstName());
        assertEquals("jane@test.com", dto.student().email());
        assertEquals("Acme", dto.jobOffer().getCompanyName());
        assertEquals(12, dto.jobOffer().getDurationInWeeks());
        assertEquals(Status.PENDING, dto.status());

        when(jobApplicationRepository.findAllWithStudentAndOfferByPrograme(Programe.TECHNIQUES_INFORMATIQUE)).thenReturn(List.of());
        assertTrue(service.getAllCandidatures(MANAGER).isEmpty());
    }

    private JobApplication makeJobApplication(long studentId, long employerId, long offerId) {
        Student student = studentOf(Programe.TECHNIQUES_INFORMATIQUE);
        ReflectionTestUtils.setField(student, "id", studentId);
        Employer employer = new Employer();
        ReflectionTestUtils.setField(employer, "id", employerId);
        JobOffer offer = new JobOffer();
        ReflectionTestUtils.setField(offer, "id", offerId);
        offer.setEmployer(employer);
        JobApplication application = new JobApplication();
        application.setStudent(student);
        application.setJobOffer(offer);
        return application;
    }

    private JobOffer validOffer() {
        JobOffer offer = new JobOffer();
        offer.setTitle("Software Developer Intern");
        offer.setDescription("Build and test web applications.");
        offer.setSalary("$22/hour");
        offer.setStartingDate(LocalDate.of(2026, 5, 4));
        offer.setDurationInWeeks(12);
        offer.setAdresse(Adresse.builder()
                .numeroCivic("123")
                .rue("Main Street")
                .ville("Montreal")
                .codePostal("H1A 1A1")
                .pays("Canada")
                .build());
        return offer;
    }

    // ── Internship Site Evaluation ────────────────────────────────────────────

    @Test
    void returnsPendingInternshipSitesWithCorrectData() {
        Student student = new Student();
        student.setFirstName("Alice");
        student.setLastName("Smith");
        student.setCredentials(Credentials.builder().email("alice@test.com").password("x").role(Role.STUDENT).build());

        Employer employer = new Employer();
        employer.setCompanyName("TechCorp");

        JobOffer offer = new JobOffer();
        offer.setEmployer(employer);
        offer.setStartingDate(LocalDate.of(2025, 1, 15));

        JobApplication application = new JobApplication();
        application.setId(1L);
        application.setStudent(student);
        application.setJobOffer(offer);

        when(jobApplicationRepository.findByStatusAndProgrameWithoutEvaluation(Status.WORKING, Programe.TECHNIQUES_INFORMATIQUE)).thenReturn(List.of(application));

        List<PendingInternshipSiteDto> result = service.getPendingInternshipSites(MANAGER);

        assertEquals(1, result.size());
        PendingInternshipSiteDto dto = result.get(0);
        assertEquals(1L, dto.id());
        assertEquals("Alice", dto.studentFirstName());
        assertEquals("Smith", dto.studentLastName());
        assertEquals("TechCorp", dto.companyName());
        assertEquals("2025-01-15", dto.startDate());
    }

    @Test
    void returnsNullStartDateWhenOfferHasNoStartDate() {
        Student student = new Student();
        student.setFirstName("Bob");
        student.setLastName("Jones");
        student.setCredentials(Credentials.builder().email("bob@test.com").password("x").role(Role.STUDENT).build());

        Employer employer = new Employer();
        employer.setCompanyName("Acme");

        JobOffer offer = new JobOffer();
        offer.setEmployer(employer);

        JobApplication application = new JobApplication();
        application.setId(2L);
        application.setStudent(student);
        application.setJobOffer(offer);

        when(jobApplicationRepository.findByStatusAndProgrameWithoutEvaluation(Status.WORKING, Programe.TECHNIQUES_INFORMATIQUE)).thenReturn(List.of(application));

        assertNull(service.getPendingInternshipSites(MANAGER).get(0).startDate());
    }

    @Test
    void submitsEvaluationForWorkingApplication() {
        JobApplication application = new JobApplication();
        application.setId(1L);
        application.setStudent(studentOf(Programe.TECHNIQUES_INFORMATIQUE));
        application.setStatus(Status.WORKING);

        when(jobApplicationRepository.findById(1L)).thenReturn(Optional.of(application));
        when(evaluationRepository.existsByJobApplicationId(1L)).thenReturn(false);

        assertDoesNotThrow(() -> service.submitInternshipSiteEvaluation(MANAGER, 1L, emptyDto()));
        verify(evaluationRepository).save(any(InternshipSiteEvaluation.class));
        verify(completionService).completeIfFullyEvaluated(application);
    }

    @Test
    void rejectsEvaluationWhenApplicationNotFound() {
        when(jobApplicationRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ApplicationNotFoundException.class,
                () -> service.submitInternshipSiteEvaluation(MANAGER, 99L, emptyDto()));
    }

    @Test
    void rejectsEvaluationWhenApplicationNotWorking() {
        JobApplication application = new JobApplication();
        application.setId(2L);
        application.setStudent(studentOf(Programe.TECHNIQUES_INFORMATIQUE));
        application.setStatus(Status.PENDING);

        when(jobApplicationRepository.findById(2L)).thenReturn(Optional.of(application));

        assertThrows(InvalidStateTransitionException.class,
                () -> service.submitInternshipSiteEvaluation(MANAGER, 2L, emptyDto()));
        verify(evaluationRepository, never()).save(any());
    }

    @Test
    void rejectsEvaluationWhenAlreadySubmitted() {
        JobApplication application = new JobApplication();
        application.setId(3L);
        application.setStudent(studentOf(Programe.TECHNIQUES_INFORMATIQUE));
        application.setStatus(Status.WORKING);

        when(jobApplicationRepository.findById(3L)).thenReturn(Optional.of(application));
        when(evaluationRepository.existsByJobApplicationId(3L)).thenReturn(true);

        assertThrows(OfferAlreadyProcessedException.class,
                () -> service.submitInternshipSiteEvaluation(MANAGER, 3L, emptyDto()));
        verify(evaluationRepository, never()).save(any());
    }

    // ── Programme scoping: a manager only handles their own programme ──────────

    @Test
    void managerCannotAccessCvOfAnotherProgramme() {
        StudentCv cv = new StudentCv();
        cv.setId(7L);
        cv.setStatus(Status.PENDING);
        cv.setStudent(studentOf(Programe.TECHNIQUE_GENIE_CIVIL));
        when(studentCvRepository.findById(7L)).thenReturn(Optional.of(cv));

        assertThrows(CvException.class, () -> service.getCvContent(MANAGER, 7L));
        assertThrows(CvException.class, () -> service.acceptCv(MANAGER, 7L));
        assertThrows(CvException.class, () -> service.declineCv(MANAGER, 7L, new FeedbackDto("no")));
        assertEquals(Status.PENDING, cv.getStatus());
        verify(studentCvRepository, never()).save(any());
    }

    @Test
    void managerCannotChangeOfferOfAnotherProgramme() {
        JobOffer offer = new JobOffer();
        offer.setId(11L);
        offer.setPrograme(Programe.TECHNIQUE_GENIE_CIVIL);
        offer.setStatus(Status.PENDING);
        when(jobOfferRepository.findById(11L)).thenReturn(Optional.of(offer));

        assertThrows(JobOfferNotFoundException.class, () -> service.acceptOffer(MANAGER, 11L));
        assertThrows(JobOfferNotFoundException.class, () -> service.refuseOffer(MANAGER, 11L, new FeedbackDto("no")));
        assertEquals(Status.PENDING, offer.getStatus());
    }

    @Test
    void listsOnlyOffersOfTheManagersProgramme() {
        JobOffer offer = new JobOffer();
        JobOfferDto dto = JobOfferDto.builder().id(1L).build();
        when(jobOfferRepository.findAllByStatusAndPrograme(Status.PENDING, Programe.TECHNIQUES_INFORMATIQUE))
                .thenReturn(List.of(offer));
        when(jobOfferMapper.toDtoListJobOffers(List.of(offer))).thenReturn(List.of(dto));

        assertEquals(List.of(dto), service.getPendingOffers(MANAGER));
    }

    @Test
    void managerCannotCreateContractForAnotherProgramme() {
        JobApplication application = makeJobApplication(1L, 2L, 4L);
        application.setStudent(studentOf(Programe.TECHNIQUE_GENIE_CIVIL));
        when(jobApplicationRepository.findById(5L)).thenReturn(Optional.of(application));

        assertThrows(ApplicationNotFoundException.class, () ->
                service.createContract(new CandidatureDto(5L, null, null, null, null, null), MANAGER));
        verifyNoInteractions(contractRepository);
    }

    @Test
    void managerCannotEvaluateSiteOfAnotherProgramme() {
        JobApplication application = new JobApplication();
        application.setId(6L);
        application.setStudent(studentOf(Programe.TECHNIQUE_GENIE_CIVIL));
        application.setStatus(Status.WORKING);
        when(jobApplicationRepository.findById(6L)).thenReturn(Optional.of(application));

        assertThrows(ApplicationNotFoundException.class,
                () -> service.submitInternshipSiteEvaluation(MANAGER, 6L, emptyDto()));
        verify(evaluationRepository, never()).save(any());
    }

    private static InternshipSiteEvaluationDto emptyDto() {
        return new InternshipSiteEvaluationDto(
                null, null, null, null, null, null, null,
                null, null, null, null, null, null,
                null, null, null, null, null, null,
                null, null, null, null, null, null,
                null, null, null, null, null, null,
                null, null, null, null, null, null
        );
    }
}

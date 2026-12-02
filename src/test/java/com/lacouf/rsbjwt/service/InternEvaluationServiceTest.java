package com.lacouf.rsbjwt.service;

import com.lacouf.rsbjwt.exception.ApplicationNotFoundException;
import com.lacouf.rsbjwt.exception.InvalidStateTransitionException;
import com.lacouf.rsbjwt.exception.OfferAlreadyProcessedException;
import com.lacouf.rsbjwt.model.Employer;
import com.lacouf.rsbjwt.model.Programe;
import com.lacouf.rsbjwt.model.InternEvaluation;
import com.lacouf.rsbjwt.model.JobApplication;
import com.lacouf.rsbjwt.model.JobOffer;
import com.lacouf.rsbjwt.model.NotificationType;
import com.lacouf.rsbjwt.model.Status;
import com.lacouf.rsbjwt.model.Student;
import com.lacouf.rsbjwt.repository.InternEvaluationRepository;
import com.lacouf.rsbjwt.repository.JobApplicationRepository;
import com.lacouf.rsbjwt.repository.ManagerRepository;
import com.lacouf.rsbjwt.service.dto.InternEvaluationDto;
import com.lacouf.rsbjwt.service.dto.PendingInternEvaluationDto;
import com.lacouf.rsbjwt.service.dto.SubmittedInternEvaluationDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InternEvaluationServiceTest {

    private static final String EMAIL = "employer@test.com";

    @Mock private EmployerService employerService;
    @Mock private JobApplicationRepository jobApplicationRepository;
    @Mock private InternEvaluationRepository evaluationRepository;
    @Mock private SystemeService systemeService;
    @Mock private ManagerRepository managerRepository;
    @Mock private InternshipCompletionService completionService;
    @InjectMocks private InternEvaluationService service;

    private Employer employer;
    private JobApplication application;
    private JobOffer offer;

    @BeforeEach
    void setUp() {
        employer = mock(Employer.class);
        lenient().when(employer.getId()).thenReturn(1L);
        lenient().when(employerService.findEmployerByEmail(EMAIL)).thenReturn(employer);

        offer = mock(JobOffer.class);
        lenient().when(offer.getEmployer()).thenReturn(employer);
        lenient().when(offer.getTitle()).thenReturn("Dev");
        lenient().when(offer.getStartingDate()).thenReturn(LocalDate.of(2026, 1, 5));
        lenient().when(offer.getEndDate()).thenReturn(LocalDate.of(2026, 3, 16));

        Student student = mock(Student.class);
        lenient().when(student.getFirstName()).thenReturn("Sophie");
        lenient().when(student.getLastName()).thenReturn("Tremblay");
        lenient().when(student.getFullName()).thenReturn("Sophie Tremblay");
        lenient().when(student.getPrograme()).thenReturn(Programe.TECHNIQUES_INFORMATIQUE);

        application = mock(JobApplication.class);
        lenient().when(application.getId()).thenReturn(5L);
        lenient().when(application.getJobOffer()).thenReturn(offer);
        lenient().when(application.getStudent()).thenReturn(student);
        lenient().when(application.getStatus()).thenReturn(Status.WORKING);
    }

    private InternEvaluationDto dto() {
        return new InternEvaluationDto(Map.of("productivity.pace", "TA"), "meets", "ok", true, 4, "oui",
                "comment", "Boss", "Manager", "Boss", "2026-03-01");
    }

    @Test
    void getPendingEvaluations_mapsPeriodAndNames() {
        when(jobApplicationRepository.findWorkingWithoutInternEvaluation(1L))
                .thenReturn(List.of(application));

        List<PendingInternEvaluationDto> result = service.getPendingEvaluations(EMAIL);

        assertEquals(1, result.size());
        assertEquals("Sophie", result.getFirst().studentFirstName());
        assertEquals("Dev", result.getFirst().jobTitle());
        assertEquals("2026-01-05", result.getFirst().startDate());
        assertEquals("2026-03-16", result.getFirst().endDate());
    }

    @Test
    void getSubmittedEvaluations_mapsEvaluationWithInternAndCompany() {
        InternEvaluation evaluation = new InternEvaluation();
        evaluation.setJobApplication(application);
        evaluation.setRatings(Map.of("quality.details", "TA"));
        evaluation.setGlobalAppraisal("meets");
        evaluation.setSignature("Boss");
        when(employer.getCompanyName()).thenReturn("CMR");
        when(managerRepository.findProgrameByEmail("gs@test.com")).thenReturn(Optional.of(Programe.TECHNIQUES_INFORMATIQUE));
        when(evaluationRepository.findAllWithApplicationByPrograme(Programe.TECHNIQUES_INFORMATIQUE)).thenReturn(List.of(evaluation));

        List<SubmittedInternEvaluationDto> result = service.getSubmittedEvaluations("gs@test.com");

        assertEquals(1, result.size());
        assertEquals("Tremblay", result.getFirst().studentLastName());
        assertEquals("CMR", result.getFirst().companyName());
        assertEquals("Dev", result.getFirst().jobTitle());
        assertEquals("TA", result.getFirst().ratings().get("quality.details"));
        assertEquals("meets", result.getFirst().globalAppraisal());
    }

    @Test
    void submitEvaluation_savesEvaluation() {
        when(jobApplicationRepository.findById(5L)).thenReturn(Optional.of(application));
        when(evaluationRepository.existsByJobApplicationId(5L)).thenReturn(false);
        when(evaluationRepository.save(any(InternEvaluation.class))).thenAnswer(call -> call.getArgument(0));

        service.submitEvaluation(5L, dto(), EMAIL);

        ArgumentCaptor<InternEvaluation> captor = ArgumentCaptor.forClass(InternEvaluation.class);
        verify(evaluationRepository).save(captor.capture());
        InternEvaluation saved = captor.getValue();
        assertEquals("TA", saved.getRatings().get("productivity.pace"));
        assertTrue(saved.getDiscussedWithIntern());
        assertEquals(4, saved.getSupervisionHoursPerWeek());
        assertEquals("Boss", saved.getSignature());
        verify(completionService).completeIfFullyEvaluated(application);
    }

    @Test
    void submitEvaluation_notifiesManagersWithInternAndJobTitle() {
        when(jobApplicationRepository.findById(5L)).thenReturn(Optional.of(application));
        when(evaluationRepository.existsByJobApplicationId(5L)).thenReturn(false);
        when(evaluationRepository.save(any(InternEvaluation.class))).thenAnswer(call -> call.getArgument(0));

        service.submitEvaluation(5L, dto(), EMAIL);

        ArgumentCaptor<String> message = ArgumentCaptor.forClass(String.class);
        verify(systemeService).notifyManagers(eq(Programe.TECHNIQUES_INFORMATIQUE), eq(NotificationType.EVALUATION), any(), message.capture());
        assertTrue(message.getValue().startsWith("notification.types.EVAL_SUBMITTED.message|Sophie Tremblay|Dev|"));
    }

    @Test
    void submitEvaluation_alreadySubmitted_doesNotNotifyManagers() {
        when(jobApplicationRepository.findById(5L)).thenReturn(Optional.of(application));
        when(evaluationRepository.existsByJobApplicationId(5L)).thenReturn(true);

        assertThrows(OfferAlreadyProcessedException.class, () -> service.submitEvaluation(5L, dto(), EMAIL));

        verifyNoInteractions(systemeService);
    }

    @Test
    void submitEvaluation_unknownApplication_throwsNotFound() {
        when(jobApplicationRepository.findById(5L)).thenReturn(Optional.empty());

        assertThrows(ApplicationNotFoundException.class, () -> service.submitEvaluation(5L, dto(), EMAIL));
        verify(evaluationRepository, never()).save(any());
    }

    @Test
    void submitEvaluation_otherEmployersApplication_throwsNotFound() {
        Employer other = mock(Employer.class);
        when(other.getId()).thenReturn(2L);
        when(offer.getEmployer()).thenReturn(other);
        when(jobApplicationRepository.findById(5L)).thenReturn(Optional.of(application));

        assertThrows(ApplicationNotFoundException.class, () -> service.submitEvaluation(5L, dto(), EMAIL));
        verify(evaluationRepository, never()).save(any());
    }

    @Test
    void submitEvaluation_notWorking_throwsInvalidState() {
        when(application.getStatus()).thenReturn(Status.CONTRACT_SIGNED);
        when(jobApplicationRepository.findById(5L)).thenReturn(Optional.of(application));

        assertThrows(InvalidStateTransitionException.class, () -> service.submitEvaluation(5L, dto(), EMAIL));
    }

    @Test
    void submitEvaluation_alreadySubmitted_throwsConflict() {
        when(jobApplicationRepository.findById(5L)).thenReturn(Optional.of(application));
        when(evaluationRepository.existsByJobApplicationId(5L)).thenReturn(true);

        assertThrows(OfferAlreadyProcessedException.class, () -> service.submitEvaluation(5L, dto(), EMAIL));
        verify(evaluationRepository, never()).save(any());
    }
}

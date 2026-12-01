package com.lacouf.rsbjwt.presentation;

import com.lacouf.rsbjwt.exception.*;

import com.lacouf.rsbjwt.model.Programe;
import com.lacouf.rsbjwt.model.Status;
import com.lacouf.rsbjwt.service.ContractService;
import com.lacouf.rsbjwt.service.GestionnaireService;
import com.lacouf.rsbjwt.service.InternEvaluationService;
import com.lacouf.rsbjwt.service.dto.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GestionnaireControllerWebMvcTest {

    @Mock
    private GestionnaireService service;
    @Mock
    private ContractService contractService;
    @Mock
    private InternEvaluationService internEvaluationService;
    private static final String EMAIL = "manager@example.com";
    private static final Authentication AUTH = new UsernamePasswordAuthenticationToken(EMAIL, null, List.of());
    private GestionnaireController controller;

    @BeforeEach
    void setUp() {
        controller = new GestionnaireController(service, contractService, internEvaluationService);
    }

    @Test
    void getsPendingCvsAndOffers() {
        PendingCvDto cv = PendingCvDto.builder().id(1L).build();
        JobOfferDto offer = JobOfferDto.builder().id(2L).build();
        when(service.getPendingCvs(EMAIL)).thenReturn(List.of(cv));
        when(service.getPendingOffers(EMAIL)).thenReturn(List.of(offer));

        assertEquals(List.of(cv), controller.getPendingCvs(AUTH).getBody());
        assertEquals(List.of(offer), controller.getPendingOffers(AUTH).getBody());
    }

    @Test
    void getsCvContent() {
        when(service.getCvContent(EMAIL, 1L)).thenReturn(new byte[]{1});
        assertEquals(HttpStatus.OK, controller.getCvContent(1L, AUTH).getStatusCode());

        when(service.getCvContent(EMAIL, 2L)).thenThrow(new CvException("errors.cvNotFound"));
        assertThrows(CvException.class, () -> controller.getCvContent(2L, AUTH));
    }

    @Test
    void acceptsAndDeclinesCv() {
        PendingCvDto accepted = PendingCvDto.builder().id(1L).build();
        when(service.acceptCv(EMAIL, 1L)).thenReturn(accepted);
        assertEquals(accepted, controller.acceptCv(1L, AUTH).getBody());

        when(service.acceptCv(EMAIL, 2L)).thenThrow(new CvException("errors.cvNotFound"));
        assertThrows(CvException.class, () -> controller.acceptCv(2L, AUTH));

        FeedbackDto feedback = new FeedbackDto("feedback");
        doNothing().when(service).declineCv(EMAIL, 1L, feedback);
        assertEquals(feedback, controller.declineCv(1L, feedback, AUTH).getBody());

        doThrow(new CvException("errors.cvNotFound")).when(service).declineCv(EMAIL, 2L, feedback);
        assertThrows(CvException.class, () -> controller.declineCv(2L, feedback, AUTH));
    }

    @Test
    void acceptsAndRefusesOffers() throws Throwable {
        JobOfferDto offer = JobOfferDto.builder().id(1L).build();
        FeedbackDto feedback = new FeedbackDto("feedback");
        when(service.acceptOffer(EMAIL, 1L)).thenReturn(offer);
        when(service.refuseOffer(EMAIL, 1L, feedback)).thenReturn(offer);
        assertEquals(offer, controller.acceptOffer(1L, AUTH).getBody());
        assertEquals(offer, controller.refuseOffer(1L, feedback, AUTH).getBody());

        when(service.acceptOffer(EMAIL, 2L)).thenThrow(new JobOfferNotFoundException("missing"));
        assertThrows(JobOfferNotFoundException.class, () -> controller.acceptOffer(2L, AUTH));
        when(service.refuseOffer(EMAIL, 2L, feedback)).thenThrow(new InvalidStateTransitionException("invalid"));
        assertThrows(InvalidStateTransitionException.class, () -> controller.refuseOffer(2L, feedback, AUTH));
    }

    @Test
    void getsAllCandidatures() {
        StudentDetailsDto student = new StudentDetailsDto(2L, "Jane", "Doe", "1234567", "jane@test.com", Programe.TECHNIQUES_INFORMATIQUE);
        JobOfferDetailDTO offer = JobOfferDetailDTO.builder().id(3L).title("Developer").companyName("Acme").durationInWeeks(12).build();
        JobApplicationSuiviDto dto = new JobApplicationSuiviDto(1L, Status.PENDING, null, null, student, offer, null);

        when(service.getAllCandidatures(EMAIL)).thenReturn(List.of(dto));
        assertEquals(List.of(dto), controller.getAllCandidatures(AUTH).getBody());
        assertEquals(HttpStatus.OK, controller.getAllCandidatures(AUTH).getStatusCode());

        when(service.getAllCandidatures(EMAIL)).thenReturn(List.of());
        assertEquals(List.of(), controller.getAllCandidatures(AUTH).getBody());
    }

    @Test
    void createsContractForAuthenticatedManager() {
        CandidatureDto candidatureDto = new CandidatureDto(5L, null, null, null, null, null);
        ContractDto contract = ContractDto.builder().id(10L).build();
        when(service.createContract(candidatureDto, EMAIL)).thenReturn(contract);

        var response = controller.createContract(candidatureDto, AUTH);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(contract, response.getBody());
        verify(service).createContract(candidatureDto, EMAIL);
    }

    @Test
    void getPendingInternshipSitesReturnsOkWithList() {
        PendingInternshipSiteDto site = new PendingInternshipSiteDto(1L, "Alice", "Smith", "TechCorp", "2025-01-15");
        when(service.getPendingInternshipSites(EMAIL)).thenReturn(List.of(site));

        var response = controller.getPendingInternshipSites(AUTH);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(List.of(site), response.getBody());
    }

    @Test
    void submitEvaluationReturnsOk() {
        InternshipSiteEvaluationDto dto = emptyDto();
        doNothing().when(service).submitInternshipSiteEvaluation(EMAIL, 1L, dto);

        assertEquals(HttpStatus.OK, controller.submitInternshipSiteEvaluation(1L, dto, AUTH).getStatusCode());
    }

    @Test
    void submitEvaluationPropagatesServiceExceptions() {
        InternshipSiteEvaluationDto dto = emptyDto();
        doThrow(new ApplicationNotFoundException()).when(service).submitInternshipSiteEvaluation(EMAIL, 1L, dto);
        assertThrows(ApplicationNotFoundException.class, () -> controller.submitInternshipSiteEvaluation(1L, dto, AUTH));

        doThrow(new OfferAlreadyProcessedException("errors.evaluationAlreadySubmitted"))
                .when(service).submitInternshipSiteEvaluation(EMAIL, 2L, dto);
        assertThrows(OfferAlreadyProcessedException.class, () -> controller.submitInternshipSiteEvaluation(2L, dto, AUTH));
    }

    @Test
    void getsSubmittedInternEvaluations() {
        SubmittedInternEvaluationDto evaluation = new SubmittedInternEvaluationDto(1L, "Bruno", "Lacroix", "CMR", "Stagiaire",
                Map.of("quality.details", "TA"), "meets", null, true, 4, "oui", null, "Boss", null, "Boss", null, null);
        when(internEvaluationService.getSubmittedEvaluations(EMAIL)).thenReturn(List.of(evaluation));

        var response = controller.getSubmittedInternEvaluations(AUTH);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(List.of(evaluation), response.getBody());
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

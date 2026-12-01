package com.lacouf.rsbjwt.presentation;

import com.lacouf.rsbjwt.model.Status;
import com.lacouf.rsbjwt.model.Programe;
import com.lacouf.rsbjwt.repository.UserAppRepository;
import com.lacouf.rsbjwt.security.JwtAuthenticationEntryPoint;
import com.lacouf.rsbjwt.security.JwtTokenProvider;
import com.lacouf.rsbjwt.security.SecurityConfiguration;
import com.lacouf.rsbjwt.exception.ApplicationNotFoundException;
import com.lacouf.rsbjwt.exception.InvalidCvException;
import com.lacouf.rsbjwt.model.InterviewStatus;
import com.lacouf.rsbjwt.model.InterviewType;
import com.lacouf.rsbjwt.exception.ApplicationStateException;
import com.lacouf.rsbjwt.exception.CvException;
import com.lacouf.rsbjwt.exception.InvalidStateTransitionException;
import com.lacouf.rsbjwt.exception.JobOfferUpdateException;
import com.lacouf.rsbjwt.model.InterviewType;
import com.lacouf.rsbjwt.service.EmployerService;
import com.lacouf.rsbjwt.service.InternEvaluationService;
import com.lacouf.rsbjwt.service.InterviewService;
import com.lacouf.rsbjwt.service.UserAppService;
import com.lacouf.rsbjwt.service.dto.AdresseDTO;
import com.lacouf.rsbjwt.service.dto.EmployerInterviewDto;
import com.lacouf.rsbjwt.service.dto.InternEvaluationDto;
import com.lacouf.rsbjwt.service.dto.PendingInternEvaluationDto;
import com.lacouf.rsbjwt.service.dto.InterviewResponseDto;
import com.lacouf.rsbjwt.service.dto.InterviewSlotDto;
import com.lacouf.rsbjwt.service.dto.ScheduleInterviewRequestDto;
import com.lacouf.rsbjwt.service.dto.CandidateDto;
import com.lacouf.rsbjwt.service.dto.CandidatureDto;
import com.lacouf.rsbjwt.service.dto.JobOfferCreateDTO;
import com.lacouf.rsbjwt.service.dto.JobOfferDetailDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest(EmployerController.class)
@Import(SecurityConfiguration.class)
@ActiveProfiles("test")
class EmployerControllerTest {

    @MockitoBean
    private UserAppService userAppService;

    @MockitoBean
    private EmployerService employerService;

    @MockitoBean
    private InterviewService interviewService;

    @MockitoBean
    private InternEvaluationService internEvaluationService;

    @Autowired
    private JsonMapper jsonMapper;

    @MockitoBean
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    @MockitoBean
    private UserAppRepository userAppRepository;

    @MockitoBean
    private JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;

    private AdresseDTO adresseDTO;
    private JobOfferCreateDTO jobOfferCreateDTO;
    private JobOfferDetailDTO jobOfferDetailDTO;
    private ScheduleInterviewRequestDto scheduleRequest;
    private InterviewResponseDto interviewResponseDto;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(webApplicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();

        adresseDTO = AdresseDTO.builder()
                .pays("Canada")
                .ville("Montréal")
                .rue("Sainte-Catherine")
                .numeroCivic("100")
                .codePostal("H2X 1Y5")
                .build();

        jobOfferCreateDTO = new JobOfferCreateDTO(
                "Développeur Java",
                "Description du poste",
                "Spring Boot, JPA",
                adresseDTO,
                "60000$",
                LocalDate.of(2025, 3, 1),
                12,
                Programe.TECHNIQUES_INFORMATIQUE,
                3
        );

        jobOfferDetailDTO = new JobOfferDetailDTO(
                1L,
                "Développeur Java",
                "Description du poste",
                "Spring Boot, JPA",
                adresseDTO,
                "60000$",
                Status.PENDING,
                LocalDate.now(),
                LocalDate.of(2025, 3, 1),
                12,
                Programe.TECHNIQUES_INFORMATIQUE,
                "ACME Inc."
        );

        scheduleRequest = new ScheduleInterviewRequestDto(
                1L, InterviewType.ONLINE, "https://zoom.us/j/123", null, "Bring portfolio",
                List.of(new InterviewSlotDto(null, LocalDate.of(2026, 11, 20), LocalTime.of(9, 0), LocalTime.of(10, 0), null))
        );

        interviewResponseDto = new InterviewResponseDto(
                10L, 1L, InterviewType.ONLINE, "https://zoom.us/j/123", null, "Bring portfolio",
                Instant.now(),
                List.of(new InterviewSlotDto(null, LocalDate.of(2026, 11, 20), LocalTime.of(9, 0), LocalTime.of(10, 0), null))
        );
    }

    // ===== POST /employer/addJobOffer =====

    @Test
    @DisplayName("Post /employer/addJobOffer")
    void add_Job_Offer_succes_devrai_retour_201() throws Exception {
        // ===== ARRANGE =====
        when(employerService.addJobOffer(any(JobOfferCreateDTO.class), anyString()))
                .thenReturn(jobOfferDetailDTO);

        // ===== ACT =====
        mockMvc.perform(post("/employer/addJobOffer")
                        .with(user("marie@acme.com").authorities(new SimpleGrantedAuthority("EMPLOYER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(jobOfferCreateDTO)))

                // ===== assert=====
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.title").value("Développeur Java"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.companyName").value("ACME Inc."));

        verify(employerService, times(1)).addJobOffer(any(JobOfferCreateDTO.class), anyString());
    }

    @Test
    @DisplayName("POST /employer/addJobOffer retourne 403 pour un non-employeur")
    void addJobOffer_wrongRole_returns403() throws Exception {
        mockMvc.perform(post("/employer/addJobOffer")
                        .with(user("student@test.com").authorities(new SimpleGrantedAuthority("STUDENT")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(jobOfferCreateDTO)))
                .andExpect(status().isForbidden());

        verify(employerService, never()).addJobOffer(any(), anyString());
    }

    @Test
    void addJobOffer_devraitRetourner400SiBodyInvalide() throws Exception {
        // ===== ARRANGE =====

        // ===== ACT =====
        mockMvc.perform(post("/employer/addJobOffer")
                        .with(user("marie@acme.com").authorities(new SimpleGrantedAuthority("EMPLOYER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                // ===== assert=====
                .andExpect(status().isBadRequest());   // 400

        verify(employerService, never()).addJobOffer(any(), anyString());
    }

    // ===== GET /employer =====

    @Test
    void getJobOffer_devraitRetournerLaListeDuService() throws Exception {
        // ───── ARRANGE ─────
        List<JobOfferDetailDTO> expected = List.of(
                new JobOfferDetailDTO(
                        1L,
                        "Développeur Java",
                        "Description du poste",
                        "Spring Boot, JPA",
                        adresseDTO,
                        "60000$",
                        Status.PENDING,
                        LocalDate.now(),
                        LocalDate.of(2025, 3, 1),
                        12,
                        Programe.TECHNIQUES_INFORMATIQUE,
                        "ACME Inc."
                ),
                new JobOfferDetailDTO(
                        2L,
                        "Designer UX",
                        "Description du poste 2",
                        "Figma, Sketch",
                        adresseDTO,
                        "50000$",
                        Status.ACCEPTED,
                        LocalDate.now(),
                        LocalDate.of(2025, 4, 1),
                        6,
                        Programe.TECHNIQUES_INFORMATIQUE,
                        "ACME Inc."
                )
        );
        when(employerService.getJobOffres(anyString())).thenReturn(expected);

        // ===== ACT =====
        mockMvc.perform(get("/employer")
                        .with(user("marie@acme.com").authorities(new SimpleGrantedAuthority("EMPLOYER"))))
                // ===== assert=====
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        verify(employerService).getJobOffres(anyString());
    }

    // ===== PUT /employer/updateJobOffer/{id} =====

    @Test
    void updateJobOffer_ok_returns200() throws Exception {
        when(employerService.updateRefusedJobOffer(eq(1L), any(JobOfferCreateDTO.class), anyString()))
                .thenReturn(Optional.of(jobOfferDetailDTO));

        mockMvc.perform(put("/employer/updateJobOffer/1")
                        .with(employer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(jobOfferCreateDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L));
    }

    @Test
    void updateJobOffer_notFound_returns404() throws Exception {
        when(employerService.updateRefusedJobOffer(eq(1L), any(JobOfferCreateDTO.class), anyString()))
                .thenReturn(Optional.empty());

        mockMvc.perform(put("/employer/updateJobOffer/1")
                        .with(employer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(jobOfferCreateDTO)))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateJobOffer_conflict_returns409() throws Exception {
        when(employerService.updateRefusedJobOffer(eq(1L), any(JobOfferCreateDTO.class), anyString()))
                .thenThrow(new JobOfferUpdateException());

        mockMvc.perform(put("/employer/updateJobOffer/1")
                        .with(employer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(jobOfferCreateDTO)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("errors.jobOfferUpdateFailed"));
    }

    // ===== GET /employer/{offerId}/candidates =====

    @Test
    @DisplayName("GET /employer/{id}/candidates retourne la liste")
    void getCandidates_returnsList() throws Exception {
        CandidateDto candidate = new CandidateDto(
                5L, 1L, "Jean", "Dupont", "jean@test.com",
                Instant.parse("2026-02-01T12:00:00Z"), Status.PENDING);
        when(employerService.getCandidates(1L, "marie@acme.com")).thenReturn(List.of(candidate));

        mockMvc.perform(get("/employer/1/candidates")
                        .with(user("marie@acme.com").authorities(new SimpleGrantedAuthority("EMPLOYER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].cvId").value(5))
                .andExpect(jsonPath("$[0].firstName").value("Jean"))
                .andExpect(jsonPath("$[0].lastName").value("Dupont"))
                .andExpect(jsonPath("$[0].email").value("jean@test.com"))
                .andExpect(jsonPath("$[0].status").value("PENDING"));
    }

    @Test
    @DisplayName("GET /employer/{id}/candidates liste vide retourne 200")
    void getCandidates_emptyList() throws Exception {
        when(employerService.getCandidates(1L, "marie@acme.com")).thenReturn(List.of());

        mockMvc.perform(get("/employer/1/candidates")
                        .with(user("marie@acme.com").authorities(new SimpleGrantedAuthority("EMPLOYER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @DisplayName("GET /employer/{id}/candidates refuse un étudiant")
    void getCandidates_studentForbidden() throws Exception {
        mockMvc.perform(get("/employer/1/candidates")
                        .with(user("student@test.com").authorities(new SimpleGrantedAuthority("STUDENT"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void getCandidates_notFound_returns404() throws Exception {
        when(employerService.getCandidates(1L, "marie@acme.com")).thenThrow(new ApplicationNotFoundException());
        mockMvc.perform(get("/employer/1/candidates").with(employer())).andExpect(status().isNotFound());
    }

    // ===== PUT /employer/{offerId}/candidates/{cvId}/reject =====

    @Test
    @DisplayName("PUT /employer/{id}/candidates/{cvId}/reject ne retient pas le candidat")
    void rejectCandidate_ok() throws Exception {
        when(employerService.rejectCandidate(1L, 5L, "marie@acme.com")).thenReturn(
                new CandidateDto(5L, 1L, "Jean", "Dupont", "jean@test.com",
                        Instant.parse("2026-02-01T12:00:00Z"), Status.DECLINED));

        mockMvc.perform(put("/employer/1/candidates/5/reject").with(employer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DECLINED"));
    }

    @Test
    void rejectCandidate_notFound_returns404() throws Exception {
        when(employerService.rejectCandidate(1L, 5L, "marie@acme.com")).thenThrow(new ApplicationNotFoundException());
        mockMvc.perform(put("/employer/1/candidates/5/reject").with(employer()))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectCandidate_closedApplication_returns409() throws Exception {
        when(employerService.rejectCandidate(1L, 5L, "marie@acme.com"))
                .thenThrow(new InvalidStateTransitionException("errors.applicationNotOpen"));
        mockMvc.perform(put("/employer/1/candidates/5/reject").with(employer()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("errors.applicationNotOpen"));
    }

    // ===== PUT /employer/{offerId}/candidates/{cvId}/hire =====

    @Test
    @DisplayName("PUT /employer/{id}/candidates/{cvId}/hire embauche le candidat")
    void hireStudent_ok() throws Exception {
        when(employerService.hireStudent(1L, 5L, "marie@acme.com")).thenReturn(
                new CandidateDto(5L, 1L, "Jean", "Dupont", "jean@test.com",
                        Instant.parse("2026-02-01T12:00:00Z"), Status.HIRE_PENDING));

        mockMvc.perform(put("/employer/1/candidates/5/hire").with(employer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("HIRE_PENDING"));
    }

    @Test
    void hireStudent_notFound_returns404() throws Exception {
        when(employerService.hireStudent(1L, 5L, "marie@acme.com")).thenThrow(new ApplicationNotFoundException());
        mockMvc.perform(put("/employer/1/candidates/5/hire").with(employer()))
                .andExpect(status().isNotFound());
    }

    @Test
    void hireStudent_invalidState_returns409() throws Exception {
        when(employerService.hireStudent(1L, 5L, "marie@acme.com")).thenThrow(new InvalidStateTransitionException("errors.offerNotAccepted"));
        mockMvc.perform(put("/employer/1/candidates/5/hire").with(employer()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("errors.offerNotAccepted"));
    }

    @Test
    @DisplayName("GET /employer/candidates/hire-pending retourne les offres d'embauche en attente de réponse")
    void getHirePendingCandidates_returnsList() throws Exception {
        CandidatureDto dto = new CandidatureDto(1L, null, null, Status.HIRE_PENDING, null, null);
        when(employerService.getHirePendingCandidates("marie@acme.com"))
                .thenReturn(List.of(dto));

        mockMvc.perform(get("/employer/candidates/hire-pending").with(employer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].status").value("HIRE_PENDING"));
    }

    // ===== GET /employer/candidates/{cvId}/cv =====

    @Test
    @DisplayName("GET /employer/candidates/{cvId}/cv retourne un PDF")
    void getCandidateCv_returnsPdf() throws Exception {
        when(employerService.getCandidateCv(5L, "marie@acme.com")).thenReturn(new byte[]{37, 80, 68, 70});

        mockMvc.perform(get("/employer/candidates/5/cv")
                        .with(user("marie@acme.com").authorities(new SimpleGrantedAuthority("EMPLOYER"))))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));
    }

    @Test
    void getCandidateCv_notOwned_returns404() throws Exception {
        when(employerService.getCandidateCv(5L, "marie@acme.com")).thenThrow(new ApplicationNotFoundException());
        mockMvc.perform(get("/employer/candidates/5/cv").with(employer())).andExpect(status().isNotFound());
    }

    @Test
    void getCandidateCv_invalidCv_returns404() throws Exception {
        when(employerService.getCandidateCv(5L, "marie@acme.com")).thenThrow(new CvException("errors.cvNotFound"));
        mockMvc.perform(get("/employer/candidates/5/cv").with(employer()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("errors.cvNotFound"));
    }

    // ===== POST /employer/interview/schedule =====

    @Test
    void scheduleInterview_success_returns201() throws Exception {
        when(interviewService.schedule(any(ScheduleInterviewRequestDto.class), anyString()))
                .thenReturn(interviewResponseDto);

        mockMvc.perform(post("/employer/interview/schedule")
                        .with(employer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(scheduleRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10L))
                .andExpect(jsonPath("$.candidatureId").value(1L))
                .andExpect(jsonPath("$.type").value("ONLINE"));

        verify(interviewService).schedule(any(), anyString());
    }

    @Test
    void scheduleInterview_wrongRole_returns403() throws Exception {
        mockMvc.perform(post("/employer/interview/schedule")
                        .with(user("student@test.com").authorities(new SimpleGrantedAuthority("STUDENT")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(scheduleRequest)))
                .andExpect(status().isForbidden());

        verify(interviewService, never()).schedule(any(), any());
    }

    @Test
    void scheduleInterview_invalidBody_returns400() throws Exception {
        mockMvc.perform(post("/employer/interview/schedule")
                        .with(employer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verify(interviewService, never()).schedule(any(), any());
    }

    @Test
    void scheduleInterview_notFound_returns404() throws Exception {
        when(interviewService.schedule(any(ScheduleInterviewRequestDto.class), anyString()))
                .thenThrow(new ApplicationNotFoundException());

        mockMvc.perform(post("/employer/interview/schedule")
                        .with(employer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(scheduleRequest)))
                .andExpect(status().isNotFound());
    }

    // ===== GET /employer/interviews =====

    @Test
    void getInterviews_returnsEmployerInterviews() throws Exception {
        EmployerInterviewDto interview = new EmployerInterviewDto(
                10L, 1L, 3L, "Développeur Java", "Jean", "Dupont", "jean@test.com",
                InterviewType.ONLINE, "https://zoom.us/j/123", null, "Bring portfolio",
                Instant.parse("2026-11-01T12:00:00Z"),
                List.of(new InterviewSlotDto(null, LocalDate.of(2026, 11, 20), LocalTime.of(9, 0), LocalTime.of(10, 0), null)),
                InterviewStatus.PENDING, null, 7L, Status.INTERVIEW_SCHEDULED);
        when(interviewService.getEmployerInterviews("marie@acme.com")).thenReturn(List.of(interview));

        mockMvc.perform(get("/employer/interviews").with(employer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].offerTitle").value("Développeur Java"))
                .andExpect(jsonPath("$[0].studentFirstName").value("Jean"))
                .andExpect(jsonPath("$[0].studentLastName").value("Dupont"))
                .andExpect(jsonPath("$[0].type").value("ONLINE"))
                .andExpect(jsonPath("$[0].slots.length()").value(1));
    }

    @Test
    void getInterviews_wrongRole_returns403() throws Exception {
        mockMvc.perform(get("/employer/interviews")
                        .with(user("student@test.com").authorities(new SimpleGrantedAuthority("STUDENT"))))
                .andExpect(status().isForbidden());

        verify(interviewService, never()).getEmployerInterviews(any());
    }

    @Test
    @DisplayName("GET /employer/interns/evaluation returns the interns awaiting evaluation")
    void getPendingInternEvaluations_returnsList() throws Exception {
        when(internEvaluationService.getPendingEvaluations("marie@acme.com")).thenReturn(List.of(
                new PendingInternEvaluationDto(5L, "Sophie", "Tremblay", "Dev", "2026-01-05", "2026-03-16")));

        mockMvc.perform(get("/employer/interns/evaluation").with(employer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(5))
                .andExpect(jsonPath("$[0].studentFirstName").value("Sophie"))
                .andExpect(jsonPath("$[0].endDate").value("2026-03-16"));
    }

    @Test
    @DisplayName("POST /employer/interns/{id}/evaluation submits a valid evaluation")
    void submitInternEvaluation_valid_returns200() throws Exception {
        mockMvc.perform(post("/employer/interns/5/evaluation").with(employer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(validInternEvaluation())))
                .andExpect(status().isOk());

        verify(internEvaluationService).submitEvaluation(eq(5L), any(InternEvaluationDto.class), eq("marie@acme.com"));
    }

    @Test
    @DisplayName("POST /employer/interns/{id}/evaluation rejects an evaluation without signature")
    void submitInternEvaluation_missingSignature_returns400() throws Exception {
        InternEvaluationDto unsigned = new InternEvaluationDto(Map.of("quality.details", "TA"), "meets", null,
                true, null, "oui", null, "Marie", null, "", null);

        mockMvc.perform(post("/employer/interns/5/evaluation").with(employer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(unsigned)))
                .andExpect(status().isBadRequest());

        verify(internEvaluationService, never()).submitEvaluation(any(), any(), any());
    }

    @Test
    @DisplayName("GET /employer/interns/evaluation is forbidden for students")
    void getPendingInternEvaluations_wrongRole_returns403() throws Exception {
        mockMvc.perform(get("/employer/interns/evaluation")
                        .with(user("student@test.com").authorities(new SimpleGrantedAuthority("STUDENT"))))
                .andExpect(status().isForbidden());

        verify(internEvaluationService, never()).getPendingEvaluations(any());
    }

    // ===== helpers =====

    private static InternEvaluationDto validInternEvaluation() {
        return new InternEvaluationDto(Map.of("quality.details", "TA"), "meets", "ok", true, 4, "oui",
                "comment", "Marie", "Manager", "Marie", "2026-03-01");
    }

    private static RequestPostProcessor employer() {
        return user("marie@acme.com").authorities(new SimpleGrantedAuthority("EMPLOYER"));
    }
}

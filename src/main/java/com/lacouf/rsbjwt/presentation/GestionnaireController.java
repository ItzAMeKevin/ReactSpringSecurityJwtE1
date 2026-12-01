package com.lacouf.rsbjwt.presentation;

import com.lacouf.rsbjwt.service.GestionnaireService;
import com.lacouf.rsbjwt.service.InternEvaluationService;
import com.lacouf.rsbjwt.service.ContractService;
import com.lacouf.rsbjwt.service.dto.*;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import org.springframework.security.core.Authentication;

@RestController
@RequestMapping("/gestionnaire")
@RequiredArgsConstructor
public class GestionnaireController {

    private final GestionnaireService gestionnaireService;
    private final ContractService contractService;
    private final InternEvaluationService internEvaluationService;

    @GetMapping("/cv/pending")
    @PreAuthorize("hasAuthority('MANAGER')")
    public ResponseEntity<List<PendingCvDto>> getPendingCvs(Authentication authentication) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(gestionnaireService.getPendingCvs(authentication.getName()));
    }

    @GetMapping("/cv/{cvId}/content")
    @PreAuthorize("hasAuthority('MANAGER')")
    public ResponseEntity<byte[]> getCvContent(@PathVariable Long cvId, Authentication authentication) {
        byte[] content = gestionnaireService.getCvContent(authentication.getName(), cvId);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .body(content);
    }

    @PutMapping("/cv/{cvId}/accept")
    @PreAuthorize("hasAuthority('MANAGER')")
    public ResponseEntity<PendingCvDto> acceptCv(@PathVariable Long cvId, Authentication authentication) {
        return ResponseEntity.ok().body(gestionnaireService.acceptCv(authentication.getName(), cvId));
    }

    @PutMapping("/cv/{cvId}/decline")
    @PreAuthorize("hasAuthority('MANAGER')")
    public ResponseEntity<FeedbackDto> declineCv(@PathVariable Long cvId, @Valid @RequestBody FeedbackDto feedbackRequest,
                                                Authentication authentication) {
        gestionnaireService.declineCv(authentication.getName(), cvId, feedbackRequest);
        return ResponseEntity.ok(feedbackRequest);
    }

    // ── Candidature Tracking ──────────────────────────────────────────────────

    @GetMapping("/candidatures")
    @PreAuthorize("hasAuthority('MANAGER')")
    public ResponseEntity<List<JobApplicationSuiviDto>> getAllCandidatures(Authentication authentication) {
        return ResponseEntity.ok(gestionnaireService.getAllCandidatures(authentication.getName()));
    }

    // ── Job Offer Management ──────────────────────────────────────────────────

    @GetMapping("/offres/pending")
    @PreAuthorize("hasAuthority('MANAGER')")
    public ResponseEntity<List<JobOfferDto>> getPendingOffers(Authentication authentication) {
        return ResponseEntity.ok(gestionnaireService.getPendingOffers(authentication.getName()));
    }

    @PutMapping("/offres/{id}/accept")
    @PreAuthorize("hasAuthority('MANAGER')")
    public ResponseEntity<JobOfferDto> acceptOffer(@PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(gestionnaireService.acceptOffer(authentication.getName(), id));
    }

    @PutMapping("/offres/{id}/refuse")
    @PreAuthorize("hasAuthority('MANAGER')")
    public ResponseEntity<JobOfferDto> refuseOffer(@PathVariable Long id, @Valid @RequestBody FeedbackDto feedbackRequest,
                                               Authentication authentication) {
        return ResponseEntity.ok(gestionnaireService.refuseOffer(authentication.getName(), id, feedbackRequest));
    }

    @PostMapping("/contract/create")
    @PreAuthorize("hasAuthority('MANAGER')")
    public ResponseEntity<ContractDto> createContract(
            @Valid @RequestBody CandidatureDto candidatureDto,
            Authentication authentication) {
        return ResponseEntity.ok(gestionnaireService.createContract(candidatureDto, authentication.getName()));
    }

    @GetMapping("/contract/{contractId}")
    @PreAuthorize("hasAuthority('MANAGER')")
    public ResponseEntity<ContractDto> getContract(
            @PathVariable Long contractId,
            Authentication authentication) {
        return ResponseEntity.ok(contractService.getManagerContract(authentication, contractId));
    }

    @GetMapping("/contract/application/{applicationId}")
    @PreAuthorize("hasAuthority('MANAGER')")
    public ResponseEntity<ContractDto> getContractForApplication(
            @PathVariable Long applicationId,
            Authentication authentication) {
        return ResponseEntity.ok(contractService.getManagerContractForApplication(authentication, applicationId));
    }

    @PostMapping("/contract/{contractId}/sign")
    @PreAuthorize("hasAuthority('MANAGER')")
    public ResponseEntity<ContractDto> signContract(
            @PathVariable Long contractId,
            Authentication authentication) {
        return ResponseEntity.ok(contractService.signManagerContract(authentication, contractId));
    }

    // ── Internship Site Evaluation ────────────────────────────────────────────

    @GetMapping("/milieux/evaluation")
    @PreAuthorize("hasAuthority('MANAGER')")
    public ResponseEntity<List<PendingInternshipSiteDto>> getPendingInternshipSites(Authentication authentication) {
        return ResponseEntity.ok(gestionnaireService.getPendingInternshipSites(authentication.getName()));
    }

    @PostMapping("/milieux/{id}/evaluation")
    @PreAuthorize("hasAuthority('MANAGER')")
    public ResponseEntity<Void> submitInternshipSiteEvaluation(
            @PathVariable Long id,
            @Valid @RequestBody InternshipSiteEvaluationDto dto,
            Authentication authentication) {
        gestionnaireService.submitInternshipSiteEvaluation(authentication.getName(), id, dto);
        return ResponseEntity.ok().build();
    }

    // ── Intern Evaluations (filled by employers) ──────────────────────────────

    @GetMapping("/interns/evaluations")
    @PreAuthorize("hasAuthority('MANAGER')")
    public ResponseEntity<List<SubmittedInternEvaluationDto>> getSubmittedInternEvaluations(Authentication authentication) {
        return ResponseEntity.ok(internEvaluationService.getSubmittedEvaluations(authentication.getName()));
    }
}

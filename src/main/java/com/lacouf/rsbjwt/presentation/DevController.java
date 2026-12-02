package com.lacouf.rsbjwt.presentation;

import com.lacouf.rsbjwt.model.JobApplication;
import com.lacouf.rsbjwt.model.JobOffer;
import com.lacouf.rsbjwt.model.Notification;
import com.lacouf.rsbjwt.model.Status;
import com.lacouf.rsbjwt.model.StudentCv;
import com.lacouf.rsbjwt.repository.JobApplicationRepository;
import com.lacouf.rsbjwt.repository.JobOfferRepository;
import com.lacouf.rsbjwt.repository.NotificationRepository;
import com.lacouf.rsbjwt.repository.StudentCvRepository;
import com.lacouf.rsbjwt.service.ContractService;
import com.lacouf.rsbjwt.service.GestionnaireService;
import com.lacouf.rsbjwt.service.InternEvalReminderScheduler;
import com.lacouf.rsbjwt.service.StudentCvService;
import com.lacouf.rsbjwt.service.SystemeService;
import com.lacouf.rsbjwt.service.dto.CandidatureDto;
import com.lacouf.rsbjwt.service.dto.ContractDto;
import com.lacouf.rsbjwt.service.dto.CvMetaDataDto;
import com.lacouf.rsbjwt.service.SiteEvalReminderScheduler;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Demo helpers: lets the front-end dev toolbar run the 8:00 daily jobs on demand. */
@RestController
@RequestMapping("/dev")
@Profile("!test")
@ConditionalOnProperty(name = "app.dev-tools", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class DevController {

    private final InternEvalReminderScheduler internEvalReminderScheduler;
    private final SiteEvalReminderScheduler siteEvalReminderScheduler;
    private final JobOfferRepository jobOfferRepository;
    private final StudentCvRepository studentCvRepository;
    private final StudentCvService studentCvService;
    private final JobApplicationRepository jobApplicationRepository;
    private final NotificationRepository notificationRepository;
    private final GestionnaireService gestionnaireService;
    private final ContractService contractService;
    private final SystemeService systemeService;
    private final EntityManager entityManager;

    private static final String ALICE_EMAIL = "alice.bouchard@etudiant.ca";
    private static final String CMRC_EMAIL = "stages@cmr.ca";
    private static final String NADIA_EMAIL = "nadia.cote@cegep-demo.ca";
    private static final String FULLSTACK_OFFER_TITLE = "Développeur full-stack Java/React";
    private static final List<String> DEMO_CANDIDATES = List.of("lucas.gagnon@etudiant.ca", "sophie.tremblay@etudiant.ca");

    @PostMapping("/run-reminders")
    public ResponseEntity<Void> runReminders() {
        internEvalReminderScheduler.sendEvalReminders();
        siteEvalReminderScheduler.sendSiteEvalReminders();
        return ResponseEntity.ok().build();
    }

    /** Makes Lucas and Sophie apply to the Nexus full-stack offer with their validated CV (skips whoever has none or already applied). */
    @PostMapping("/apply-candidates")
    public ResponseEntity<String> applyCandidates() {
        JobOffer offer = jobOfferRepository.findAll().stream()
                .filter(o -> FULLSTACK_OFFER_TITLE.equals(o.getTitle()) && o.getStatus() == Status.ACCEPTED)
                .findFirst()
                .orElse(null);
        if (offer == null) return ResponseEntity.notFound().build();

        StringBuilder applied = new StringBuilder();
        for (String email : DEMO_CANDIDATES) {
            studentCvRepository.findByStudentCredentialsEmailOrderByUploadedAtDesc(email).stream()
                    .filter(cv -> cv.getStatus() == Status.ACCEPTED)
                    .findFirst()
                    .ifPresent(cv -> applied.append(applyQuietly(offer, cv, email)));
        }
        return ResponseEntity.ok(applied.isEmpty() ? "Personne n'a pu postuler" : applied.toString().trim());
    }

    private String applyQuietly(JobOffer offer, StudentCv cv, String email) {
        try {
            CvMetaDataDto dto = new CvMetaDataDto();
            dto.setId(cv.getId());
            studentCvService.applyToJobOffer(offer.getId(), dto);
            return email.split("\\.")[0] + " ";
        } catch (Exception alreadyApplied) {
            return "";
        }
    }

    /**
     * Fast-forwards every fully signed contract: the stage starts now and ends in two days,
     * then the daily jobs run so the evaluation reminders are sent immediately.
     */
    @PostMapping("/start-internships")
    @Transactional
    public ResponseEntity<String> startInternships() {
        LocalDate today = LocalDate.now();
        int started = 0;
        for (JobApplication application : jobApplicationRepository.findByStatusWithEmployer(Status.CONTRACT_SIGNED)) {
            JobOffer offer = application.getJobOffer();
            offer.setStartingDate(today.minusWeeks(offer.getDurationInWeeks()).plusDays(2));
            application.startInternship();
            started++;
        }
        runReminders();
        return ResponseEntity.ok(started + " stage(s) démarré(s)");
    }

    /**
     * Runs Alice's whole contract flow with the real services: Nadia generates the contract, then Nadia,
     * Alice and CMR sign it with a drawn signature. The stage starts on the third signature (its start date is past).
     * Safe to press twice: it resumes where the contract is, and does nothing once everything is signed.
     */
    @PostMapping("/sign-alice-contract")
    public ResponseEntity<String> signAliceContract() {
        JobApplication application = Stream.of(Status.AWAITING_CONTRACT, Status.AWAITING_SIGNATURES)
                .flatMap(status -> jobApplicationRepository.findByStudentEmailAndStatus(ALICE_EMAIL, status).stream())
                .findFirst()
                .orElse(null);
        if (application == null) return ResponseEntity.ok("Le contrat d'Alice est déjà signé");

        ContractDto contract = gestionnaireService.createContract(
                new CandidatureDto(application.getId(), null, null, null, null, null), NADIA_EMAIL);
        byte[] signature = drawSignature();

        // One persistence context spans this whole request: clear it between steps so each one reloads fresh state.
        entityManager.clear();
        if (!contract.isSignedByManager()) {
            Authentication nadia = asUser(NADIA_EMAIL);
            systemeService.saveSignature(nadia, signature);
            contractService.signManagerContract(nadia, contract.getId());
            entityManager.clear();
        }
        if (!contract.isSignedByStudent()) {
            contractService.signContract(asUser(ALICE_EMAIL), contract.getId(), signature);
            entityManager.clear();
        }
        if (!contract.isSignedByEmployer()) {
            contractService.signContract(asUser(CMRC_EMAIL), contract.getId(), signature);
        }
        return ResponseEntity.ok("Contrat d'Alice signé par les trois parties");
    }

    private static Authentication asUser(String email) {
        return new UsernamePasswordAuthenticationToken(email, null, List.of());
    }

    private static byte[] drawSignature() {
        BufferedImage image = new BufferedImage(360, 108, BufferedImage.TYPE_INT_ARGB);
        var graphics = image.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setColor(new Color(20, 30, 90));
        graphics.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D.Float curve = new Path2D.Float();
        curve.moveTo(20, 70);
        curve.curveTo(60, 10, 90, 100, 130, 40);
        curve.curveTo(160, 0, 190, 90, 230, 50);
        curve.curveTo(260, 20, 290, 80, 340, 45);
        graphics.draw(curve);
        graphics.dispose();
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    @PostMapping("/clear-notifications")
    @Transactional
    public ResponseEntity<Void> clearNotifications(Authentication authentication) {
        List<Notification> notifications = notificationRepository.findByUser_Credentials_Email(authentication.getName());
        notifications.forEach(notification -> notification.setStatus(Status.READ));
        return ResponseEntity.ok().build();
    }
}

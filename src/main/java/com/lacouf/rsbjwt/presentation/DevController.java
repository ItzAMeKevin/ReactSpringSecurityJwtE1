package com.lacouf.rsbjwt.presentation;

import com.lacouf.rsbjwt.model.JobOffer;
import com.lacouf.rsbjwt.model.Status;
import com.lacouf.rsbjwt.model.StudentCv;
import com.lacouf.rsbjwt.repository.JobOfferRepository;
import com.lacouf.rsbjwt.repository.StudentCvRepository;
import com.lacouf.rsbjwt.service.InternEvalReminderScheduler;
import com.lacouf.rsbjwt.service.StudentCvService;
import com.lacouf.rsbjwt.service.dto.CvMetaDataDto;
import com.lacouf.rsbjwt.service.SiteEvalReminderScheduler;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import java.util.List;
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
}

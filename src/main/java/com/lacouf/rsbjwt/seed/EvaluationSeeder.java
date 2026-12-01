package com.lacouf.rsbjwt.seed;

import com.lacouf.rsbjwt.model.InternEvaluation;
import com.lacouf.rsbjwt.model.InternshipSiteEvaluation;
import com.lacouf.rsbjwt.model.JobApplication;
import com.lacouf.rsbjwt.model.JobOffer;
import com.lacouf.rsbjwt.model.StudentCv;
import com.lacouf.rsbjwt.repository.InternEvaluationRepository;
import com.lacouf.rsbjwt.repository.InternshipSiteEvaluationRepository;
import com.lacouf.rsbjwt.repository.JobApplicationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import static com.lacouf.rsbjwt.seed.CvSeeder.EMILIE_CV;
import static com.lacouf.rsbjwt.seed.CvSeeder.LUCAS_CV;
import static com.lacouf.rsbjwt.seed.CvSeeder.THEO_CV;
import static com.lacouf.rsbjwt.seed.JobOfferSeeder.NEXUS_COMPLETED_OFFER_TITLE;
import static com.lacouf.rsbjwt.seed.JobOfferSeeder.NEXUS_QA_OFFER_TITLE;
import static com.lacouf.rsbjwt.seed.UserSeeder.EMILIE_EMAIL;
import static com.lacouf.rsbjwt.seed.UserSeeder.LUCAS_EMAIL;
import static com.lacouf.rsbjwt.seed.UserSeeder.NEXUS_EMAIL;
import static com.lacouf.rsbjwt.seed.UserSeeder.THEO_EMAIL;

/**
 * Seeds every combination of the two evaluations so the demo shows the whole life cycle:
 * Lucas has both (stage terminé), Émilie only the employer's, Théo only the GS's, and
 * Bruno and Jaime (other seeders) have none.
 */
@Component
@RequiredArgsConstructor
class EvaluationSeeder {

    private static final String NEXUS_SUPERVISOR = "Karine Roy";
    private static final String NEXUS_COMPANY = "Nexus Technologies inc.";
    private static final String GS_TEACHER = "Marie Leclerc";
    private static final List<String> CRITERIA = List.of(
            "productivity.planning", "productivity.directives", "productivity.pace", "productivity.priorities",
            "productivity.deadlines", "quality.mandates", "quality.details", "quality.checking",
            "quality.improvement", "quality.analysis", "relations.contacts", "relations.team", "relations.culture",
            "relations.collaboration", "relations.criticism", "relations.respect", "relations.listening",
            "skills.interest", "skills.ideas", "skills.initiative", "skills.safety", "skills.responsibility",
            "skills.punctuality");

    private final CvSeeder cvSeeder;
    private final JobOfferSeeder jobOfferSeeder;
    private final JobApplicationRepository jobApplicationRepository;
    private final InternEvaluationRepository internEvaluationRepository;
    private final InternshipSiteEvaluationRepository siteEvaluationRepository;

    @Transactional
    void seed() {
        JobApplication lucas = applicationOf(NEXUS_COMPLETED_OFFER_TITLE, LUCAS_EMAIL, LUCAS_CV);
        seedInternEvaluation(lucas, "Lucas a bien progressé et s'est rapidement intégré à l'équipe de support.",
                "Stagiaire fiable et autonome. Nous l'accueillerions volontiers à nouveau.");
        seedSiteEvaluation(lucas, "Lucas Gagnon", "Milieu accueillant, encadrement régulier et tâches variées.");

        JobApplication emilie = applicationOf(NEXUS_QA_OFFER_TITLE, EMILIE_EMAIL, EMILIE_CV);
        seedInternEvaluation(emilie, "Émilie livre des scénarios de test clairs et complets.",
                "Très rigoureuse. L'évaluation du milieu par le gestionnaire est encore à faire.");

        JobApplication theo = applicationOf(NEXUS_QA_OFFER_TITLE, THEO_EMAIL, THEO_CV);
        seedSiteEvaluation(theo, "Théo Girard", "Bon encadrement. L'évaluation du stagiaire par l'employeur est encore à faire.");
    }

    private JobApplication applicationOf(String offerTitle, String studentEmail, String cvFileName) {
        JobOffer offer = jobOfferSeeder.findOffer(NEXUS_EMAIL, offerTitle)
                .orElseThrow(() -> new IllegalStateException("Seed: offre introuvable " + offerTitle));
        StudentCv cv = cvSeeder.findCv(studentEmail, cvFileName)
                .orElseThrow(() -> new IllegalStateException("Seed: CV introuvable " + cvFileName));
        return jobApplicationRepository.findByOfferIdAndCvIdWithStudent(offer.getId(), cv.getId())
                .orElseThrow(() -> new IllegalStateException("Seed: candidature introuvable pour " + studentEmail));
    }

    private void seedInternEvaluation(JobApplication application, String appraisalDetails, String comments) {
        if (internEvaluationRepository.existsByJobApplicationId(application.getId())) return;
        internEvaluationRepository.save(buildInternEvaluation(application, appraisalDetails, comments));
    }

    private void seedSiteEvaluation(JobApplication application, String internName, String comments) {
        if (siteEvaluationRepository.existsByJobApplicationId(application.getId())) return;
        siteEvaluationRepository.save(buildSiteEvaluation(application, internName, comments));
    }

    private InternEvaluation buildInternEvaluation(JobApplication application, String appraisalDetails, String comments) {
        InternEvaluation evaluation = new InternEvaluation();
        evaluation.setJobApplication(application);
        evaluation.setRatings(CRITERIA.stream().collect(Collectors.toMap(criterion -> criterion, criterion -> "TA")));
        evaluation.getRatings().put("productivity.pace", "PA");
        evaluation.getRatings().put("skills.initiative", "PA");
        evaluation.setGlobalAppraisal("meets");
        evaluation.setAppraisalDetails(appraisalDetails);
        evaluation.setDiscussedWithIntern(true);
        evaluation.setSupervisionHoursPerWeek(5);
        evaluation.setWelcomeAgain("oui");
        evaluation.setComments(comments);
        evaluation.setEvaluatorName(NEXUS_SUPERVISOR);
        evaluation.setEvaluatorRole("Superviseure du stage");
        evaluation.setSignature(NEXUS_SUPERVISOR);
        evaluation.setSignatureDate(LocalDate.now().minusWeeks(1).toString());
        return evaluation;
    }

    private InternshipSiteEvaluation buildSiteEvaluation(JobApplication application, String internName, String comments) {
        InternshipSiteEvaluation evaluation = new InternshipSiteEvaluation();
        evaluation.setJobApplication(application);
        evaluation.setCompanyName(NEXUS_COMPANY);
        evaluation.setContactPerson(NEXUS_SUPERVISOR);
        evaluation.setInternName(internName);
        evaluation.setInternshipDate(application.getJobOffer().getStartingDate().toString());
        evaluation.setInternshipNumber(1);
        evaluation.setTasks("TA");
        evaluation.setOnboarding("TA");
        evaluation.setSupervision("TA");
        evaluation.setSalary("TA");
        evaluation.setCommunication("TA");
        evaluation.setEquipment("TA");
        evaluation.setWorkload("PA");
        evaluation.setHealthSafety("TA");
        evaluation.setWorkAtmosphere("TA");
        evaluation.setPublicTransit("PA");
        evaluation.setComments(comments);
        evaluation.setTeacherSignature(GS_TEACHER);
        evaluation.setSignatureDate(LocalDate.now().minusDays(3).toString());
        return evaluation;
    }
}

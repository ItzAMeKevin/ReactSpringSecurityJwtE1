package com.lacouf.rsbjwt.service;

import com.lacouf.rsbjwt.model.JobApplication;
import com.lacouf.rsbjwt.model.JobOffer;
import com.lacouf.rsbjwt.model.NotificationType;
import com.lacouf.rsbjwt.model.Status;
import com.lacouf.rsbjwt.model.Student;
import com.lacouf.rsbjwt.repository.InternshipSiteEvaluationRepository;
import com.lacouf.rsbjwt.repository.JobApplicationRepository;
import com.lacouf.rsbjwt.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Component
@RequiredArgsConstructor
public class SiteEvalReminderScheduler {

    static final String MESSAGE_KEY = "notification.types.SITE_EVAL_REQUIRED.message";

    private final JobApplicationRepository jobApplicationRepository;
    private final InternshipSiteEvaluationRepository siteEvaluationRepository;
    private final NotificationRepository notificationRepository;
    private final SystemeService systemeService;

    @Scheduled(cron = "0 0 8 * * *")
    @Transactional
    public void sendSiteEvalReminders() {
        LocalDate warningDate = LocalDate.now().plusDays(InternEvalReminderScheduler.DAYS_BEFORE_END);

        jobApplicationRepository.findByStatusWithEmployer(Status.WORKING).stream()
                .filter(app -> isEndingBy(app.getJobOffer(), warningDate))
                .filter(app -> !siteEvaluationRepository.existsByJobApplicationId(app.getId()))
                .filter(this::shouldNotify)
                .forEach(this::sendReminder);
    }

    private boolean isEndingBy(JobOffer offer, LocalDate warningDate) {
        LocalDate endDate = offer.getEndDate();
        return endDate != null && !endDate.isAfter(warningDate);
    }

    private boolean shouldNotify(JobApplication app) {
        return notificationRepository
                .findTopByNotificationTypeAndReferenceIdAndMessageStartingWithOrderByCreationDateDesc(
                        NotificationType.EVALUATION, app.getId(), MESSAGE_KEY)
                .map(last -> last.getCreationDate().isBefore(
                        Instant.now().minus(InternEvalReminderScheduler.RETRY_AFTER_DAYS, ChronoUnit.DAYS)))
                .orElse(true);
    }

    private void sendReminder(JobApplication app) {
        JobOffer offer = app.getJobOffer();
        Student intern = app.getStudent();
        String message = MESSAGE_KEY
                + "|" + intern.getFirstName() + " " + intern.getLastName()
                + "|" + offer.getEmployer().getCompanyName()
                + "|" + (offer.getTitle() == null ? "" : offer.getTitle())
                + "|" + offer.getEndDate();
        systemeService.notifyManagers(intern.getPrograme(), NotificationType.EVALUATION, app.getId(), message);
    }
}

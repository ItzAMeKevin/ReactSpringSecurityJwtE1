package com.lacouf.rsbjwt.service;

import com.lacouf.rsbjwt.model.*;
import com.lacouf.rsbjwt.repository.InternEvaluationRepository;
import com.lacouf.rsbjwt.repository.JobApplicationRepository;
import com.lacouf.rsbjwt.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Stream;

@Component
@RequiredArgsConstructor
public class InternEvalReminderScheduler {

    static final int DAYS_BEFORE_END = 7;
    static final int RETRY_AFTER_DAYS = 4;

    private final JobApplicationRepository jobApplicationRepository;
    private final NotificationRepository notificationRepository;
    private final SystemeService systemeService;
    private final InternEvaluationRepository internEvaluationRepository;

    @Scheduled(cron = "0 0 8 * * *")
    @Transactional
    public void sendEvalReminders() {
        LocalDate today = LocalDate.now();
        LocalDate warningDate = today.plusDays(DAYS_BEFORE_END);

        Stream.concat(
                        jobApplicationRepository.findByStatusWithEmployer(Status.CONTRACT_SIGNED).stream(),
                        jobApplicationRepository.findByStatusWithEmployer(Status.WORKING).stream())
                .forEach(app -> process(app, today, warningDate));
    }

    private void process(JobApplication app, LocalDate today, LocalDate warningDate) {
        if (internEvaluationRepository.existsByJobApplicationId(app.getId())) {
            return;
        }
        if (app.getStatus() == Status.CONTRACT_SIGNED) {
            JobOffer offer = app.getJobOffer();
            if (offer.getStartingDate() == null || offer.getStartingDate().isAfter(today)) {
                return;
            }
            app.startInternship();
        }

        JobOffer offer = app.getJobOffer();
        if (!isEndingBy(offer, warningDate)) {
            return;
        }
        if (!shouldNotify(app)) {
            return;
        }
        sendReminder(app, offer, today);
    }

    private boolean isEndingBy(JobOffer offer, LocalDate warningDate) {
        if (offer.getStartingDate() == null) return false;
        LocalDate endDate = offer.getStartingDate().plusWeeks(offer.getDurationInWeeks());
        return !endDate.isAfter(warningDate);
    }

    private boolean shouldNotify(JobApplication app) {
        return notificationRepository
                .findTopByUserAndNotificationTypeAndReferenceIdOrderByCreationDateDesc(
                        app.getJobOffer().getEmployer(), NotificationType.EVALUATION, app.getId())
                .map(last -> last.getCreationDate().isBefore(Instant.now().minus(RETRY_AFTER_DAYS, ChronoUnit.DAYS)))
                .orElse(true);
    }

    private void sendReminder(JobApplication app, JobOffer offer, LocalDate today) {
        Student intern = app.getStudent();
        LocalDate endDate = offer.getStartingDate().plusWeeks(offer.getDurationInWeeks());
        String internName = intern.getFirstName() + " " + intern.getLastName();
        String jobTitle = offer.getTitle() == null ? "" : offer.getTitle();
        String message = "notification.types.EVAL_REQUIRED.message"
                + "|" + internName
                + "|" + jobTitle
                + "|" + endDate;

        systemeService.notifyUsers(
                List.of(offer.getEmployer()),
                NotificationType.EVALUATION,
                app.getId(),
                message);

        if (endDate.isBefore(today)) {
            systemeService.notifyManagers(
                    intern.getPrograme(),
                    NotificationType.EVALUATION,
                    app.getId(),
                    "notification.types.EVAL_OVERDUE.message|" + internName + "|" + jobTitle + "|" + endDate);
        }
    }
}

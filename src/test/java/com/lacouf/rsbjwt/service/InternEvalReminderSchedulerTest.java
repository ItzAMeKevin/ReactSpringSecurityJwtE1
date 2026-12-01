package com.lacouf.rsbjwt.service;

import com.lacouf.rsbjwt.model.*;
import com.lacouf.rsbjwt.repository.InternEvaluationRepository;
import com.lacouf.rsbjwt.repository.JobApplicationRepository;
import com.lacouf.rsbjwt.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InternEvalReminderSchedulerTest {

    @Mock private JobApplicationRepository jobApplicationRepository;
    @Mock private NotificationRepository notificationRepository;
    @Mock private InternEvaluationRepository internEvaluationRepository;
    @Mock private SystemeService systemeService;
    @InjectMocks private InternEvalReminderScheduler scheduler;

    @BeforeEach
    void noSignedContractsByDefault() {
        when(jobApplicationRepository.findByStatusWithEmployer(Status.CONTRACT_SIGNED)).thenReturn(List.of());
    }

    private JobApplication makeApp(LocalDate startingDate, int durationInWeeks, Status status) {
        Employer employer = new Employer();

        JobOffer offer = new JobOffer();
        offer.setTitle("Stagiaire technicien");
        offer.setStartingDate(startingDate);
        offer.setDurationInWeeks(durationInWeeks);
        offer.setEmployer(employer);

        Student student = new Student();
        student.setPrograme(Programe.TECHNIQUES_INFORMATIQUE);
        student.setFirstName("Alice");
        student.setLastName("Smith");

        JobApplication app = new JobApplication();
        app.setId(1L);
        app.setStatus(status);
        app.setJobOffer(offer);
        app.setStudent(student);
        return app;
    }

    private void working(JobApplication app) {
        when(jobApplicationRepository.findByStatusWithEmployer(Status.WORKING)).thenReturn(List.of(app));
    }

    @Test
    void sendsReminderWhenInternshipEndingWithinSevenDays() {
        JobApplication app = makeApp(LocalDate.now().minusDays(2), 1, Status.WORKING);
        working(app);
        when(notificationRepository.findTopByUserAndNotificationTypeAndReferenceIdOrderByCreationDateDesc(
                any(), eq(NotificationType.EVALUATION), anyLong())).thenReturn(Optional.empty());

        scheduler.sendEvalReminders();

        verify(systemeService).notifyUsers(eq(List.of(app.getJobOffer().getEmployer())),
                eq(NotificationType.EVALUATION), eq(1L), any());
    }

    @Test
    void sendsReminderWhenInternshipEndsExactlyOnWarningDate() {
        JobApplication app = makeApp(LocalDate.now(), 1, Status.WORKING);
        working(app);
        when(notificationRepository.findTopByUserAndNotificationTypeAndReferenceIdOrderByCreationDateDesc(
                any(), eq(NotificationType.EVALUATION), anyLong())).thenReturn(Optional.empty());

        scheduler.sendEvalReminders();

        verify(systemeService).notifyUsers(any(), eq(NotificationType.EVALUATION), eq(1L), any());
    }

    @Test
    void doesNotSendReminderWhenEmployerAlreadyEvaluatedTheIntern() {
        JobApplication app = makeApp(LocalDate.now().minusDays(2), 1, Status.WORKING);
        working(app);
        when(internEvaluationRepository.existsByJobApplicationId(1L)).thenReturn(true);

        scheduler.sendEvalReminders();

        verifyNoInteractions(systemeService);
    }

    @Test
    void doesNotSendReminderWhenInternshipEndsAfterWarningPeriod() {
        working(makeApp(LocalDate.now().plusDays(1), 1, Status.WORKING));

        scheduler.sendEvalReminders();

        verifyNoInteractions(systemeService);
    }

    @Test
    void doesNotSendDuplicateReminderWhenAlreadyNotifiedRecently() {
        JobApplication app = makeApp(LocalDate.now().minusDays(2), 1, Status.WORKING);
        working(app);
        Notification last = Notification.builder().creationDate(Instant.now()).build();
        when(notificationRepository.findTopByUserAndNotificationTypeAndReferenceIdOrderByCreationDateDesc(
                any(), eq(NotificationType.EVALUATION), anyLong())).thenReturn(Optional.of(last));

        scheduler.sendEvalReminders();

        verifyNoInteractions(systemeService);
    }

    @Test
    void retriesWhenLastReminderIsOlderThanFourDays() {
        JobApplication app = makeApp(LocalDate.now().minusDays(2), 1, Status.WORKING);
        working(app);
        Notification last = Notification.builder()
                .creationDate(Instant.now().minus(5, ChronoUnit.DAYS))
                .build();
        when(notificationRepository.findTopByUserAndNotificationTypeAndReferenceIdOrderByCreationDateDesc(
                any(), eq(NotificationType.EVALUATION), anyLong())).thenReturn(Optional.of(last));

        scheduler.sendEvalReminders();

        verify(systemeService).notifyUsers(any(), eq(NotificationType.EVALUATION), eq(1L), any());
    }

    @Test
    void doesNotSendReminderWhenStartingDateIsNull() {
        working(makeApp(null, 1, Status.WORKING));

        scheduler.sendEvalReminders();

        verifyNoInteractions(systemeService);
    }

    @Test
    void doesNothingWhenNoWorkingApplications() {
        when(jobApplicationRepository.findByStatusWithEmployer(Status.WORKING)).thenReturn(List.of());

        scheduler.sendEvalReminders();

        verifyNoInteractions(systemeService);
    }

    @Test
    void startsSignedInternshipAndNotifiesWhenEndDateIsInWindow() {
        JobApplication app = makeApp(LocalDate.now().minusDays(2), 1, Status.CONTRACT_SIGNED);
        when(jobApplicationRepository.findByStatusWithEmployer(Status.CONTRACT_SIGNED)).thenReturn(List.of(app));
        when(jobApplicationRepository.findByStatusWithEmployer(Status.WORKING)).thenReturn(List.of());
        when(notificationRepository.findTopByUserAndNotificationTypeAndReferenceIdOrderByCreationDateDesc(
                any(), eq(NotificationType.EVALUATION), anyLong())).thenReturn(Optional.empty());

        scheduler.sendEvalReminders();

        assertEquals(Status.WORKING, app.getStatus());
        verify(systemeService).notifyUsers(any(), eq(NotificationType.EVALUATION), eq(1L), any());
    }

    @Test
    void notifiesManagersWhenEvaluationIsOverdue() {
        JobApplication app = makeApp(LocalDate.now().minusWeeks(2), 1, Status.WORKING);
        working(app);
        when(notificationRepository.findTopByUserAndNotificationTypeAndReferenceIdOrderByCreationDateDesc(
                any(), eq(NotificationType.EVALUATION), anyLong())).thenReturn(Optional.empty());

        scheduler.sendEvalReminders();

        verify(systemeService).notifyUsers(any(), eq(NotificationType.EVALUATION), eq(1L), any());
        verify(systemeService).notifyManagers(eq(Programe.TECHNIQUES_INFORMATIQUE), eq(NotificationType.EVALUATION), eq(1L), any());
    }
}

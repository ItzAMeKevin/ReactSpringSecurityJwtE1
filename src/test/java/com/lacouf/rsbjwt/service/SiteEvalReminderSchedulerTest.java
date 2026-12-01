package com.lacouf.rsbjwt.service;

import com.lacouf.rsbjwt.model.Employer;
import com.lacouf.rsbjwt.model.Programe;
import com.lacouf.rsbjwt.model.JobApplication;
import com.lacouf.rsbjwt.model.JobOffer;
import com.lacouf.rsbjwt.model.Notification;
import com.lacouf.rsbjwt.model.NotificationType;
import com.lacouf.rsbjwt.model.Status;
import com.lacouf.rsbjwt.model.Student;
import com.lacouf.rsbjwt.repository.InternshipSiteEvaluationRepository;
import com.lacouf.rsbjwt.repository.JobApplicationRepository;
import com.lacouf.rsbjwt.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SiteEvalReminderSchedulerTest {

    @Mock private JobApplicationRepository jobApplicationRepository;
    @Mock private InternshipSiteEvaluationRepository siteEvaluationRepository;
    @Mock private NotificationRepository notificationRepository;
    @Mock private SystemeService systemeService;
    @InjectMocks private SiteEvalReminderScheduler scheduler;

    private JobApplication workingApp(LocalDate endDate) {
        Employer employer = new Employer();
        employer.setCompanyName("CMR");

        JobOffer offer = mock(JobOffer.class);
        when(offer.getEndDate()).thenReturn(endDate);
        lenient().when(offer.getTitle()).thenReturn("Stagiaire");
        lenient().when(offer.getEmployer()).thenReturn(employer);

        Student student = new Student();
        student.setPrograme(Programe.TECHNIQUES_INFORMATIQUE);
        student.setFirstName("Bruno");
        student.setLastName("Lacroix");

        JobApplication app = new JobApplication();
        app.setId(1L);
        app.setStatus(Status.WORKING);
        app.setJobOffer(offer);
        app.setStudent(student);
        when(jobApplicationRepository.findByStatusWithEmployer(Status.WORKING)).thenReturn(List.of(app));
        return app;
    }

    private void lastReminder(Optional<Notification> last) {
        when(notificationRepository
                .findTopByNotificationTypeAndReferenceIdAndMessageStartingWithOrderByCreationDateDesc(
                        eq(NotificationType.EVALUATION), anyLong(), anyString())).thenReturn(last);
    }

    @Test
    void notifiesManagersWhenInternshipEndsWithinSevenDays() {
        LocalDate endDate = LocalDate.now().plusDays(3);
        workingApp(endDate);
        lastReminder(Optional.empty());

        scheduler.sendSiteEvalReminders();

        ArgumentCaptor<String> message = ArgumentCaptor.forClass(String.class);
        verify(systemeService).notifyManagers(eq(Programe.TECHNIQUES_INFORMATIQUE), eq(NotificationType.EVALUATION), eq(1L), message.capture());
        assertEquals(SiteEvalReminderScheduler.MESSAGE_KEY + "|Bruno Lacroix|CMR|Stagiaire|" + endDate,
                message.getValue());
    }

    @Test
    void notifiesManagersWhenInternshipAlreadyEnded() {
        workingApp(LocalDate.now().minusWeeks(1));
        lastReminder(Optional.empty());

        scheduler.sendSiteEvalReminders();

        verify(systemeService).notifyManagers(eq(Programe.TECHNIQUES_INFORMATIQUE), eq(NotificationType.EVALUATION), eq(1L), any());
    }

    @Test
    void doesNotNotifyWhenInternshipEndsAfterWarningPeriod() {
        workingApp(LocalDate.now().plusDays(30));

        scheduler.sendSiteEvalReminders();

        verifyNoInteractions(systemeService);
    }

    @Test
    void doesNotNotifyWhenSiteAlreadyEvaluated() {
        workingApp(LocalDate.now().plusDays(3));
        when(siteEvaluationRepository.existsByJobApplicationId(1L)).thenReturn(true);

        scheduler.sendSiteEvalReminders();

        verifyNoInteractions(systemeService);
    }

    @Test
    void doesNotNotifyWhenInternshipHasNoStartDate() {
        workingApp(null);

        scheduler.sendSiteEvalReminders();

        verifyNoInteractions(systemeService);
    }

    @Test
    void doesNotRepeatReminderWhenNotifiedRecently() {
        workingApp(LocalDate.now().plusDays(3));
        lastReminder(Optional.of(Notification.builder().creationDate(Instant.now()).build()));

        scheduler.sendSiteEvalReminders();

        verifyNoInteractions(systemeService);
    }

    @Test
    void repeatsReminderWhenLastOneIsOlderThanFourDays() {
        workingApp(LocalDate.now().plusDays(3));
        lastReminder(Optional.of(Notification.builder()
                .creationDate(Instant.now().minus(5, ChronoUnit.DAYS)).build()));

        scheduler.sendSiteEvalReminders();

        verify(systemeService).notifyManagers(eq(Programe.TECHNIQUES_INFORMATIQUE), eq(NotificationType.EVALUATION), eq(1L), any());
    }
}

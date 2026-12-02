package com.lacouf.rsbjwt.presentation;

import com.lacouf.rsbjwt.service.InternEvalReminderScheduler;
import com.lacouf.rsbjwt.service.SiteEvalReminderScheduler;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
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

    @PostMapping("/run-reminders")
    public ResponseEntity<Void> runReminders() {
        internEvalReminderScheduler.sendEvalReminders();
        siteEvalReminderScheduler.sendSiteEvalReminders();
        return ResponseEntity.ok().build();
    }
}

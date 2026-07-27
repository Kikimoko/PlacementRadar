package com.placementradar.scheduler;

import com.placementradar.repository.UserProfileRepository;
import com.placementradar.service.GmailPollingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class EmailPollScheduler {

    private static final Logger log = LoggerFactory.getLogger(EmailPollScheduler.class);

    private final UserProfileRepository userProfileRepository;
    private final GmailPollingService gmailPollingService;

    public EmailPollScheduler(UserProfileRepository userProfileRepository, GmailPollingService gmailPollingService) {
        this.userProfileRepository = userProfileRepository;
        this.gmailPollingService = gmailPollingService;
    }

    @Scheduled(fixedRateString = "${placementradar.gmail.poll-interval-ms}")
    public void pollAllUsers() {
        userProfileRepository.findAll().forEach(profile -> {
            if (profile.getGoogleRefreshTokenEncrypted() == null) return;
            // TODO: build a per-user Gmail client from the decrypted refresh token
            // (see GoogleApiClientFactory) and pass it to pollForUser below.
            log.debug("Would poll Gmail for user {}", profile.getId());
            // gmailPollingService.pollForUser(profile.getId(), gmailClient);
        });
    }
}

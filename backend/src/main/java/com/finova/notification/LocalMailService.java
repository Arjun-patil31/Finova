package com.finova.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "finova.mail.enabled", havingValue = "false", matchIfMissing = true)
public class LocalMailService implements MailService {

    private static final Logger log = LoggerFactory.getLogger(LocalMailService.class);

    @Override
    public void sendEmail(String to, String subject, String body) {
        log.info("[DEV MAIL ADAPTER] To: {} | Subject: {} | Body: {}", to, subject, body);
    }
}

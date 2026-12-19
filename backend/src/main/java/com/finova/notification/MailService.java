package com.finova.notification;

public interface MailService {
    void sendEmail(String to, String subject, String body);
}

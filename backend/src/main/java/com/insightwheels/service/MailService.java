package com.insightwheels.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

/**
 * Invio delle email del sito. Per ora solo testo semplice;
 * più avanti qui arriveranno anche registrazione e newsletter.
 */
@Service
@RequiredArgsConstructor
public class MailService {

    // JavaMailSender lo crea Spring Boot da solo, leggendo le proprietà spring.mail.*
    private final JavaMailSender mailSender;

    @Value("${insightwheels.mail.from}")
    private String from;

    public void sendText(String[] to, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        mailSender.send(message);
    }
}

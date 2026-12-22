package com.k955.subnet.service.impl;

import com.k955.subnet.enums.WorkspaceMember.Role;
import com.k955.subnet.exception.ErrorCode;
import com.k955.subnet.exception.ExternalServiceException;
import com.k955.subnet.service.EmailService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.http.HttpStatus;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.MessagingException;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender javaMailSender;

    @Value("${spring.mail.username}")
    private String senderEmail;

    @Override
    public void sendEmail(String to, String subject, String body) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(senderEmail);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);
        javaMailSender.send(message);
    }

    @Override
    public void sendWorkspaceInvitation(
            String to, String workspaceName, String inviterName,
            Role role, String inviteLink, Instant expiresAt
    ) {
        String subject = "Invitation to join " + workspaceName + " on SubNet";
        String formattedExpiry = DateTimeFormatter.ofPattern("MMMM d, yyyy 'at' h:mm a 'UTC'")
                .withZone(ZoneOffset.UTC)
                .format(expiresAt);
        String roleName = switch (role) {
            case OWNER -> "Workspace owner";
            case ADMIN -> "Workspace administrator";
            case MEMBER -> "Workspace member";
        };
        String html = loadInvitationTemplate()
                .replace("{{workspaceName}}", escapeHtml(workspaceName))
                .replace("{{inviterName}}", escapeHtml(inviterName))
                .replace("{{roleName}}", escapeHtml(roleName))
                .replace("{{inviteLink}}", escapeHtml(inviteLink))
                .replace("{{expiresAt}}", escapeHtml(formattedExpiry));
        String text = """
                You’re invited to join %s on SubNet.

                %s has invited you to collaborate in the %s workspace.
                Your role: %s

                Accept your invitation:
                %s

                This invitation link expires on %s.

                If you weren’t expecting this invitation, you can ignore this email. You won’t be added to the workspace unless you accept.

                SubNet Workspace Team
                """.formatted(workspaceName, inviterName, workspaceName, roleName, inviteLink, formattedExpiry);

        try {
            var mimeMessage = javaMailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, StandardCharsets.UTF_8.name());
            helper.setFrom(senderEmail, "SubNet");
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(text, html);
            javaMailSender.send(mimeMessage);
        } catch (MessagingException | UnsupportedEncodingException exception) {
            throw new ExternalServiceException(ErrorCode.EMAIL_DELIVERY_FAILED, HttpStatus.SERVICE_UNAVAILABLE,
                    "Email delivery is temporarily unavailable. Try again later.", exception);
        }
    }

    private String loadInvitationTemplate() {
        try (var inputStream = new ClassPathResource("templates/emails/workspace-invitation.html").getInputStream()) {
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to load workspace invitation email template.", exception);
        }
    }

    private String escapeHtml(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

}

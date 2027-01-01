package org.openats.modules.notification;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.openats.modules.notification.api.InterviewMail.Outcome;
import org.openats.modules.notification.mail.service.MailService;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InvitationMailTest {
    @Test
    void submissionIsNotDeliveryAndUncertainTransportIsNotRetryable() {
        var transport = mock(JavaMailSender.class);
        var mail = new MailService();
        ReflectionTestUtils.setField(mail,"javaMailSender",transport);
        String recipient = "sample@example.invalid";
        assertEquals(Outcome.FAILED,mail.sendInvitation(recipient,2,42,1));
        verifyNoInteractions(transport);
        ReflectionTestUtils.setField(mail,"clientMail","staff@example.invalid");
        for (String field : java.util.List.of("portalMail","portalEnabled")) {
            ReflectionTestUtils.setField(mail,field,false);
            assertEquals(Outcome.FAILED,mail.sendInvitation(recipient,2,42,1));
            assertEquals(false,mail.deliver(recipient,"本人访问","fixture"));
            verifyNoInteractions(transport);
            ReflectionTestUtils.setField(mail,field,true);
        }
        ReflectionTestUtils.setField(mail,"portalUrl","https://example.invalid/portal");
        assertEquals(Outcome.ACCEPTED,mail.sendInvitation(recipient,2,42,2));
        var sent = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(transport).send(sent.capture());
        assertArrayEquals(new String[]{recipient},sent.getValue().getTo());
        var body = sent.getValue().getText();
        assertTrue(body.contains("42-2") && body.contains("https://example.invalid/portal"));
        assertFalse(body.contains(recipient) || body.contains("#proof="));
        doThrow(new MailAuthenticationException("rejected")).doThrow(new MailSendException("timeout"))
                .when(transport).send(any(SimpleMailMessage.class));
        assertEquals(Outcome.FAILED,mail.sendInvitation(recipient,2,42,3));
        assertEquals(Outcome.UNKNOWN,mail.sendInvitation(recipient,2,42,4));
    }
}

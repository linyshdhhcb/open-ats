package org.openats.modules.notification.api;

public interface InterviewMail {
    enum Outcome { ACCEPTED, FAILED, UNKNOWN }
    Outcome sendInvitation(String address, int roundNo, long itemId, int attempt);
}

package org.openats.modules.application.dto;

import jakarta.validation.constraints.*;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/** Request bodies accept evidence identifiers, never identity, attestation time or workflow status. */
public final class PrivacyDTO {
    private PrivacyDTO() {}
    private static final String CODE = "[A-Za-z0-9][A-Za-z0-9_.-]{0,63}";
    private static final String PURPOSE = "APPLICATION|TALENT|INTERVIEW_CONTACT|FUTURE_CONTACT|THIRD_PARTY";

    @Getter @Setter
    public static class Query extends ApplicationInput {
        @NotNull @Positive private Long companyId;
        @Positive private Long id;
    }

    @Getter @Setter
    public static class Search extends Query {
        @NotNull @Positive private Long departmentId;
        @NotNull @Pattern(regexp="APPLICATION|DRAFT|PROFILE") private String target;
    }

    @Getter @Setter
    public abstract static class Command extends Query {
        @NotNull @Pattern(regexp=CODE) private String commandId;
        @Pattern(regexp=CODE) private String basis;
    }

    @Getter @Setter
    public abstract static class Target extends Command {
        @Positive private Long applicationId;
        @Positive private Long accessId;
        @Positive private Long candidateId;
        @NotNull @Pattern(regexp="IN_PERSON|POST|PHONE|ONLINE") private String channel;
    }

    @Getter @Setter
    public static class Registration extends Target {
        @NotNull @Positive private Long departmentId;
        @NotNull @Pattern(regexp="ACCESS|COPY|CORRECT|WITHDRAW|CONSENT|RESTRICT|RESTORE|ERASE") private String type;
        @NotNull @Pattern(regexp=PURPOSE) private String purpose;
        @NotNull private Instant dueAt;
    }

    @Getter @Setter
    public static class Verification extends Target {
        @NotNull @Positive private Long version;
        private boolean rejected;
    }

    @Getter @Setter
    public abstract static class Change extends Command {
        @NotNull @Positive private Long version;
    }

    @Getter @Setter
    public static class Assignment extends Change {
        @NotNull @Positive private Long assignmentId;
    }

    @Getter @Setter
    public static class Decision extends Change {
        @NotNull @Pattern(regexp="APPROVE|REJECT|SUPPLEMENT|DEFER") private String decision;
        @Future private Instant recheckAt;
        @Pattern(regexp=CODE) private String recipient;
        @Future private Instant availableUntil;
    }

    @Getter @Setter
    public static class Execution extends Change {
        @PositiveOrZero private Long expectedEvent;
        @Pattern(regexp=CODE) private String notice;
        @Email @Size(max=120) private String email;
        @Pattern(regexp="[0-9+ ()-]{5,32}") private String phone;
        @Size(max=80) private String name;
        @Future private Instant recheckAt;
        private boolean permanent;
        @Pattern(regexp=CODE) private String externalReceipt;
    }

    @Getter @Setter
    public static class Download extends Change {
        @NotNull @Pattern(regexp=CODE) private String recipient;
    }

    @Getter @Setter
    public static class Policy extends Command {
        @NotNull @Pattern(regexp=PURPOSE) private String purpose;
        @NotNull @Pattern(regexp="ACTIVE|ARRIVED|ENDED|DRAFT") private String outcome;
        @NotNull @Pattern(regexp="ACCEPTED|TERMINAL|SUBMITTED|CREATED") private String anchor;
        @NotNull @Min(0) @Max(36500) private Integer days;
        @NotNull @Min(0) @Max(36500) private Integer recoveryDays;
        @NotNull @PositiveOrZero private Integer version;
        @NotNull private Boolean enabled;
    }
}

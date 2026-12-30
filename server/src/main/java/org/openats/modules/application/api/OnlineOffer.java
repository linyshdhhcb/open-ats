package org.openats.modules.application.api;

import java.math.BigDecimal;
import java.time.LocalDate;
import jakarta.validation.constraints.*;

public interface OnlineOffer {
    record Item(String label, String amount) {}
    record Terms(Long offerId, Long version, Long contentVersion, Long occupationId, String title,
                 String location, BigDecimal amount, String currency, String period,
                 @com.fasterxml.jackson.annotation.JsonFormat(shape=com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING) LocalDate agreedDate,
                 String body, java.util.List<Item> items, Integer issueSeq, String deadline) {}
    record Reply(@NotNull @Positive Long offerId, @NotNull @Positive Long version,
                 @NotNull @Positive Long contentVersion, @NotNull @Positive Long occupationId,
                 @NotNull @Pattern(regexp="ACCEPT|REJECT") String decision, @Positive Integer issueSeq) {
        public Reply(Long offerId,Long version,Long contentVersion,Long occupationId,String decision) {
            this(offerId,version,contentVersion,occupationId,decision,null);
        }
    }
    String notice(Long application);
    Terms current(Long application);
    boolean respond(Long company, Long application, Long access, Reply input);
}

package org.openats.modules.application.api;

import java.math.BigDecimal;
import java.time.LocalDate;
import jakarta.validation.constraints.*;

public interface OnlineOffer {
    record Terms(Long offerId, Long version, Long contentVersion, Long occupationId, String title,
                 String location, BigDecimal amount, String currency, String period, LocalDate agreedDate) {}
    record Reply(@NotNull @Positive Long offerId, @NotNull @Positive Long version,
                 @NotNull @Positive Long contentVersion, @NotNull @Positive Long occupationId,
                 @NotNull @Pattern(regexp="ACCEPT|REJECT") String decision) {}
    Terms current(Long application);
    boolean respond(Long company, Long application, Long access, Reply input);
}

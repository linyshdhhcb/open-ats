package org.openats.modules.offer.config;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "openats.offer")
@Getter
@Setter
public class OfferProperties {
    private List<Rule> rules = new ArrayList<>();

    @Getter
    @Setter
    public static class Rule {
        private Long companyId;
        private Long departmentId;
        private String version;
        private boolean issueEnabled;
        private String approvalMode;

        public boolean exempt() { return issueEnabled && "EXEMPT".equals(approvalMode); }
        public boolean single() { return issueEnabled && "SINGLE".equals(approvalMode); }
    }
}

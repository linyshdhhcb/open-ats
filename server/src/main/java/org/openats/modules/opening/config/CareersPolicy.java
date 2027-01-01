package org.openats.modules.opening.config;

import java.net.URI;
import java.util.List;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "openats.careers")
@Getter
@Setter
public class CareersPolicy {
    private boolean enabled = true;
    private boolean payRequired;
    private Set<Long> payRequiredOpenings = Set.of();
    private List<String> embedOrigins = List.of();

    public boolean requiresPay(Long opening) {
        return payRequired || payRequiredOpenings.contains(opening);
    }

    public void setEmbedOrigins(List<String> origins) {
        for (String value : origins) {
            URI origin = URI.create(value);
            if (!"https".equals(origin.getScheme()) || origin.getHost() == null || origin.getUserInfo()!=null
                    || !origin.getPath().isEmpty() || origin.getQuery()!=null || origin.getFragment()!=null
                    || origin.getPort()==0 || origin.getPort()>65535 || value.endsWith(":")) {
                throw new IllegalArgumentException("Expected an exact HTTPS embedding origin");
            }
        }
        embedOrigins = List.copyOf(origins);
    }
}

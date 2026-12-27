package org.openats.infrastructure.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.core.io.ClassPathResource;

/** Hand-reviewed expectations. Do not derive these values from annotations or seeded permissions. */
record ApiAuthorization(String method, String path, String rule, String handler,
                        String coverage, List<String> tests) {
    boolean isAction() {
        return !Set.of("PUBLIC", "STAFF", "ADMIN").contains(rule);
    }

    String route() {
        return method + " " + path;
    }

    @Override
    public String toString() {
        return route() + " [" + rule + "]";
    }

    static Map<String, ApiAuthorization> readMatrix() throws IOException {
        var file = new ClassPathResource("security/api-authorization.md");
        var routes = new LinkedHashMap<String, ApiAuthorization>();
        for (String row : file.getContentAsString(StandardCharsets.UTF_8).lines().toList()) {
            if (!row.startsWith("|") || row.startsWith("| 方法 ") || row.startsWith("| --- ")) continue;
            String[] cells = Arrays.stream(row.split("\\|", -1)).map(String::strip).toArray(String[]::new);
            if (cells.length != 10 || !cells[9].isEmpty() || cells[6].isBlank() || cells[8].isBlank()) {
                throw new IllegalArgumentException("Expected eight columns including scope and evidence: " + row);
            }
            var entry = new ApiAuthorization(cells[1], cells[2], cells[3], cells[5],
                    cells[7], testReferences(cells[7], cells[8]));
            if (!entry.method.matches("[A-Z]+") || !entry.path.startsWith("/")
                    || !entry.handler.matches("\\w+Controller\\.\\w+(\\([\\w,]*\\))?")
                    || (entry.isAction() ? !entry.rule.matches("\\w+(:\\w+)+") || !cells[4].matches("[1-9]\\d*")
                                         : !cells[4].equals("-"))) {
                throw new IllegalArgumentException("Invalid authorization row: " + row);
            }
            if (routes.putIfAbsent(entry.route(), entry) != null) {
                throw new IllegalArgumentException("Duplicate route: " + entry.route());
            }
        }
        return routes;
    }

    private static List<String> testReferences(String coverage, String evidence) {
        if (Set.of("入口", "待补").contains(coverage) && !evidence.contains("#")) {
            return List.of();
        }
        if (!Set.of("身份", "流程", "局部", "对象", "数据库").contains(coverage)
                || !evidence.matches("\\w+Test#\\w+(,\\s*\\w+Test#\\w+)*")) {
            throw new IllegalArgumentException("Invalid evidence: " + coverage + " / " + evidence);
        }
        return List.of(evidence.split(",\\s*"));
    }
}

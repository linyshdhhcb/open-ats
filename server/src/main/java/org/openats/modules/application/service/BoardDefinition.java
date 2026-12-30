package org.openats.modules.application.service;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.*;
import org.openats.modules.application.entity.FlowEntity;
import org.openats.modules.application.vo.BoardFlowVO;
import org.openats.modules.application.vo.BoardFlowVO.Node;
import org.openats.modules.application.vo.BoardFlowVO.Reason;
import org.openats.modules.application.vo.BoardFlowVO.Target;

/** Project an immutable, already validated version. Editors' full definitions never leave the module. */
final class BoardDefinition {
    private final FlowEntity flow;
    private final Map<String, Node> nodes = new LinkedHashMap<>();
    private final Map<String, List<Target>> forward = new HashMap<>();
    private final Map<String, List<Target>> returns = new HashMap<>();
    private final Map<String, Reason> reasons = new LinkedHashMap<>();
    private final Set<String> requiresInterview = new HashSet<>();
    private String first;
    private final boolean defaultReasons;

    BoardDefinition(FlowEntity flow) {
        this.flow = flow;
        JsonNode definition = FlowService.view(flow).definition();
        for (var row : definition.required("reasons")) {
            var reason = new Reason(text(row, "code"), text(row, "label"), row.required("needsNote").asBoolean());
            reasons.put(reason.code(), reason);
        }
        defaultReasons = reasons.isEmpty();
        if (defaultReasons) {
            reasons.put("NOT_MATCH", new Reason("NOT_MATCH", "不匹配", false));
            reasons.put("OTHER", new Reason("OTHER", "其他", true));
        }
        for (var row : definition.required("nodes")) {
            Node node = new Node(text(row, "key"), text(row, "label"), row.required("order").asInt(),
                    row.required("terminal").asBoolean(), "SCREENING".equals(text(row,"metricKey")));
            nodes.put(node.key(), node);
            if (row.required("start").asBoolean()) first = node.key();
        }
        for (var edge : definition.required("edges")) {
            var action = text(edge, "action");
            boolean returning = "RETURN".equals(action) && "APPLICATION_RETURN_STAGE".equals(text(edge, "permission"));
            if (!returning && !("ADVANCE".equals(action) && "APPLICATION_ADVANCE".equals(text(edge, "permission"))))
                continue;
            if (!edge.required("conditions").isEmpty())
                requiresInterview.add(action + ":" + text(edge, "from") + ":" + text(edge, "to"));
            var target = nodes.get(text(edge, "to"));
            var options = new ArrayList<Reason>();
            edge.required("reasonCodes").forEach(c -> options.add(reasons.get(c.asText())));
            (returning ? returns : forward).computeIfAbsent(text(edge, "from"), k -> new ArrayList<>()).add(
                    new Target(target.key(), target.label(), edge.required("reasonRequired").asBoolean(), List.copyOf(options)));
        }
    }

    private static String text(JsonNode node, String field) {
        return node.required(field).asText();
    }

    String first() { return first; }

    List<Reason> reasons() { return List.copyOf(reasons.values()); }

    List<Reason> pauseReasons() { return defaultReasons ? List.of(reasons.get("OTHER")) : reasons(); }

    boolean ordinary(String stage) {
        return stage != null && nodes.containsKey(stage) && !nodes.get(stage).terminal()
                && !"WAIT_RESPONSE".equals(stage) && !"PENDING_ARRIVAL".equals(stage);
    }

    List<Target> activationTargets(String source) {
        if (!ordinary(source)) return List.of();
        return java.util.stream.Stream.of(source, first).distinct()
                .map(key -> new Target(key, nodes.get(key).label(), false, List.of())).toList();
    }

    String reasonLabel(String code) {
        var reason = reasons.get(code);
        return reason == null ? null : reason.label();
    }

    List<Target> returns(String stage, org.openats.modules.application.api.VisitFacts.Interviews facts, Long visitId) {
        if (facts.pending().contains(visitId)) return List.of();
        return returns.getOrDefault(stage, List.of()).stream()
                .filter(target -> !requiresInterview.contains("RETURN:" + stage + ":" + target.targetStage())
                        || facts.completed().contains(visitId)).toList();
    }

    boolean screening(String stage) {
        var node = nodes.get(stage);
        return node != null && node.screening();
    }

    boolean hasReturn(String stage) { return returns.containsKey(stage); }

    BoardFlowVO view() {
        var stages = new ArrayList<>(nodes.values());
        stages.sort(Comparator.comparing(Node::order));
        stages.add(new Node("CORRECTED", "已更正", Integer.MAX_VALUE - 2, true, false));
        stages.add(new Node("ELIMINATED", "已淘汰", Integer.MAX_VALUE - 1, true, false));
        stages.add(new Node("WITHDRAWN", "本人撤回", Integer.MAX_VALUE, true, false));
        return new BoardFlowVO(flow.getFlowVersion(), flow.getName(), stages);
    }

    List<Target> waiverTargets(String stage, org.openats.modules.application.api.VisitFacts.Interviews facts, Long visitId) {
        // A waivable visit has no blocking round, and contains a present round with an actual submitted evaluation.
        if (!facts.waivable().containsKey(visitId)) return List.of();
        return forward.getOrDefault(stage, List.of());
    }

    List<Target> targets(String stage, org.openats.modules.application.api.VisitFacts.Interviews facts, Long visitId) {
        if (facts.pending().contains(visitId)) return List.of();
        return forward.getOrDefault(stage, List.of()).stream()
                .filter(target -> !requiresInterview.contains("ADVANCE:" + stage + ":" + target.targetStage())
                        || facts.completed().contains(visitId)).toList();
    }
}

package org.openats.modules.application.service;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.*;

/** Validate the closed wire schema even on drafts. Publication additionally validates the graph. */
final class FlowDefinition {
    private static final Set<String> SYSTEM = Set.of("WAIT_RESPONSE", "PENDING_ARRIVAL", "REJECTED", "ARRIVED");
    private static final Map<String, String> PERMISSIONS = Map.of("ADVANCE", "APPLICATION_ADVANCE",
            "RETURN", "APPLICATION_RETURN_STAGE", "ISSUE", "OFFER_ISSUE", "ACCEPT", "OFFER_RESPOND",
            "REJECT", "OFFER_RESPOND", "ARRIVE", "OFFER_ARRIVAL");
    private static final Set<String> CAPABILITIES = Set.of("ADVANCE", "INTERVIEW", "DRAFT", "ISSUE", "RESPOND", "ARRIVAL");
    private static final Set<String> SYSTEM_EDGES = Set.of("WAIT_RESPONSE:ACCEPT:PENDING_ARRIVAL",
            "WAIT_RESPONSE:REJECT:REJECTED", "PENDING_ARRIVAL:ARRIVE:ARRIVED");
    private FlowDefinition() {}

    static String validate(JsonNode root, boolean publish) {
        try {
            fields(root, "流程", "schemaVersion", "nodes", "edges", "reasons");
            require(root.path("schemaVersion").isInt() && root.path("schemaVersion").asInt() == 1, "不支持的流程格式版本");
            List<JsonNode> nodes = items(root, "nodes", 64);
            List<JsonNode> edges = items(root, "edges", 256);
            List<JsonNode> reasons = items(root, "reasons", 64);
            Set<String> codes = new HashSet<>();
            for (int i = 0; i < reasons.size(); i++) {
                JsonNode r = reasons.get(i);
                String at = "原因第" + (i + 1) + "行";
                fields(r, at, "code", "label", "needsNote");
                String code = code(r, "code", at);
                require(!publish || codes.add(code), at + "代码重复");
                label(r, at);
                require(r.path("needsNote").isBoolean(), at + "需指明是否补充说明");
            }
            var caps = new LinkedHashMap<String, Set<String>>();
            Set<Integer> orders = new HashSet<>();
            String start = null;
            for (int i = 0; i < nodes.size(); i++) {
                JsonNode node = nodes.get(i);
                String at = "节点第" + (i + 1) + "行";
                fields(node, at, "key", "label", "order", "metricKey", "capabilities", "start", "terminal");
                String key = code(node, "key", at);
                label(node, at);
                String metric = code(node, "metricKey", at);
                Set<String> actions = codes(node, "capabilities", at);
                require(CAPABILITIES.containsAll(actions), at + "存在未知能力");
                require(node.path("order").isInt() && node.path("order").asInt() > 0, at + "顺序必须为正整数");
                require(node.path("start").isBoolean() && node.path("terminal").isBoolean(), at + "起止标识无效");
                if (!publish) continue;
                require(caps.put(key, actions) == null, at + "键重复");
                require(orders.add(node.path("order").asInt()), at + "顺序重复");
                boolean terminal = node.path("terminal").asBoolean();
                if (SYSTEM.contains(key)) {
                    Set<String> expected = switch (key) {
                        case "WAIT_RESPONSE" -> Set.of("RESPOND");
                        case "PENDING_ARRIVAL" -> Set.of("ARRIVAL");
                        default -> Set.of();
                    };
                    require(key.equals(metric) && expected.equals(actions) && terminal == expected.isEmpty()
                            && !node.path("start").asBoolean(), at + "录用节点能力和类型固定");
                } else {
                    require(!terminal && Set.of("SCREENING", "INTERVIEW").contains(metric)
                            && !Set.of("ELIMINATED", "WITHDRAWN", "CORRECTED").contains(key), at + "统计映射或节点类型无效");
                    require(!actions.contains("RESPOND") && !actions.contains("ARRIVAL")
                            && actions.contains("ISSUE") == actions.contains("DRAFT"), at + "拟稿与发放能力必须同时配置");
                    if (node.path("start").asBoolean()) {
                        require(start == null, at + "起点重复");
                        start = key;
                    }
                }
            }
            if (publish) require(start != null, "未设置起点");
            var seen = new HashSet<String>();
            Map<String, Set<String>> forward = new LinkedHashMap<>(), returns = new HashMap<>();
            for (int i = 0; i < edges.size(); i++) {
                JsonNode edge = edges.get(i);
                String at = "连线第" + (i + 1) + "行";
                fields(edge, at, "from", "to", "action", "permission", "roles", "conditions", "reasonRequired", "reasonCodes");
                String from = code(edge, "from", at), to = code(edge, "to", at);
                String action = code(edge, "action", at);
                String id = from + ":" + action + ":" + to;
                require(PERMISSIONS.containsKey(action) && PERMISSIONS.get(action).equals(edge.path("permission").asText()),
                        at + "动作与授权不匹配");
                require(codes(edge, "roles", at).equals(Set.of("R04")), at + "角色无效");
                Set<String> conditions = codes(edge, "conditions", at);
                require(Set.of("INTERVIEW_COMPLETED").containsAll(conditions), at + "条件无效");
                Set<String> reasonsForEdge = codes(edge, "reasonCodes", at);
                require(edge.path("reasonRequired").isBoolean(), at + "须指定原因要求");
                if (!publish) continue;
                require(seen.add(id) && !from.equals(to) && caps.containsKey(from) && caps.containsKey(to),
                        at + "重复、自环或引用未知节点");
                boolean reason = edge.path("reasonRequired").asBoolean();
                require(codes.containsAll(reasonsForEdge) && (!reason || !reasonsForEdge.isEmpty()), at + "原因无效");
                if ("ADVANCE".equals(action) || "RETURN".equals(action)) {
                    require(!SYSTEM.contains(from) && !SYSTEM.contains(to), at + "不能绕过录用动作");
                    require(conditions.isEmpty() || caps.get(from).contains("INTERVIEW"), at + "面试条件与来源能力不符");
                    if ("RETURN".equals(action)) {
                        require(reason, at + "退回必须填写原因");
                        returns.computeIfAbsent(from, k -> new HashSet<>()).add(to);
                        continue;
                    }
                    require(caps.get(from).contains("ADVANCE"), at + "来源缺少推进能力");
                } else {
                    require(!reason && reasonsForEdge.isEmpty() && conditions.isEmpty(), at + "录用边条件不可修改");
                    require(SYSTEM_EDGES.contains(id) || "ISSUE".equals(action) && caps.get(from).contains("ISSUE")
                            && "WAIT_RESPONSE".equals(to), at + "录用动作目标无效");
                }
                forward.computeIfAbsent(from, k -> new HashSet<>()).add(to);
            }
            if (publish) {
                require(seen.containsAll(SYSTEM_EDGES), "缺少接受、拒绝或到岗连线");
                Set<String> reachable = reachable(start, forward);
                for (String key : caps.keySet()) {
                    require(reachable.contains(key), "节点 " + key + " 不可达");
                    if (caps.get(key).contains("ISSUE"))
                        require(seen.contains(key + ":ISSUE:WAIT_RESPONSE"), "节点 " + key + " 缺少发放到待答复的连线");
                    Set<String> targets = forward.getOrDefault(key, Set.of());
                    require(!targets.isEmpty() || "ARRIVED".equals(key) || "REJECTED".equals(key),
                            "节点 " + key + " 无有效出路");
                    for (String next : targets)
                        require(!reachable(next, forward).contains(key), "节点 " + key + " 进入循环，请使用显式退回");
                    for (String previous : returns.getOrDefault(key, Set.of()))
                        require(reachable(previous, forward).contains(key), "节点 " + key + " 只能退回到前序节点");
                }
            }
            return null;
        } catch (IllegalArgumentException ex) {
            return ex.getMessage();
        }
    }

    private static Set<String> reachable(String start, Map<String, Set<String>> graph) {
        var pending = new ArrayDeque<String>();
        var reached = new HashSet<String>();
        pending.add(start);
        while (!pending.isEmpty()) {
            var key = pending.remove();
            if (reached.add(key)) pending.addAll(graph.getOrDefault(key, Set.of()));
        }
        return reached;
    }

    private static void fields(JsonNode row, String at, String... names) {
        require(row.isObject() && row.size() == names.length && Arrays.stream(names).allMatch(row::hasNonNull),
                at + "缺少必填字段或含有未知字段");
    }

    private static List<JsonNode> items(JsonNode parent, String field, int max) {
        var value = parent.path(field);
        require(value.isArray() && value.size() <= max, field + " 必须是数组且不超过 " + max + " 项");
        var result = new ArrayList<JsonNode>();
        value.forEach(result::add);
        return result;
    }

    private static String pattern(String field) {
        return "code".equals(field) || "reasonCodes".equals(field) ? "[A-Z][A-Z0-9_]{0,31}" : "[A-Z][A-Z0-9_]{0,23}";
    }

    private static String code(JsonNode row, String field, String at) {
        String value = row.path(field).asText();
        require(row.path(field).isTextual() && value.matches(pattern(field)), at + " " + field + " 代码无效");
        return value;
    }

    private static Set<String> codes(JsonNode row, String field, String at) {
        var result = new HashSet<String>();
        for (var item : items(row, field, 64)) {
            require(item.isTextual() && item.asText().matches(pattern(field)) && result.add(item.asText()),
                    at + " " + field + " 代码无效或重复");
        }
        return result;
    }

    private static void label(JsonNode row, String at) {
        var text = row.path("label");
        require(text.isTextual() && !text.asText().isBlank() && text.asText().length() <= 100
                && text.asText().indexOf(0) < 0, at + "名称须为 1 至 100 字");
    }

    private static void require(boolean valid, String message) {
        if (!valid) throw new IllegalArgumentException(message);
    }
}

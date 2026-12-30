package org.openats.modules.application.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.*;
import org.openats.modules.application.entity.FlowEntity;

/** Conservative first release: a rename is safe only if every gate still has the
 * same capabilities, edges and preconditions. Node order is unique in a published revision. */
final class FlowEquivalence {
    private final Map<String,Integer> order = new HashMap<>();
    private final Map<String,String> labels = new HashMap<>();
    private final Map<Integer,String> names = new HashMap<>();
    private final Map<Integer,JsonNode> nodes = new HashMap<>();
    private final Set<JsonNode> edges = new HashSet<>();
    private final Set<JsonNode> reasons = new HashSet<>();
    private final boolean valid;

    FlowEquivalence(FlowEntity flow) {
        var graph = FlowService.view(flow).definition();
        valid = FlowDefinition.validate(graph,true) == null;
        if (!valid) return;
        for (var node : graph.required("nodes")) {
            int rank = node.required("order").asInt();
            String key = node.required("key").asText();
            labels.put(key,node.required("label").asText());
            order.put(key,rank);
            names.put(rank,key);
            ObjectNode comparable = node.deepCopy();
            comparable.remove(List.of("key","label"));
            normalize(comparable,"capabilities");
            nodes.put(rank,comparable);
        }
        for (var edge : graph.required("edges")) {
            ObjectNode comparable = edge.deepCopy();
            for (String end : List.of("from","to"))
                comparable.put(end,order.get(edge.required(end).asText()).intValue());
            for (String list : List.of("roles","conditions","reasonCodes")) normalize(comparable,list);
            edges.add(comparable);
        }
        for (var reason : graph.required("reasons")) reasons.add(reason);
    }

    private static void normalize(ObjectNode node,String key) {
        var codes = new TreeSet<String>();
        node.required(key).forEach(entry -> codes.add(entry.asText()));
        var sorted = node.putArray(key);
        codes.forEach(sorted::add);
    }

    String label(String stage) {
        return labels.get(stage);
    }

    String equivalent(String stage, FlowEquivalence target) {
        return valid && target.valid && nodes.equals(target.nodes) && edges.equals(target.edges)
                && reasons.equals(target.reasons) ? target.names.get(order.get(stage)) : null;
    }
}

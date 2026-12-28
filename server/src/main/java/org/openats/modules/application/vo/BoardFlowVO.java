package org.openats.modules.application.vo;

import java.util.List;

public record BoardFlowVO(Integer flowVersion, String name, List<Node> nodes) {
    public record Node(String key, String label, Integer order, boolean terminal, boolean screening) {}
    public record Reason(String code, String label, boolean needsNote) {}
    public record Target(String targetStage, String label, boolean reasonRequired, List<Reason> reasons) {}
}

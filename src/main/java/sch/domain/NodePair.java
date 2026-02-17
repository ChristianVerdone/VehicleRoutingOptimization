package sch.domain;

import java.util.Objects;

public final class NodePair {

    private final RouteNode from;
    private final RouteNode to;

    public NodePair(RouteNode from, RouteNode to) {
        this.from = from;
        this.to = to;
    }

    public RouteNode getFrom() {
        return from;
    }

    public RouteNode getTo() {
        return to;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NodePair nodePair = (NodePair) o;
        // Confrontiamo basandoci sugli ID per sicurezza
        return Objects.equals(from.getNodeId(), nodePair.from.getNodeId()) &&
                Objects.equals(to.getNodeId(), nodePair.to.getNodeId());
    }

    @Override
    public int hashCode() {
        return Objects.hash(from, to);
    }
}

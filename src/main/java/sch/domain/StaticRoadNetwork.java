package sch.domain;

import sch.energy.RoadSegmentData;

import java.util.Map;

public class StaticRoadNetwork
        implements DistanceMatrix, RoadNetwork {

    private final Map<NodePair, RoadSegmentData> segments;

    public StaticRoadNetwork(Map<NodePair, RoadSegmentData> segments) {
        this.segments = segments;
    }

    public StaticRoadNetwork() {
        this.segments = new java.util.HashMap<>();
    }

    @Override
    public double distance(RouteNode from, RouteNode to) {
        RoadSegmentData seg = segments.get(new NodePair(from, to));
        return seg != null ? seg.getLengthMeters() : Double.POSITIVE_INFINITY;
    }

    @Override
    public RoadSegmentData segment(RouteNode from, RouteNode to) {
        return segments.get(new NodePair(from, to));
    }


    public void add(RouteNode from, RouteNode to, RoadSegmentData seg) {
        segments.put(new NodePair(from, to), seg);
    }
}

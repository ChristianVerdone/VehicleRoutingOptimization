package sch.domain;

import sch.energy.RoadSegmentData;

public interface RoadNetwork {

    RoadSegmentData segment(RouteNode from, RouteNode to);
}

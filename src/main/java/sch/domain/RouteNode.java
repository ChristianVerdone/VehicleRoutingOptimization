package sch.domain;

import java.util.Optional;

public interface RouteNode {
    String getNodeId();
    Location getLocation();

    /**
     * True solo per la destinazione (comodo per branch nei constraint).
     */
    default boolean isDestination() {
        return false;
    }
}
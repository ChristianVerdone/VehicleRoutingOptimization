package sch.service;

import jakarta.enterprise.context.ApplicationScoped;
import sch.domain.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@ApplicationScoped
public class DistanceMatrixFactory {

    public DistanceMatrix build(SOptSolution problem) {
        // Raccogliamo tutti i nodi interessati dal problema
        List<RouteNode> nodes = new ArrayList<>();
        // Costruzione Matrice (Stub Euclideo - O(N^2))
        // In produzione qui chiameresti Google Maps / GraphHopper / OSRM
        Map<NodePair, Double> map = new HashMap<>();
        // 1. Nodi fissi
        if (problem.getVehicleRouteList() != null) {
            for (VehicleRoute route : problem.getVehicleRouteList()) {
                nodes.add(route.getStart());
                nodes.add(route.getDestination());
            }
        }

        // 2. Nodi variabili (Hubs / Stops)
        if (problem.getStopList() != null) {
            nodes.addAll(problem.getStopList());
        }

        for (RouteNode from : nodes) {
            for (RouteNode to : nodes) {
                if (from.equals(to)) {
                    map.put(new NodePair(from, to), 0.0);
                } else {
                    double dist = from.getLocation().distanceTo(to.getLocation());
                    map.put(new NodePair(from, to), dist);
                }
            }
        }

        // Restituisce l'implementazione statica
        return new StubDistanceMatrix(map); // Assicurati di avere StubDistanceMatrix nel domain o usa StaticRoadNetwork
    }
}
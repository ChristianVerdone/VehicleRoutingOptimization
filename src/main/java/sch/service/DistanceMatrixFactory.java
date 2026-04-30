package sch.service;

import jakarta.enterprise.context.ApplicationScoped;
import sch.domain.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@ApplicationScoped
public class DistanceMatrixFactory {
    private static final Double DISCONNECTED_PENALTY = 1_000_000.0; // Penalità per connessioni assenti (es. isole)

    // Abbiamo aggiunto il parametro gisMatrix che ci passa SOptSolutionFactory
    public DistanceMatrix build(SOptSolution problem, Map<String, Map<String, Double>> gisMatrix) {

        List<RouteNode> nodes = new ArrayList<>();
        Map<NodePair, Double> map = new HashMap<>();

        // 1. Raccogliamo i Nodi fissi (Partenza e Destinazione)
        if (problem.getVehicleRouteList() != null) {
            for (VehicleRoute route : problem.getVehicleRouteList()) {
                nodes.add(route.getStart());
                nodes.add(route.getDestination());
            }
        }

        // 2. Raccogliamo i Nodi variabili (Gli Hub reali estratti dal GIS)
        if (problem.getStopList() != null) {
            nodes.addAll(problem.getStopList());
        }

        // 3. Popoliamo le distanze usando i dati REALI stradali
        for (RouteNode from : nodes) {
            for (RouteNode to : nodes) {
                if (from.equals(to)) {
                    // La distanza da un nodo a se stesso è sempre 0
                    map.put(new NodePair(from, to), 0.0);
                } else {
                    String fromId = from.getNodeId(); // Ritorna "START", "DEST", o l'ID dell'Hub (es. "12345")
                    String toId = to.getNodeId();

                    // Controlliamo se la matrice GIS contiene la rotta stradale reale per questa coppia
                    if (gisMatrix != null && gisMatrix.containsKey(fromId) && gisMatrix.get(fromId).containsKey(toId)) {

                        Double realDistanceMeters = gisMatrix.get(fromId).get(toId);
                        map.put(new NodePair(from, to), realDistanceMeters);

                    } else {
                        // FALLBACK: Se la rotta non esiste nel grafo stradale (es. isola o nodo non connesso),
                        System.err.println("CRITICAL: Connessione stradale assente tra " + fromId + " e " + toId + ". Applico penalità infinita.");

                        map.put(new NodePair(from, to), DISCONNECTED_PENALTY);
                    }
                }
            }
        }

        // Restituisce l'implementazione statica che Timefold userà durante la risoluzione
        return new StubDistanceMatrix(map);
    }
}
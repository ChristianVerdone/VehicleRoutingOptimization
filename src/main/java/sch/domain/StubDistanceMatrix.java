package sch.domain;

import java.util.Map;

public class StubDistanceMatrix implements DistanceMatrix {

    // Ora usa NodePair
    private final Map<NodePair, Double> distances;

    public StubDistanceMatrix(Map<NodePair, Double> distances) {
        this.distances = distances;
    }

    @Override
    public double distance(RouteNode from, RouteNode to) {
        // Se chiediamo la distanza dallo stesso punto allo stesso punto, è 0
        if (from.getNodeId().equals(to.getNodeId())) {
            return 0.0;
        }

        // Cerchiamo nella mappa usando la chiave standardizzata
        Double d = distances.get(new NodePair(from, to));

        if (d == null) {
            // Fallback opzionale o errore chiaro
            throw new IllegalStateException(
                    "Missing distance for " + from.getNodeId() + " -> " + to.getNodeId()
            );
        }
        return d;
    }
}
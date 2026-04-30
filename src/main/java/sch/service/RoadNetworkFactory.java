package sch.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import sch.domain.*;
import sch.energy.RoadSegmentData;
import sch.energy.TractiveEnergyModel;

import java.util.List;
import java.util.Map;

@ApplicationScoped
public class RoadNetworkFactory {

    @Inject
    TractiveEnergyModel energyModel;

    // Usiamo la stessa penalità della DistanceMatrixFactory
    private static final double DISCONNECTED_PENALTY = 1_000_000_000.0;

    /**
     * Costruisce la rete stradale calcolando l'energia su distanze REALI.
     * @param nodes lista che contiene Start, Destination e tutti gli Hub selezionati.
     * @param vehicle il modello del veicolo per il calcolo dei consumi.
     * @param gisMatrix la matrice [fromId][toId] -> metri ricevuta dal GIS.
     */
    public RoadNetwork buildNetwork(List<RouteNode> nodes, VehicleModel vehicle, Map<String, Map<String, Double>> gisMatrix, double avgSpeedMps) {
        StaticRoadNetwork network = new StaticRoadNetwork();

        for (RouteNode from : nodes) {
            for (RouteNode to : nodes) {
                if (from.equals(to)) continue;

                // Creiamo il segmento basandoci sulla matrice GIS
                RoadSegmentData seg = buildSegment(from, to, vehicle, gisMatrix, avgSpeedMps);

                // Aggiungiamo il segmento al grafo della rete stradale
                network.add(from, to, seg);
            }
        }
        return network;
    }

    private RoadSegmentData buildSegment(RouteNode from, RouteNode to, VehicleModel vehicle, Map<String, Map<String, Double>> gisMatrix, double avgSpeedMps) {
        // Estraiamo gli ID (es: "START", "1272843201", ecc.)
        String fromId = from.getNodeId();
        String toId = to.getNodeId();

        double distanceMeters;

        // 1. TENTATIVO DI RECUPERO DISTANZA REALE
        if (gisMatrix != null && gisMatrix.containsKey(fromId) && gisMatrix.get(fromId).containsKey(toId)) {
            distanceMeters = gisMatrix.get(fromId).get(toId);
        } else {
            // Se il GIS non ha il dato (arco stradale non esistente),
            // mettiamo la penalità infinita.
            distanceMeters = DISCONNECTED_PENALTY;
        }

        // 2. PARAMETRI DI VIAGGIO (per ora costanti, espandibili in futuro con dati GIS)
        double slopeRadians = 0.0; // Pendenza (radianti)

        // 3. CREAZIONE DATI SEGMENTO
        RoadSegmentData segment = new RoadSegmentData(
                distanceMeters,
                avgSpeedMps,
                slopeRadians,
                0L // L'energia la calcoliamo al prossimo step
        );

        // 4. CALCOLO ENERGIA (Tractive Model)
        // Se distanceMeters è DISCONNECTED_PENALTY, energyJ sarà enorme.
        // Questo è fondamentale: se l'arco è "rotto", il consumo sarà tale da
        // scaricare istantaneamente la batteria del veicolo.
        long energyJ = (long) energyModel.computeEnergyJ(segment, vehicle);
        segment.setEnergyReqJ(energyJ);

        return segment;
    }
}
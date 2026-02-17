package sch.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import sch.domain.*;
import sch.energy.RoadSegmentData;
import sch.energy.TractiveEnergyModel;

import java.util.List;

@ApplicationScoped
public class RoadNetworkFactory {

    @Inject
    TractiveEnergyModel energyModel;

    /**
     * Costruisce una rete stradale completa (grafo completo) tra tutti i nodi forniti.
     */
    public RoadNetwork buildNetwork(List<RouteNode> nodes, VehicleModel vehicle) {
        StaticRoadNetwork network = new StaticRoadNetwork();

        for (RouteNode from : nodes) {
            for (RouteNode to : nodes) {
                if (from.equals(to)) continue;

                // Calcoliamo i dati del segmento (distanza, pendenza, energia necessaria)
                RoadSegmentData seg = buildSegment(from, to, vehicle);
                network.add(from, to, seg);
            }
        }
        return network;
    }

    private RoadSegmentData buildSegment(RouteNode from, RouteNode to, VehicleModel vehicle) {
        // 1. Dati Geografici (Qui useresti un servizio GIS reale)
        double distanceMeters = from.getLocation().distanceTo(to.getLocation()); // Stub Euclideo

        // Simuliamo condizioni realistiche
        double avgSpeedMps = 22.0; // ~80 km/h autostradale
        double slopeRadians = 0.0; // Pianura per ora

        // 2. Creiamo il segmento base
        // Nota: energyReqJ lo settiamo dopo o lo calcoliamo qui
        RoadSegmentData segment = new RoadSegmentData(
                distanceMeters,
                avgSpeedMps,
                slopeRadians,
                0L // Placeholder
        );

        // 3. OTTIMIZZAZIONE: Pre-calcolo energia
        // Calcoliamo quanto costa a QUESTO specifico veicolo percorrere questo tratto.
        // Il Listener potrà usare questo valore invece di ricalcolarlo ogni volta.
        long energyJ = (long) energyModel.computeEnergyJ(segment, vehicle);
        segment.setEnergyReqJ(energyJ);

        return segment;
    }
}
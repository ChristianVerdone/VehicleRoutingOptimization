package sch.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import sch.api.dto.SolveRequestDTO;
import sch.domain.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@ApplicationScoped
public class SOptSolutionFactory {

    @Inject
    DistanceMatrixFactory distanceMatrixFactory;

    @Inject
    RoadNetworkFactory roadNetworkFactory;

    public SOptSolution fromRequest(SolveRequestDTO request) {
        SOptSolution solution = new SOptSolution();

        // --- Generiamo l'ID della soluzione ---
        solution.setSolutionId(UUID.randomUUID().toString());

        // 1. Nodi Start / Destination
        Location startLoc = request.getStart().getLocation();
        Location destLoc = request.getDestination().getLocation();

        StartNode startNode = new StartNode(startLoc);
        DestinationNode destNode = new DestinationNode(destLoc);

        // 2. Modello Veicolo
        VehicleModel vehicleModel = new VehicleModel(
                2000.0,
                0.015,
                0.3,
                (long) request.getBattery().getTotalEnergyJ(),
                (long) request.getBattery().getCurrentEnergyJ(),
                50000.0
        );

        // 3. VehicleRoute
        VehicleRoute route = new VehicleRoute();
        route.setId(UUID.randomUUID().toString());
        route.setVehicleModel(vehicleModel);
        route.setStart(startNode);
        route.setDestination(destNode);
        route.setStops(new ArrayList<>());

        // 4. Problem Facts (Hubs)
        List<Stop> availableHubs = getAvailableHubs();

        // 5. Configurazione Soluzione
        solution.setVehicleRouteList(List.of(route));
        solution.setStopList(availableHubs);
        if (request.getRoutingParams() != null) {
            solution.setRoutingParams(request.getRoutingParams());
        } else {
            solution.setRoutingParams(new RoutingParams(10)); // Default solo se manca nel JSON
        }

        // 6. Rete e Matrice
        List<RouteNode> allNodes = new ArrayList<>();
        allNodes.add(startNode);
        allNodes.add(destNode);
        allNodes.addAll(availableHubs);

        RoadNetwork roadNetwork = roadNetworkFactory.buildNetwork(allNodes, vehicleModel);
        solution.setRoadNetwork(roadNetwork);

        DistanceMatrix distanceMatrix = distanceMatrixFactory.build(solution);
        solution.setDistanceMatrix(distanceMatrix);

        return solution;
    }

    private List<Stop> getAvailableHubs() {
        List<Stop> hubs = new ArrayList<>();
        // Coordinate esempio
        hubs.add(new Hub("HUB_MI", "LOM", new Location(45.4642, 9.1900), 150, 4, 5000000, 2000000));
        hubs.add(new Hub("HUB_BG", "LOM", new Location(45.6983, 9.6773), 100, 2, 3000000, 1000000));
        hubs.add(new Hub("HUB_BS", "LOM", new Location(45.5416, 10.2118), 120, 3, 4000000, 1500000));
        hubs.add(new Hub("HUB_VR", "VEN", new Location(45.4384, 10.9916), 200, 6, 6000000, 2500000));
        hubs.add(new Hub("HUB_PV", "LOM", new Location(45.1847, 9.1582), 80, 2, 2500000, 800000));
        hubs.add(new Hub("HUB_CR", "LOM", new Location(45.1333, 10.0227), 90, 2, 2700000, 900000));
        hubs.add(new Hub("HUB_PC", "EMR", new Location(45.0522, 9.6930), 110, 3, 3200000, 1200000));
        hubs.add(new Hub("HUB_MN", "LOM", new Location(45.1564, 10.7914), 130, 4, 3500000, 1300000));
        hubs.add(new Hub("HUB_FE", "EMR", new Location(44.8354, 11.6198), 140, 5, 4000000, 1600000));
        hubs.add(new Hub("HUB_BO", "EMR", new Location(44.4949, 11.3426), 160, 6, 4500000, 1800000));
        hubs.add(new Hub("HUB_MO", "EMR", new Location(44.6471, 10.9252), 120, 3, 3000000, 1100000));
        hubs.add(new Hub("HUB_RE", "EMR", new Location(44.6983, 10.6306), 100, 2, 2800000, 1000000));
        return hubs;
    }
}
package sch.mapping;

import sch.api.dto.RouteNodeDTO;
import sch.domain.*;

import java.util.ArrayList;
import java.util.List;

public final class RoutePathBuilder {

    private RoutePathBuilder() {}

    public static List<RouteNodeDTO> buildPath(SOptSolution solution) {
        List<RouteNodeDTO> path = new ArrayList<>();

        // Se non ci sono rotte, restituiamo lista vuota
        if (solution.getVehicleRouteList() == null || solution.getVehicleRouteList().isEmpty()) {
            return path;
        }

        // Per questo esempio prendiamo la prima rotta (Single Vehicle scenario)
        // Se avessi più veicoli, dovresti restituire una mappa o una lista di liste.
        VehicleRoute route = solution.getVehicleRouteList().get(0);

        // 1. START NODE
        path.add(createDTO(
                "START",
                "DEPOT_START",
                route.getStart().getLocation(),
                null, // Start time: potresti metterlo fisso es. 08:00
                (double) route.getVehicleModel().getInitialEnergyJ()
        ));

        // 2. STOPS (La lista è già ordinata da Timefold!)
        for (Stop stop : route.getStops()) {
            path.add(createDTO(
                    stop.getType().name(), // es. "HUB"
                    stop.getId(),
                    stop.getLocation(),
                    stop.getArrivalTime() != null ? stop.getArrivalTime().toString() : null,
                    stop.getEnergyOnArrival()
            ));
        }

        // 3. DESTINATION NODE
        if (route.getDestination() != null) {
            // L'energia alla destinazione è quella calcolata come "rimanente" dopo l'ultimo tratto
            // Possiamo stimarla sottraendo il consumo totale dall'iniziale,
            // oppure lasciarla null se vogliamo mostrarla solo sugli Hub.
            Double finalEnergy = null;
            if (route.getEnergyStats() != null) {
                finalEnergy = route.getVehicleModel().getInitialEnergyJ() - route.getEnergyStats().totalEnergyConsumedJ();
            }

            path.add(createDTO(
                    "DESTINATION",
                    "DEPOT_END",
                    route.getDestination().getLocation(),
                    null, // Arrival time destination: da calcolare se serve
                    finalEnergy
            ));
        }

        return path;
    }

    private static RouteNodeDTO createDTO(String type, String id, Location loc, String arrivalTime, Double energy) {
        RouteNodeDTO dto = new RouteNodeDTO();
        dto.setType(type);
        dto.setNodeId(id);
        if (loc != null) {
            dto.setLat(loc.getLat());
            dto.setLon(loc.getLon());
        }
        dto.setArrivalTime(arrivalTime);
        dto.setEnergyResidua(energy);
        return dto;
    }
}
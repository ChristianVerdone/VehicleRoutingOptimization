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
        VehicleRoute route = solution.getVehicleRouteList().get(0);

        // Cerchiamo l'orario di partenza nei parametri
        String startTimeStr = null;
        if (solution.getRoutingParams() != null && solution.getRoutingParams().getDepartureTime() != null) {
            startTimeStr = solution.getRoutingParams().getDepartureTime().toString();
        }

        // 1. START NODE
        path.add(createDTO(
                "START",
                "DEPOT_START",
                route.getStart().getLocation(),
                startTimeStr,
                startTimeStr,
                (double) route.getVehicleModel().getInitialEnergyJ()
        ));

        // 2. STOPS
        for (Stop stop : route.getStops()) {
            String departureTimeStr = null;

            // Se è un Hub, estraiamo l'orario in cui ha finito di caricare ed è ripartito
            if (stop instanceof Hub && ((Hub) stop).getDepartureTime() != null) {
                departureTimeStr = ((Hub) stop).getDepartureTime().toString();
            }

            path.add(createDTO(
                    stop.getType().name(), // es. "HUB"
                    stop.getId(),
                    stop.getLocation(),
                    stop.getArrivalTime() != null ? stop.getArrivalTime().toString() : null,
                    departureTimeStr,      // Orario di ripartenza dopo la ricarica!
                    stop.getEnergyOnArrival()
            ));
        }

        // 3. DESTINATION NODE
        if (route.getDestination() != null) {
            // RECUPERO CORRETTO: leggiamo i dati calcolati dal VehicleVariableListener
            Double finalEnergy = route.getEnergyAtDestination();
            String arrivalTimeDest = route.getArrivalTimeAtDestination() != null
                    ? route.getArrivalTimeAtDestination().toString()
                    : null;

            path.add(createDTO(
                    "DESTINATION",
                    "DEPOT_END",
                    route.getDestination().getLocation(),
                    arrivalTimeDest, // Ora avremo l'orario di arrivo finale!
                    null,
                    finalEnergy      // E l'energia residua a fine viaggio!
            ));
        }

        return path;
    }

    private static RouteNodeDTO createDTO(String type, String id, Location loc, String arrivalTime, String departureTime, Double energy) {
        RouteNodeDTO dto = new RouteNodeDTO();
        dto.setType(type);
        dto.setNodeId(id);
        if (loc != null) {
            dto.setLat(loc.getLat());
            dto.setLon(loc.getLon());
        }
        dto.setArrivalTime(arrivalTime);
        dto.setDepartureTime(departureTime); // Impostiamo il nuovo campo
        dto.setEnergyResidua(energy);
        return dto;
    }
}
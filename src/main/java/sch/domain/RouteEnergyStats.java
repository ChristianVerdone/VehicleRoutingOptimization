package sch.domain;

import java.util.Collections;
import java.util.Map;

public record RouteEnergyStats(
        Double totalEnergyConsumedJ,
        Double energyAtDestination,
        Map<Hub, HubVisit> hubVisits // <--- NUOVO: Mappa Hub -> Dati Visita
) {
    public static RouteEnergyStats empty() {
        return new RouteEnergyStats(0.0, 0.0, Collections.emptyMap());
    }
}
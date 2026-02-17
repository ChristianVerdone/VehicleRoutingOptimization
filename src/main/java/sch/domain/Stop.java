package sch.domain;

import ai.timefold.solver.core.api.domain.lookup.PlanningId;

import java.time.LocalDateTime;

public interface Stop extends RouteNode {
    @PlanningId
    String getId();
    @Override
    Location getLocation();

    StopType getType(); // HUB, CHARGE, ecc.

    // --- Campi Shadow (Calcolati dal Listener) ---

    // Tempo di arrivo stimato
    LocalDateTime getArrivalTime();
    void setArrivalTime(LocalDateTime arrivalTime);

    // Energia residua all'arrivo (in Joule o % SoC)
    Double getEnergyOnArrival();
    void setEnergyOnArrival(Double energy);
}


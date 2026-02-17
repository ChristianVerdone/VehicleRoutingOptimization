package sch.domain;

import java.time.LocalDateTime;

public record HubVisit(
        LocalDateTime arrivalTime,
        Double energyOnArrival
) {}
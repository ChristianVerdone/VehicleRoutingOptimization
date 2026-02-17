package sch.api.dto;

import sch.domain.Location;
import sch.domain.RoutingParams;

public class SolveRequestDTO {

    private StartDTO start;
    private DestinationDTO destination;
    private RoutingParams routingParams;
    private BatteryDTO battery;

    public StartDTO getStart() {
        return start;
    }

    public void setStart(StartDTO start) {
        this.start = start;
    }

    public DestinationDTO getDestination() {
        return destination;
    }

    public void setDestination(DestinationDTO destination) {
        this.destination = destination;
    }

    public RoutingParams getRoutingParams() {
        return routingParams;
    }

    public void setRoutingParams(RoutingParams routingParams) {
        this.routingParams = routingParams;
    }

    public BatteryDTO getBattery() {
        return battery;
    }

    public void setBattery(BatteryDTO battery) {
        this.battery = battery;
    }
}

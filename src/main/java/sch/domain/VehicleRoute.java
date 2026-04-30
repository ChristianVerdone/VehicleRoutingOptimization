package sch.domain;

import ai.timefold.solver.core.api.domain.entity.PlanningEntity;
import ai.timefold.solver.core.api.domain.lookup.PlanningId;
import ai.timefold.solver.core.api.domain.variable.PlanningListVariable;
import ai.timefold.solver.core.api.domain.variable.ShadowVariable;
import sch.energy.VehicleVariableListener;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@PlanningEntity
public class VehicleRoute {

    @PlanningId
    private String id;

    private VehicleModel vehicleModel;
    private StartNode start;
    private DestinationNode destination;

    @PlanningListVariable(valueRangeProviderRefs = "stopRange",
    allowsUnassignedValues = true)
    private List<Stop> stops = new ArrayList<>();

    // --- Shadow Variables a livello di Rotta (Opzionale ma utile) ---
    // Potresti voler memorizzare qui il costo totale o la durata totale
    // calcolata dal Listener per facilitare lo scoring.
    private Double totalDistanceMeters;

    @ShadowVariable(
            variableListenerClass = VehicleVariableListener.class,
            sourceVariableName  = "stops"
    )
    private Double energyAtDestination;

    @ShadowVariable(
            variableListenerClass = VehicleVariableListener.class,
            sourceVariableName  = "stops"
    )
    private LocalDateTime arrivalTimeAtDestination;

    public VehicleRoute() {
        // Required by Timefold
    }

    public VehicleRoute(String id, VehicleModel vehicleModel, StartNode start, DestinationNode destination) {
        this.id = id;
        this.vehicleModel = vehicleModel;
        this.start = start;
        this.destination = destination;
    }

    public LocalDateTime getArrivalTimeAtDestination() {
        return arrivalTimeAtDestination;
    }

    public void setArrivalTimeAtDestination(LocalDateTime arrivalTimeAtDestination) {
        this.arrivalTimeAtDestination = arrivalTimeAtDestination;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public Double getTotalDistanceMeters() {
        return totalDistanceMeters;
    }

    public void setTotalDistanceMeters(Double totalDistanceMeters) {
        this.totalDistanceMeters = totalDistanceMeters;
    }

    public VehicleModel getVehicleModel() {
        return vehicleModel;
    }

    public void setVehicleModel(VehicleModel vehicleModel) {
        this.vehicleModel = vehicleModel;
    }

    public StartNode getStart() {
        return start;
    }

    public void setStart(StartNode start) {
        this.start = start;
    }

    public DestinationNode getDestination() {
        return destination;
    }

    public void setDestination(DestinationNode destination) {
        this.destination = destination;
    }

    public List<Stop> getStops() {
        return stops;
    }

    public void setStops(List<Stop> stops) {
        this.stops = stops;
    }

    public Double getEnergyAtDestination() {
        return energyAtDestination;
    }

    public void setEnergyAtDestination(Double energyAtDestination) {
        this.energyAtDestination = energyAtDestination;
    }
}

package sch.domain;

import ai.timefold.solver.core.api.domain.entity.PlanningEntity;
import ai.timefold.solver.core.api.domain.lookup.PlanningId;
import ai.timefold.solver.core.api.domain.variable.PlanningVariable;
import ai.timefold.solver.core.api.domain.variable.ShadowVariable;
import sch.api.dto.gis.OccupancyCurve;
import sch.energy.VehicleVariableListener;

import java.time.LocalDateTime;
import java.util.Objects;

@PlanningEntity
public class Hub implements Stop{
    private String id;
    private String zoneId;          // zona rete elettrica
    private Location location;
    private StopType stopType = StopType.HUB;
    private double maxPowerKw;      // capacità massima
    private int chargingPoints;     // numero colonnine (futuro)
    // Capacità totale della cabina/batteria locale (Joule)
    private double totalEnergyCapacityJ;
    private OccupancyCurve occupancyCurve;

    // Carico attuale "di base" dovuto ad altri veicoli (Joule)
    @ShadowVariable(
            variableListenerClass = VehicleVariableListener.class,
            sourceEntityClass = VehicleRoute.class,
            sourceVariableName = "stops"
    )
    private Double currentBaseLoadJ;
    // Memorizza quanti Joule il nostro veicolo sta prelevando da questo Hub.
    // Calcolato dal Listener.
    @ShadowVariable(
            variableListenerClass = VehicleVariableListener.class,
            sourceEntityClass = VehicleRoute.class,
            sourceVariableName = "stops"
    )
    private Double energyChargedByVehicle;
    @ShadowVariable(
            variableListenerClass = VehicleVariableListener.class,
            sourceEntityClass = VehicleRoute.class,
            sourceVariableName = "stops"
    )
    private LocalDateTime arrivalTime;
    @ShadowVariable(
            variableListenerClass = VehicleVariableListener.class,
            sourceEntityClass = VehicleRoute.class,
            sourceVariableName = "stops"
    )
    private LocalDateTime departureTime;
    @ShadowVariable(
            variableListenerClass = VehicleVariableListener.class,
            sourceEntityClass = VehicleRoute.class,
            sourceVariableName = "stops"
    )
    private Double energyOnArrival;

    // Nuovo campo shadow: Energia residua all'arrivo al DEPOSITO FINALE
    // Questo valore sarà popolato SOLO se questo Hub è l'ultima fermata.
    // Altrimenti sarà null.
    @ShadowVariable(
            variableListenerClass = VehicleVariableListener.class,
            sourceEntityClass = VehicleRoute.class,
            sourceVariableName = "stops"
    )
    private Double energyAtDestination;

    // Questa è la variabile che il solver cambierà (es. 50 significa "ricarica fino al 50%")
    @PlanningVariable(valueRangeProviderRefs = "rechargePercentageRange")
    private Integer targetChargePercentage;

    public Hub() {}

    public Hub(String id, String zoneId, Location location, double maxPowerKw, int chargingPoints, double totalEnergyCapacityJ, double currentBaseLoadJ, OccupancyCurve occupancyCurve) {
        this.id = id;
        this.zoneId = zoneId;
        this.location = location;
        this.maxPowerKw = maxPowerKw;
        this.chargingPoints = chargingPoints;
        this.totalEnergyCapacityJ = totalEnergyCapacityJ;
        this.currentBaseLoadJ = currentBaseLoadJ;
        this.occupancyCurve = occupancyCurve;
    }

    @Override
    public String getId() { return id; }
    public String getZoneId() { return zoneId; }

    public Integer getTargetChargePercentage() {
        return targetChargePercentage;
    }

    public void setTargetChargePercentage(Integer targetChargePercentage) {
        this.targetChargePercentage = targetChargePercentage;
    }

    @Override
    public String getNodeId() {
        return id;
    }

    @Override
    public Location getLocation() { return location; }

    @Override
    public boolean isDestination() {
        return Stop.super.isDestination();
    }

    public OccupancyCurve getOccupancyCurve() {
        return occupancyCurve;
    }

    public void setOccupancyCurve(OccupancyCurve occupancyCurve) {
        this.occupancyCurve = occupancyCurve;
    }

    public double getMaxPowerKw() { return maxPowerKw; }
    public int getChargingPoints() { return chargingPoints; }

    @Override
    public StopType getType() {
        return StopType.HUB;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Hub hub)) return false;
        return Objects.equals(id, hub.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    public StopType getStopType() {
        return stopType;
    }

    public void setStopType(StopType stopType) {
        this.stopType = stopType;
    }

    @Override
    public LocalDateTime getArrivalTime() {
        return arrivalTime;
    }

    @Override
    public void setArrivalTime(LocalDateTime arrivalTime) {
        this.arrivalTime = arrivalTime;
    }

    public LocalDateTime getDepartureTime() {
        return departureTime;
    }

    public void setDepartureTime(LocalDateTime departureTime) {
        this.departureTime = departureTime;
    }

    @Override
    public Double getEnergyOnArrival() {
        return energyOnArrival;
    }

    @Override
    public void setEnergyOnArrival(Double energy) {
        this.energyOnArrival = energy;
    }

    public Double getEnergyAtDestination() {
        return energyAtDestination;
    }

    public void setEnergyAtDestination(Double energyAtDestination) {
        this.energyAtDestination = energyAtDestination;
    }

    public double getTotalEnergyCapacityJ() { return totalEnergyCapacityJ; }
    public void setTotalEnergyCapacityJ(double totalEnergyCapacityJ) { this.totalEnergyCapacityJ = totalEnergyCapacityJ; }

    public double getCurrentBaseLoadJ() { return currentBaseLoadJ; }
    public void setCurrentBaseLoadJ(double currentBaseLoadJ) { this.currentBaseLoadJ = currentBaseLoadJ; }

    public Double getEnergyChargedByVehicle() { return energyChargedByVehicle; }
    public void setEnergyChargedByVehicle(Double energyChargedByVehicle) { this.energyChargedByVehicle = energyChargedByVehicle; }
}

package sch.domain;

import ai.timefold.solver.core.api.domain.solution.*;
import ai.timefold.solver.core.api.domain.valuerange.ValueRangeProvider;
import ai.timefold.solver.core.api.score.buildin.hardsoftlong.HardSoftLongScore;

import java.util.ArrayList;
import java.util.List;

@PlanningSolution
public class SOptSolution {

    // --- NUOVO CAMPO ID ---
    private String solutionId;

    @PlanningEntityCollectionProperty
    @ValueRangeProvider(id = "stopRange")
    private List<Stop> stopList;

    @ProblemFactProperty
    private RoadNetwork roadNetwork;

    @ProblemFactProperty
    private DistanceMatrix distanceMatrix;

    @ProblemFactProperty
    private RoutingParams routingParams;

    @PlanningEntityCollectionProperty
    private List<VehicleRoute> vehicleRouteList;

    @PlanningScore
    private HardSoftLongScore score;

    @ValueRangeProvider(id = "rechargePercentageRange")
    public List<Integer> getRechargePercentageRange() {
        return List.of(20, 40, 60, 80, 100);
    }

    public SOptSolution() {
    }

    /**
     * Costruttore di Copia (Shallow Copy delle liste, Deep Copy dei campi valore).
     * Necessario per salvare lo snapshot nello storico.
     */
    public SOptSolution(SOptSolution other) {
        this.solutionId = other.solutionId;
        this.vehicleRouteList = new ArrayList<>(other.vehicleRouteList); // Copia la lista, non gli oggetti (ok per snapshot veloci)
        this.stopList = other.stopList; // I problem facts non cambiano, riferimento ok
        this.roadNetwork = other.roadNetwork;
        this.distanceMatrix = other.distanceMatrix;
        this.routingParams = other.routingParams;
        this.score = other.score;
    }

    // --- Getters & Setters ---

    public String getSolutionId() {
        return solutionId;
    }

    public void setSolutionId(String solutionId) {
        this.solutionId = solutionId;
    }

    public List<Stop> getStopList() {
        return stopList;
    }

    public void setStopList(List<Stop> stopList) {
        this.stopList = stopList;
    }

    public RoadNetwork getRoadNetwork() {
        return roadNetwork;
    }

    public void setRoadNetwork(RoadNetwork roadNetwork) {
        this.roadNetwork = roadNetwork;
    }

    public DistanceMatrix getDistanceMatrix() {
        return distanceMatrix;
    }

    public void setDistanceMatrix(DistanceMatrix distanceMatrix) {
        this.distanceMatrix = distanceMatrix;
    }

    public RoutingParams getRoutingParams() {
        return routingParams;
    }

    public void setRoutingParams(RoutingParams routingParams) {
        this.routingParams = routingParams;
    }

    public List<VehicleRoute> getVehicleRouteList() {
        return vehicleRouteList;
    }

    public void setVehicleRouteList(List<VehicleRoute> vehicleRouteList) {
        this.vehicleRouteList = vehicleRouteList;
    }

    public HardSoftLongScore getScore() {
        return score;
    }

    public void setScore(HardSoftLongScore score) {
        this.score = score;
    }
}
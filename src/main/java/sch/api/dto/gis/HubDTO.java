package sch.api.dto.gis;

import java.util.List;

public class HubDTO {
    public String id;
    public double lat;
    public double lon;
    public Long routingNodeId; // L'ID del nodo stradale associato

    // Nuovi campi per lo stato di ricarica in tempo reale
    public Double currentMaxPower;
    public Double currentPowerInUse;
    public Double currentPowerInUsePercentage;
    public Double currentPowerRemaining;
    public Integer activeChargers;
    public Integer occupiedChargers;
    public Double lastUpdateTime;
    public String lastUpdateFormattedTime;

    public OccupancyCurve occupancyCurve;

    public HubDTO() {}

    public HubDTO(String id, double lat, double lon, Long routingNodeId,
                  Double currentMaxPower, Double currentPowerInUse,
                  Double currentPowerInUsePercentage, Double currentPowerRemaining,
                  Integer activeChargers, Integer occupiedChargers,
                  Double lastUpdateTime, String lastUpdateFormattedTime, List<Double> hourlyOccupancy) {
        this.id = id;
        this.lat = lat;
        this.lon = lon;
        this.routingNodeId = routingNodeId;
        this.currentMaxPower = currentMaxPower;
        this.currentPowerInUse = currentPowerInUse;
        this.currentPowerInUsePercentage = currentPowerInUsePercentage;
        this.currentPowerRemaining = currentPowerRemaining;
        this.activeChargers = activeChargers;
        this.occupiedChargers = occupiedChargers;
        this.lastUpdateTime = lastUpdateTime;
        this.lastUpdateFormattedTime = lastUpdateFormattedTime;
        this.occupancyCurve = new OccupancyCurve(hourlyOccupancy);
    }
}
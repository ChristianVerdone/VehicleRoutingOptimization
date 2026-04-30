package sch.api.dto;

public class RouteNodeDTO {
    private String type;        // START, HUB, DESTINATION
    private String nodeId;
    private double lat;
    private double lon;

    // Dati calcolati dal Solver
    private String arrivalTime;
    private String departureTime;
    private Double energyResidua;

    public RouteNodeDTO() {}

    // Getters e Setters
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getNodeId() { return nodeId; }
    public void setNodeId(String nodeId) { this.nodeId = nodeId; }

    public double getLat() { return lat; }
    public void setLat(double lat) { this.lat = lat; }

    public double getLon() { return lon; }
    public void setLon(double lon) { this.lon = lon; }

    public String getArrivalTime() { return arrivalTime; }
    public void setArrivalTime(String arrivalTime) { this.arrivalTime = arrivalTime; }
    public String getDepartureTime() { return departureTime; }
    public void setDepartureTime(String departureTime) { this.departureTime = departureTime; }

    public Double getEnergyResidua() { return energyResidua; }
    public void setEnergyResidua(Double energyResidua) { this.energyResidua = energyResidua; }
}
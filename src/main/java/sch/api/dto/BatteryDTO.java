package sch.api.dto;

public class BatteryDTO {

    private double stateOfCharge;   // [0,1]
    private double currentEnergyJ;  // joule
    private double totalEnergyJ;    // joule
    private String connectorType;

    public double getStateOfCharge() {
        return stateOfCharge;
    }

    public void setStateOfCharge(double stateOfCharge) {
        this.stateOfCharge = stateOfCharge;
    }

    public double getCurrentEnergyJ() {
        return currentEnergyJ;
    }

    public void setCurrentEnergyJ(double currentEnergyJ) {
        this.currentEnergyJ = currentEnergyJ;
    }

    public double getTotalEnergyJ() {
        return totalEnergyJ;
    }

    public void setTotalEnergyJ(double totalEnergyJ) {
        this.totalEnergyJ = totalEnergyJ;
    }

    public String getConnectorType() {
        return connectorType;
    }

    public void setConnectorType(String connectorType) {
        this.connectorType = connectorType;
    }
}

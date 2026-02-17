package sch.domain;

public class BatteryData {

    private final double stateOfCharge;
    private final double currentEnergyJ;
    private final double totalEnergyJ;

    public BatteryData(double stateOfCharge,
                       double currentEnergyJ,
                       double totalEnergyJ) {

        if (stateOfCharge < 0 || stateOfCharge > 1) {
            throw new IllegalArgumentException("SoC must be in [0,1]");
        }
        if (currentEnergyJ < 0 || totalEnergyJ <= 0) {
            throw new IllegalArgumentException("Energy values must be positive");
        }
        if (currentEnergyJ > totalEnergyJ) {
            throw new IllegalArgumentException("Current energy cannot exceed total energy");
        }

        this.stateOfCharge = stateOfCharge;
        this.currentEnergyJ = currentEnergyJ;
        this.totalEnergyJ = totalEnergyJ;
    }

    public double getStateOfCharge() {
        return stateOfCharge;
    }

    public double getCurrentEnergyJ() {
        return currentEnergyJ;
    }

    public double getTotalEnergyJ() {
        return totalEnergyJ;
    }
}

package sch.domain;

public class VehicleModel {

    // --------------------
    // Parametri fisici
    // --------------------

    private final double massKg;
    private final double rollingResistanceCoeff;
    private final double cda; // Cd * Area frontale (m^2)

    // --------------------
    // Batteria (capacità)
    // --------------------

    private final long batteryCapacityJ;   // capacità totale
    private final long initialEnergyJ;      // energia iniziale (SoC iniziale)

    // --------------------
    // Ricarica (futuro)
    // --------------------

    private final double maxChargingPowerW; // limite veicolo

    public VehicleModel(
            double massKg,
            double rollingResistanceCoeff,
            double cda,
            long batteryCapacityJ,
            long initialEnergyJ,
            double maxChargingPowerW) {

        if (initialEnergyJ > batteryCapacityJ) {
            throw new IllegalArgumentException(
                    "Initial energy cannot exceed battery capacity");
        }

        this.massKg = massKg;
        this.rollingResistanceCoeff = rollingResistanceCoeff;
        this.cda = cda;
        this.batteryCapacityJ = batteryCapacityJ;
        this.initialEnergyJ = initialEnergyJ;
        this.maxChargingPowerW = maxChargingPowerW;
    }

    // --------------------
    // Getter
    // --------------------

    public double getMassKg() {
        return massKg;
    }

    public double getRollingResistanceCoeff() {
        return rollingResistanceCoeff;
    }

    public double getCda() {
        return cda;
    }

    public long getBatteryCapacityJ() {
        return batteryCapacityJ;
    }

    public long getInitialEnergyJ() {
        return initialEnergyJ;
    }

    public double getMaxChargingPowerW() {
        return maxChargingPowerW;
    }

    // --------------------
    // Utility
    // --------------------

    public double getInitialSoC() {
        return (double) initialEnergyJ / batteryCapacityJ;
    }

    public double getTotalEnergyJ() {
        return batteryCapacityJ;
    }

    public double getCurrentEnergyJ() {
        return initialEnergyJ;
    }
}
